package com.mobileci.build

import android.content.Context
import com.mobileci.runtime.RootfsCommandBuilder
import com.mobileci.runtime.RuntimeSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BuildRunner @Inject constructor(
    private val context: Context,
    private val logCollector: LogCollector,
    private val runtimeSettings: RuntimeSettings,
    private val commandBuilder: RootfsCommandBuilder
) {

    @Volatile
    private var lastExitCode: Int = -1

    @Volatile
    private var currentProcess: Process? = null

    fun getLastExitCode(): Int = lastExitCode

    fun runCommand(
        command: String,
        workingDir: String,
        env: Map<String, String> = emptyMap(),
        buildId: Long
    ): Flow<String> = flow {
        val workDir = File(workingDir)

        if (!workDir.exists()) {
            emit("ERROR: Working directory does not exist: $workingDir\n")
            lastExitCode = 1
            return@flow
        }

        val config = runtimeSettings.current()
        var finalCommand = command

        if (config.enabled) {
            val error = commandBuilder.validate(config)

            if (error != null) {
                emit("ERROR: $error\n")
                lastExitCode = 1
                return@flow
            }

            finalCommand = commandBuilder.build(
                config = config,
                command = command,
                hostWorkDir = workingDir,
                env = env
            )

            emit("[rootfs] ${config.rootfsPath.ifBlank { config.launcherPath }}\n")
        }

        emit("$ $command\n")

        val builder = ProcessBuilder(
            commandBuilder.findShell(),
            "-c",
            finalCommand
        )

        builder.directory(workDir)
        builder.redirectErrorStream(true)

        val processEnv = builder.environment()
        processEnv.putAll(buildBaseEnv())

        if (!config.enabled) {
            processEnv.putAll(env)
        }

        val process = builder.start()
        currentProcess = process

        val logFile = logCollector.getLogFile(buildId)
        val reader = process.inputStream.bufferedReader()
        val writer = FileOutputStream(logFile, true).bufferedWriter()

        try {
            var line = reader.readLine()

            while (line != null) {
                val text = line + "\n"

                emit(text)
                writer.write(text)
                writer.flush()

                line = reader.readLine()
            }
        } finally {
            reader.close()
            writer.close()
        }

        val exitCode = process.waitFor()

        currentProcess = null
        lastExitCode = exitCode

        emit("\nProcess exited with code: $exitCode\n")
    }.flowOn(Dispatchers.IO)

    fun stop() {
        currentProcess?.destroy()
    }

    private fun buildBaseEnv(): Map<String, String> {
        val env = mutableMapOf<String, String>()

        env["HOME"] = context.filesDir.absolutePath
        env["TERM"] = "dumb"
        env["CI"] = "true"
        env["MOBILECI"] = "true"
        env["MOBILECI_VERSION"] = "1.0.0"

        return env
    }

    fun killAllProcesses() {
        stop()
    }
}