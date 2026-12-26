package com.mobileci.runtime

import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

object ShellQuote {

    fun quote(value: String): String {
        return "'" + value.replace("'", "'\\''") + "'"
    }

    fun safeKey(key: String): String {
        return key.replace(Regex("[^A-Za-z0-9_]"), "_")
    }
}

@Singleton
class RootfsCommandBuilder @Inject constructor() {

    fun build(
        config: RuntimeConfig,
        command: String,
        hostWorkDir: String?,
        env: Map<String, String>
    ): String {
        val exports = env.entries.joinToString("") { entry ->
            val key = ShellQuote.safeKey(entry.key)
            val value = ShellQuote.quote(entry.value)

            "export $key=$value\n"
        }

        val dir = config.guestWorkDir.ifBlank { hostWorkDir.orEmpty() }

        val body = if (dir.isBlank()) {
            command
        } else {
            "cd ${ShellQuote.quote(dir)} && {\n$command\n}"
        }

        val inner = exports + body

        return config.template
            .replace("{launcher}", ShellQuote.quote(config.launcherPath))
            .replace("{rootfs}", ShellQuote.quote(config.rootfsPath))
            .replace("{cmd}", ShellQuote.quote(inner))
    }

    fun validate(config: RuntimeConfig): String? {
        if (config.launcherPath.isBlank()) {
            return "Launcher path is empty. Set it in Settings."
        }

        val launcher = File(config.launcherPath)

        if (!launcher.exists()) {
            return "Launcher not found: ${config.launcherPath}"
        }

        if (!launcher.canExecute()) {
            return "Launcher is not executable: ${config.launcherPath}"
        }

        if (config.rootfsPath.isNotBlank() && !File(config.rootfsPath).isDirectory) {
            return "Rootfs folder not found: ${config.rootfsPath}"
        }

        if (!config.template.contains("{cmd}")) {
            return "Template must contain {cmd}"
        }

        return null
    }

    fun findShell(): String {
        val shells = listOf(
            "/data/data/com.termux/files/usr/bin/bash",
            "/system/bin/sh"
        )

        for (shell in shells) {
            if (File(shell).canExecute()) return shell
        }

        return "/system/bin/sh"
    }
}