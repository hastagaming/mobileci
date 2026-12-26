package com.mobileci.dashboard

import com.mobileci.build.LogCollector
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.server.response.respond
import io.ktor.server.response.respondText
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.route
import io.ktor.server.application.call

class LogRoutes(
    private val logCollector: LogCollector
) {

    fun configure(route: Route) {
        route.route("/logs") {

            get("/{buildId}") {
                val buildId = call.parameters["buildId"]?.toLongOrNull()

                if (buildId == null) {
                    call.respond(HttpStatusCode.BadRequest, "Invalid Build ID")
                    return@get
                }

                if (!logCollector.getLogFile(buildId).exists()) {
                    call.respond(HttpStatusCode.NotFound, "Log not found")
                    return@get
                }

                val text = logCollector.readLog(buildId)

                call.respondText(text, ContentType.Text.Plain)
            }

            get("/{buildId}/lines") {
                val buildId = call.parameters["buildId"]?.toLongOrNull()

                if (buildId == null) {
                    call.respond(HttpStatusCode.BadRequest, "Invalid Build ID")
                    return@get
                }

                val offset = call.request.queryParameters["offset"]
                    ?.toIntOrNull()
                    ?: 0

                val all = logCollector.readLogLines(buildId)

                call.respond(
                    mapOf(
                        "lines" to all.drop(offset),
                        "total" to all.size
                    )
                )
            }
        }
    }
}