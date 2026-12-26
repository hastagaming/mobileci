package com.mobileci.artifact

import java.io.File
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

data class ScannedArtifact(
    val file: File,
    val type: String,
    val sizeBytes: Long,
    val checksum: String,
    val isInstallable: Boolean
)

@Singleton
class ArtifactScanner @Inject constructor() {

    fun scanDirectory(projectPath: String): List<ScannedArtifact> {
        val projectDir = File(projectPath)
        if (!projectDir.exists()) return emptyList()

        val artifacts = mutableListOf<ScannedArtifact>()

        // Scan common output directories
        val outputDirs = listOf(
            File(projectDir, "app/build/outputs/apk"),
            File(projectDir, "app/build/outputs/bundle"),
            File(projectDir, "build/outputs/apk"),
            File(projectDir, "build/outputs/bundle"),
            File(projectDir, "build/distributions"),
            File(projectDir, "build/libs")
        )

        outputDirs.forEach { dir ->
            if (dir.exists()) {
                scanDir(dir, artifacts)
            }
        }

        // Also scan root-level outputs
        projectDir.listFiles()?.forEach { file ->
            if (file.isFile && isArtifact(file)) {
                artifacts.add(createScannedArtifact(file))
            }
        }

        return artifacts
    }

    private fun scanDir(dir: File, results: MutableList<ScannedArtifact>) {
        dir.walkTopDown().forEach { file ->
            if (file.isFile && isArtifact(file)) {
                results.add(createScannedArtifact(file))
            }
        }
    }

    private fun isArtifact(file: File): Boolean {
        val ext = file.extension.lowercase()
        return ext in listOf("apk", "aab", "zip", "jar", "aar")
    }

    private fun createScannedArtifact(file: File): ScannedArtifact {
        val ext = file.extension.lowercase()
        val type = when (ext) {
            "apk" -> "APK"
            "aab" -> "AAB"
            "zip" -> "ZIP"
            "jar" -> "JAR"
            "aar" -> "AAR"
            else -> "OTHER"
        }
        return ScannedArtifact(
            file = file,
            type = type,
            sizeBytes = file.length(),
            checksum = computeMd5(file),
            isInstallable = ext == "apk"
        )
    }

    private fun computeMd5(file: File): String {
        return try {
            val md = MessageDigest.getInstance("MD5")
            file.inputStream().use { input ->
                val buffer = ByteArray(8192)
                var read: Int
                while (input.read(buffer).also { read = it } != -1) {
                    md.update(buffer, 0, read)
                }
            }
            md.digest().joinToString("") { "%02x".format(it) }
        } catch (e: Exception) {
            ""
        }
    }
}