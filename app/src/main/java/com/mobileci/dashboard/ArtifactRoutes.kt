package com.mobileci.dashboard

import com.mobileci.data.repository.ArtifactRepository
import io.ktor.http.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlinx.coroutines.flow.first
import io.ktor.server.application.call

class ArtifactRoutes(
    private val artifactRepository: ArtifactRepository
) {
    fun configure(route: Route) {
        route.route("/artifacts") {
            get {
                val artifacts = artifactRepository.getAllArtifacts().first()
                call.respond(artifacts)
            }

            get("/{id}") {
                val id = call.parameters["id"]?.toLongOrNull()
                    ?: return@get call.respond(HttpStatusCode.BadRequest, "Invalid ID")
                val artifact = artifactRepository.getArtifactById(id)
                    ?: return@get call.respond(HttpStatusCode.NotFound, "Artifact not found")
                call.respond(artifact)
            }

            get("/build/{buildId}") {
                val buildId = call.parameters["buildId"]?.toLongOrNull()
                    ?: return@get call.respond(HttpStatusCode.BadRequest, "Invalid Build ID")
                val artifacts = artifactRepository.getArtifactsForBuild(buildId).first()
                call.respond(artifacts)
            }

            get("/project/{projectId}") {
                val projectId = call.parameters["projectId"]?.toLongOrNull()
                    ?: return@get call.respond(HttpStatusCode.BadRequest, "Invalid Project ID")
                val artifacts = artifactRepository.getArtifactsForProject(projectId).first()
                call.respond(artifacts)
            }

            get("/type/{type}") {
                val type = call.parameters["type"] ?: "APK"
                val artifacts = artifactRepository.getArtifactsByType(type.uppercase()).first()
                call.respond(artifacts)
            }
        }
    }
}