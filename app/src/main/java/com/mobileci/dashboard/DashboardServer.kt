package com.mobileci.dashboard

import com.mobileci.build.BuildHistory
import com.mobileci.build.LogCollector
import com.mobileci.data.repository.ArtifactRepository
import com.mobileci.data.repository.BuildRepository
import com.mobileci.data.repository.ProjectRepository
import io.ktor.serialization.gson.gson
import io.ktor.server.application.install
import io.ktor.server.engine.ApplicationEngine
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.plugins.cors.routing.CORS
import io.ktor.http.HttpHeaders
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DashboardServer @Inject constructor(
    private val buildHistory: BuildHistory,
    private val buildRepository: BuildRepository,
    private val projectRepository: ProjectRepository,
    private val artifactRepository: ArtifactRepository,
    private val logCollector: LogCollector
) {

    private var server: ApplicationEngine? = null
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val port = 8080

    @Volatile
    var isRunning = false
        private set

    fun start() {
        if (isRunning) return

        isRunning = true

        scope.launch {
            try {
                val routes = DashboardRoutes(
                    buildHistory,
                    buildRepository,
                    projectRepository,
                    artifactRepository,
                    logCollector
                )

                val engine = embeddedServer(
                    Netty,
                    port = port,
                    host = "0.0.0.0"
                ) {
                    install(ContentNegotiation) {
                        gson {
                            serializeNulls()
                        }
                    }

                    install(CORS) {
                        anyHost()
                        allowHeader(HttpHeaders.ContentType)
                    }

                    routes.configure(this)
                }

                engine.start(wait = false)
                server = engine

                android.util.Log.i(
                    "DashboardServer",
                    "Dashboard started at http://localhost:$port"
                )
            } catch (e: Exception) {
                android.util.Log.e("DashboardServer", "Failed to start", e)
                isRunning = false
            }
        }
    }

    fun stop() {
        scope.launch {
            try {
                server?.stop(500, 1000)
            } catch (e: Exception) {
                android.util.Log.w("DashboardServer", "Failed to stop", e)
            }

            server = null
            isRunning = false
        }
    }

    fun getUrl(): String = "http://localhost:$port"
}