package com.mobileci.dashboard

import com.mobileci.data.repository.BuildRepository
import com.mobileci.data.repository.ProjectRepository
import io.ktor.http.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlinx.coroutines.flow.first
import io.ktor.server.application.call

class BuildRoutes(
    private val buildRepository: BuildRepository,
    private val projectRepository: ProjectRepository
) {
    fun configure(route: Route) {
        route.route("/builds") {
            get {
                val builds = buildRepository.getRecentBuilds(50).first()
                val result = builds.map { build ->
                    val project = projectRepository.getProjectById(build.projectId)
                    mapOf(
                        "id" to build.id,
                        "buildNumber" to build.buildNumber,
                        "projectId" to build.projectId,
                        "projectName" to (project?.name ?: "Unknown"),
                        "status" to build.status,
                        "trigger" to build.trigger,
                        "workflowName" to build.workflowName,
                        "jobName" to build.jobName,
                        "command" to build.command,
                        "exitCode" to build.exitCode,
                        "durationMs" to build.durationMs,
                        "startedAt" to build.startedAt,
                        "finishedAt" to build.finishedAt,
                        "retryCount" to build.retryCount,
                        "maxRetries" to build.maxRetries,
                        "commitHash" to build.commitHash,
                        "commitMessage" to build.commitMessage,
                        "matrixKey" to build.matrixKey,
                        "errorMessage" to build.errorMessage
                    )
                }
                call.respond(result)
            }

            get("/{id}") {
                val id = call.parameters["id"]?.toLongOrNull()
                    ?: return@get call.respond(HttpStatusCode.BadRequest, "Invalid ID")
                val build = buildRepository.getBuildById(id)
                    ?: return@get call.respond(HttpStatusCode.NotFound, "Build not found")
                call.respond(build)
            }

            get("/project/{projectId}") {
                val projectId = call.parameters["projectId"]?.toLongOrNull()
                    ?: return@get call.respond(HttpStatusCode.BadRequest, "Invalid Project ID")
                val builds = buildRepository.getBuildsForProject(projectId).first()
                call.respond(builds)
            }
        }
    }
}