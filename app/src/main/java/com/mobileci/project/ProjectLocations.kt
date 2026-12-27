package com.mobileci.project

import android.os.Environment
import java.io.File

enum class ProjectLocation(val label: String) {
    DOCUMENTS("Documents"),
    MOBILECI("MobileCI"),
    CUSTOM("Custom")
}

object ProjectLocations {

    fun sanitize(name: String): String {
        val clean = name
            .trim()
            .replace(Regex("[^A-Za-z0-9._ -]"), "_")

        return if (clean == "." || clean == "..") "" else clean
    }

    fun resolve(location: ProjectLocation, name: String): String {
        val folder = sanitize(name)

        val base = when (location) {
            ProjectLocation.DOCUMENTS -> {
                Environment.getExternalStoragePublicDirectory(
                    Environment.DIRECTORY_DOCUMENTS
                )
            }

            ProjectLocation.MOBILECI -> {
                File(Environment.getExternalStorageDirectory(), "MobileCI")
            }

            ProjectLocation.CUSTOM -> return ""
        }

        if (folder.isEmpty()) return base.absolutePath

        return File(base, folder).absolutePath
    }

    fun prepare(path: String, workflowPath: String): Boolean {
        val dir = File(path)

        if (!dir.isDirectory && !dir.mkdirs()) return false

        val workflow = File(dir, workflowPath)

        if (!workflow.exists()) {
            workflow.parentFile?.mkdirs()
            workflow.writeText(STARTER_WORKFLOW)
        }

        return true
    }

    private val STARTER_WORKFLOW = """
        name: Starter

        on:
          manual:

        jobs:
          build:
            run: echo "MobileCI is ready"
    """.trimIndent() + "\n"
}