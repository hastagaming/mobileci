package com.mobileci.runtime

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.BufferedWriter
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TerminalSession @Inject constructor(
    @ApplicationContext private val context: Context,
    private val runtimeSettings: RuntimeSettings,
    private val commandBuilder: RootfsCommandBuilder
) {

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val lock = Any()
    private val completed = ArrayDeque<String>()
    private val pending = StringBuilder()
    private val ansi = Regex("\u001B\\[[0-9;?]*[ -/]*[@-~]")

    private val _output = MutableStateFlow<List<String>>(emptyList())
    val output: StateFlow<List<String>> = _output.asStateFlow()

    private val _running = MutableStateFlow(false)
    val running: StateFlow<Boolean> = _running.asStateFlow()

    @Volatile
    private var process: Process? = null

    @Volatile
    private var writer: BufferedWriter? = null

    fun start() {
        if (_running.value) return

        _running.value = true

        scope.launch {
            try {
                runSession()
            } catch (e: Exception) {
                appendText("ERROR: ${e.message}\n")
            } finally {
                process = null
                writer = null
                _running.value = false
            }
        }
    }

    private suspend fun runSession() {
        val config = runtimeSettings.current()
        var finalCommand = "sh -i"

        if (config.enabled) {
            val error = commandBuilder.validate(config)

            if (error != null) {
                appendText("ERROR: $error\n")
                return
            }

            finalCommand = commandBuilder.build(
                config = config,
                command = "sh -i",
                hostWorkDir = null,
                env = mapOf("TERM" to "dumb")
            )

            appendText("[rootfs session] ${config.rootfsPath.ifBlank { config.launcherPath }}\n")
        } else {
            appendText("[host session] rootfs runtime is disabled\n")
        }

        val builder = ProcessBuilder(
            commandBuilder.findShell(),
            "-c",
            finalCommand
        )

        builder.directory(context.filesDir)
        builder.redirectErrorStream(true)

        val env = builder.environment()

        env["HOME"] = context.filesDir.absolutePath
        env["TERM"] = "dumb"

        val started = builder.start()

        process = started
        writer = started.outputStream.bufferedWriter()

        val reader = started.inputStream.bufferedReader()
        val buffer = CharArray(2048)

        while (true) {
            val count = reader.read(buffer)

            if (count < 0) break

            appendText(String(buffer, 0, count))
        }

        val code = started.waitFor()

        appendText("\n[session ended with code $code]\n")
    }

    fun send(line: String) {
        val target = writer ?: return

        scope.launch {
            try {
                appendText("$ $line\n")

                target.write(line)
                target.write("\n")
                target.flush()
            } catch (e: IOException) {
                appendText("ERROR: ${e.message}\n")
            }
        }
    }

    fun stop() {
        process?.destroy()
    }

    fun clear() {
        synchronized(lock) {
            completed.clear()
            pending.setLength(0)
            publish()
        }
    }

    private fun appendText(raw: String) {
        val text = raw
            .replace(ansi, "")
            .replace("\r\n", "\n")
            .replace("\r", "")

        synchronized(lock) {
            for (char in text) {
                if (char == '\n') {
                    completed.addLast(pending.toString())
                    pending.setLength(0)

                    if (completed.size > MAX_LINES) {
                        completed.removeFirst()
                    }
                } else {
                    pending.append(char)
                }
            }

            publish()
        }
    }

    private fun publish() {
        val list = completed.toMutableList()

        if (pending.isNotEmpty()) {
            list.add(pending.toString())
        }

        _output.value = list
    }

    companion object {
        private const val MAX_LINES = 3000
    }
}