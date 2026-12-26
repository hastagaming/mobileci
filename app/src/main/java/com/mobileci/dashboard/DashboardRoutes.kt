package com.mobileci.dashboard

import com.mobileci.build.BuildHistory
import com.mobileci.build.LogCollector
import com.mobileci.data.entity.BuildEntity
import com.mobileci.data.repository.ArtifactRepository
import com.mobileci.data.repository.BuildRepository
import com.mobileci.data.repository.ProjectRepository
import io.ktor.http.defaultForFile
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.Application
import io.ktor.server.application.ApplicationCall
import io.ktor.server.html.respondHtml
import io.ktor.server.http.content.LocalFileContent
import io.ktor.server.response.respond
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.route
import io.ktor.server.routing.routing
import kotlinx.coroutines.flow.first
import io.ktor.server.application.call
import kotlinx.html.FlowContent
import kotlinx.html.a
import kotlinx.html.body
import kotlinx.html.div
import kotlinx.html.h2
import kotlinx.html.h3
import kotlinx.html.head
import kotlinx.html.id
import kotlinx.html.link
import kotlinx.html.meta
import kotlinx.html.p
import kotlinx.html.pre
import kotlinx.html.script
import kotlinx.html.span
import kotlinx.html.style
import kotlinx.html.table
import kotlinx.html.tbody
import kotlinx.html.td
import kotlinx.html.th
import kotlinx.html.thead
import kotlinx.html.title
import kotlinx.html.tr
import kotlinx.html.unsafe
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class DashboardRoutes(
    private val buildHistory: BuildHistory,
    private val buildRepository: BuildRepository,
    private val projectRepository: ProjectRepository,
    private val artifactRepository: ArtifactRepository,
    private val logCollector: LogCollector
) {

    private val buildRoutes = BuildRoutes(buildRepository, projectRepository)
    private val artifactRoutes = ArtifactRoutes(artifactRepository)
    private val logRoutes = LogRoutes(logCollector)

    fun configure(app: Application) {
        app.routing {

            get("/") {
                val summary = buildHistory.getBuildSummary()
                val builds = buildRepository.getRecentBuilds(10).first()
                val projects = projectRepository.getAllProjects().first()
                val names = projects.associate { it.id to it.name }

                respondLayout(call, "Dashboard", "dashboard", 30) {
                    div(classes = "stats") {
                        statCard("Total Builds", summary.totalBuilds.toString())
                        statCard("Success", summary.successBuilds.toString())
                        statCard("Failed", summary.failedBuilds.toString())
                        statCard("Success Rate", formatRate(summary.successRate))
                        statCard("Projects", projects.size.toString())
                    }

                    h2 { +"Recent Builds" }
                    buildsTable(builds, names)

                    h2 { +"Projects" }

                    if (projects.isEmpty()) {
                        p(classes = "empty") { +"No projects added yet" }
                    } else {
                        div(classes = "grid") {
                            projects.forEach { project ->
                                div(classes = "card") {
                                    h3 { +project.name }
                                    p(classes = "muted") { +project.path }
                                    span(classes = "status ${project.lastBuildStatus.lowercase()}") {
                                        +project.lastBuildStatus
                                    }
                                }
                            }
                        }
                    }
                }
            }

            get("/builds") {
                val builds = buildRepository.getRecentBuilds(100).first()
                val names = projectRepository.getAllProjects().first()
                    .associate { it.id to it.name }

                respondLayout(call, "Builds", "builds", 15) {
                    h2 { +"Builds" }
                    buildsTable(builds, names)
                }
            }

            get("/logs") {
                val selected = call.request.queryParameters["id"]?.toLongOrNull()
                val builds = buildRepository.getRecentBuilds(30).first()
                val names = projectRepository.getAllProjects().first()
                    .associate { it.id to it.name }

                respondLayout(call, "Logs", "logs", 0) {
                    h2 { +"Logs" }

                    div(classes = "chips") {
                        builds.forEach { build ->
                            val on = if (build.id == selected) " on" else ""
                            val label = "#${build.buildNumber} ${names[build.projectId] ?: ""}"

                            a(href = "/logs?id=${build.id}", classes = "chip$on") {
                                +label
                            }
                        }
                    }

                    if (selected == null) {
                        p(classes = "empty") { +"Select a build to view its log" }
                    } else {
                        pre {
                            id = "log"
                            +"Loading..."
                        }

                        script {
                            unsafe { raw(logScript(selected)) }
                        }
                    }
                }
            }

            get("/artifacts") {
                val artifacts = artifactRepository.getAllArtifacts().first()

                respondLayout(call, "Artifacts", "artifacts", 30) {
                    h2 { +"Artifacts" }

                    if (artifacts.isEmpty()) {
                        p(classes = "empty") { +"No artifacts yet" }
                    } else {
                        table(classes = "tbl") {
                            thead {
                                tr {
                                    th { +"Name" }
                                    th { +"Type" }
                                    th { +"Size" }
                                    th { +"Date" }
                                    th { +"Download" }
                                }
                            }
                            tbody {
                                artifacts.forEach { artifact ->
                                    tr {
                                        td { +artifact.name }
                                        td { +artifact.type }
                                        td { +formatSize(artifact.sizeBytes) }
                                        td { +formatTime(artifact.createdAt) }
                                        td {
                                            a(href = "/download/${artifact.id}") {
                                                +"Download"
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            get("/download/{id}") {
                val id: Long? = call.parameters["id"]?.toLongOrNull()

                if (id == null) {
                    call.respond(HttpStatusCode.BadRequest, "Invalid ID")
                    return@get
                }

                val artifact = artifactRepository.getArtifactById(id)

                if (artifact == null) {
                    call.respond(HttpStatusCode.NotFound, "Artifact not found")
                    return@get
                }

                val file = File(artifact.path)

                if (!file.exists()) {
                    call.respond(HttpStatusCode.NotFound, "File missing on disk")
                    return@get
                }

                val type = ContentType.defaultForFile(file)

                call.respond(LocalFileContent(file, type))
            }

            get("/favicon.svg") {
                call.respondText(FAVICON_SVG, ContentType.parse("image/svg+xml"))
            }

            get("/health") {
                call.respondText("OK")
            }

            route("/api") {
                buildRoutes.configure(this)
                artifactRoutes.configure(this)
                logRoutes.configure(this)

                get("/summary") {
                    val summary = buildHistory.getBuildSummary()
                    val projects = projectRepository.getAllProjects().first()

                    call.respond(
                        mapOf(
                            "totalBuilds" to summary.totalBuilds,
                            "successBuilds" to summary.successBuilds,
                            "failedBuilds" to summary.failedBuilds,
                            "successRate" to summary.successRate,
                            "totalProjects" to projects.size
                        )
                    )
                }
            }
        }
    }

    private suspend fun respondLayout(
        call: ApplicationCall,
        pageTitle: String,
        active: String,
        refreshSeconds: Int,
        content: FlowContent.() -> Unit
    ) {
        call.respondHtml {
            head {
                meta(charset = "UTF-8")
                meta(
                    name = "viewport",
                    content = "width=device-width, initial-scale=1"
                )
                title("MobileCI - $pageTitle")
                link(href = "/favicon.svg", rel = "icon", type = "image/svg+xml")
                style {
                    unsafe { raw(CSS) }
                }
            }

            body {
                div(classes = "header") {
                    span(classes = "brand") { +"MobileCI" }

                    div(classes = "nav") {
                        navLink("/", "Dashboard", active == "dashboard")
                        navLink("/builds", "Builds", active == "builds")
                        navLink("/logs", "Logs", active == "logs")
                        navLink("/artifacts", "Artifacts", active == "artifacts")
                    }
                }

                div(classes = "container") {
                    content()
                }

                if (refreshSeconds > 0) {
                    script {
                        unsafe {
                            raw("setTimeout(function(){location.reload();}, ${refreshSeconds * 1000});")
                        }
                    }
                }
            }
        }
    }

    private fun FlowContent.navLink(href: String, label: String, active: Boolean) {
        val cls = if (active) "link on" else "link"

        a(href = href, classes = cls) { +label }
    }

    private fun FlowContent.statCard(label: String, value: String) {
        div(classes = "stat") {
            div(classes = "value") { +value }
            div(classes = "label") { +label }
        }
    }

    private fun FlowContent.buildsTable(
        builds: List<BuildEntity>,
        names: Map<Long, String>
    ) {
        if (builds.isEmpty()) {
            p(classes = "empty") { +"No builds yet" }
            return
        }

        table(classes = "tbl") {
            thead {
                tr {
                    th { +"#" }
                    th { +"Project" }
                    th { +"Status" }
                    th { +"Duration" }
                    th { +"Trigger" }
                    th { +"Time" }
                    th { +"Log" }
                }
            }
            tbody {
                builds.forEach { build ->
                    tr {
                        td { +"#${build.buildNumber}" }
                        td { +(names[build.projectId] ?: "Unknown") }
                        td {
                            span(classes = "status ${build.status.lowercase()}") {
                                +build.status
                            }
                        }
                        td { +formatDuration(build.durationMs) }
                        td { +build.trigger }
                        td { +formatTime(build.startedAt) }
                        td {
                            a(href = "/logs?id=${build.id}") { +"View" }
                        }
                    }
                }
            }
        }
    }

    private fun logScript(buildId: Long): String {
        return """
            var el = document.getElementById('log');

            function load() {
                fetch('/api/logs/' + $buildId)
                    .then(function(r) { return r.ok ? r.text() : 'No log available'; })
                    .then(function(t) {
                        el.textContent = t;
                        el.scrollTop = el.scrollHeight;
                    });
            }

            load();
            setInterval(load, 2000);
        """.trimIndent()
    }

    private fun formatRate(rate: Float): String {
        return "%.0f".format(rate * 100) + "%"
    }

    private fun formatDuration(ms: Long): String {
        if (ms <= 0L) return "-"

        val seconds = ms / 1000
        val minutes = seconds / 60

        return if (minutes > 0) "${minutes}m ${seconds % 60}s" else "${seconds}s"
    }

    private fun formatTime(timestamp: Long): String {
        if (timestamp == 0L) return "-"

        val format = SimpleDateFormat("MM/dd HH:mm", Locale.getDefault())

        return format.format(Date(timestamp))
    }

    private fun formatSize(bytes: Long): String {
        return when {
            bytes < 1024 -> "$bytes B"
            bytes < 1024 * 1024 -> "${bytes / 1024} KB"
            else -> "%.1f MB".format(bytes / (1024.0 * 1024.0))
        }
    }

    companion object {

        private const val FAVICON_SVG =
            "<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 64 64\">" +
                "<rect width=\"64\" height=\"64\" rx=\"14\" fill=\"#1A1A3E\"/>" +
                "<path d=\"M16 34l12 12 22-26\" fill=\"none\" stroke=\"#7C83FF\" " +
                "stroke-width=\"7\" stroke-linecap=\"round\" stroke-linejoin=\"round\"/>" +
                "</svg>"

        private val CSS = """
            * { box-sizing: border-box; margin: 0; padding: 0; }
            body { font-family: sans-serif; background: #0f0f23; color: #e0e0e0; }
            .header { background: #1a1a3e; padding: 14px 20px; display: flex; flex-wrap: wrap; align-items: center; gap: 20px; }
            .brand { font-size: 20px; font-weight: 700; color: #7c83ff; }
            .nav { display: flex; gap: 6px; flex-wrap: wrap; }
            .link { color: #9e9e9e; text-decoration: none; padding: 6px 12px; border-radius: 8px; font-size: 14px; }
            .link.on { background: #2d2d6b; color: #ffffff; }
            .container { padding: 20px; }
            h2 { color: #7c83ff; font-size: 18px; margin: 20px 0 12px 0; }
            h3 { font-size: 15px; margin-bottom: 6px; }
            .stats { display: grid; grid-template-columns: repeat(auto-fill, minmax(130px, 1fr)); gap: 12px; }
            .stat { background: #1e1e3f; border: 1px solid #2d2d6b; border-radius: 12px; padding: 16px; text-align: center; }
            .value { font-size: 26px; font-weight: 700; color: #7c83ff; }
            .label { font-size: 12px; color: #888; margin-top: 4px; }
            .tbl { width: 100%; border-collapse: collapse; background: #1e1e3f; border-radius: 8px; overflow: hidden; }
            .tbl th { background: #2d2d6b; padding: 10px; text-align: left; font-size: 12px; }
            .tbl td { padding: 10px; border-bottom: 1px solid #2d2d6b; font-size: 13px; }
            .tbl a, .chip { color: #7c83ff; }
            .status { padding: 2px 10px; border-radius: 10px; font-size: 11px; font-weight: 600; }
            .status.success { background: #1b5e20; color: #69f0ae; }
            .status.failed { background: #b71c1c; color: #ff5252; }
            .status.running { background: #0d47a1; color: #40c4ff; }
            .status.queued { background: #4a148c; color: #ea80fc; }
            .status.none, .status.cancelled { background: #424242; color: #bdbdbd; }
            .grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(240px, 1fr)); gap: 12px; }
            .card { background: #1e1e3f; border: 1px solid #2d2d6b; border-radius: 12px; padding: 16px; }
            .muted { color: #888; font-size: 12px; margin-bottom: 10px; word-break: break-all; }
            .empty { color: #666; font-style: italic; }
            .chips { display: flex; flex-wrap: wrap; gap: 8px; margin-bottom: 14px; }
            .chip { background: #1e1e3f; border: 1px solid #2d2d6b; padding: 5px 12px; border-radius: 14px; font-size: 12px; text-decoration: none; }
            .chip.on { background: #2d2d6b; color: #ffffff; }
            pre { background: #08081a; color: #b0b0c8; padding: 14px; border-radius: 8px; font-size: 12px; max-height: 70vh; overflow: auto; white-space: pre-wrap; }
        """.trimIndent()
    }
}