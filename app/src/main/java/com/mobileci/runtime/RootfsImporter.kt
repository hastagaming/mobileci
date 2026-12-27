package com.mobileci.runtime

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.system.Os
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.apache.commons.compress.archivers.tar.TarArchiveEntry
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.compressors.gzip.GzipCompressorInputStream
import org.apache.commons.compress.compressors.xz.XZCompressorInputStream
import java.io.BufferedInputStream
import java.io.File
import java.io.FilterInputStream
import java.io.IOException
import java.io.InputStream
import java.nio.file.Files
import javax.inject.Inject
import javax.inject.Singleton

data class ImportState(
    val running: Boolean = false,
    val progress: Float = 0f,
    val message: String = ""
)

private class CountingStream(
    source: InputStream
) : FilterInputStream(source) {

    var count = 0L
        private set

    override fun read(): Int {
        val value = super.read()

        if (value >= 0) count++

        return value
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        val read = super.read(buffer, offset, length)

        if (read > 0) count += read

        return read
    }
}

@Singleton
class RootfsImporter @Inject constructor(
    @ApplicationContext private val context: Context,
    private val runtimeSettings: RuntimeSettings
) {

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    private val _state = MutableStateFlow(ImportState())
    val state: StateFlow<ImportState> = _state.asStateFlow()

    fun importRootfs(uri: Uri) {
        launchImport("Extracting rootfs") {
            val name = displayName(uri)
                .removeSuffix(".gz")
                .removeSuffix(".xz")
                .removeSuffix(".tgz")
                .removeSuffix(".tar")

            val base = File(context.filesDir, "rootfs")
            val temp = File(base, ".importing")
            val target = File(base, safeName(name))

            deleteTree(temp)

            if (!temp.mkdirs()) {
                throw IOException("Cannot create ${temp.path}")
            }

            extract(uri, temp)

            val root = findRoot(temp)

            writeResolvConf(root)
            deleteTree(target)

            if (!root.renameTo(target)) {
                throw IOException("Cannot move rootfs into place")
            }

            deleteTree(temp)

            val current = runtimeSettings.current()

            runtimeSettings.save(
                current.copy(rootfsPath = target.absolutePath)
            )

            "Rootfs ready: ${target.name}"
        }
    }

    fun importLauncher(uri: Uri) {
        launchImport("Copying launcher") {
            val dir = File(context.filesDir, "runtime")

            dir.mkdirs()

            val target = File(dir, safeName(displayName(uri)))

            open(uri).use { input ->
                target.outputStream().use { output ->
                    input.copyTo(output)
                }
            }

            Os.chmod(target.absolutePath, 448)

            val current = runtimeSettings.current()

            runtimeSettings.save(
                current.copy(launcherPath = target.absolutePath)
            )

            "Launcher ready: ${target.name}"
        }
    }

    private fun launchImport(
        label: String,
        block: suspend () -> String
    ) {
        if (_state.value.running) return

        _state.value = ImportState(running = true, message = label)

        scope.launch {
            val result = try {
                block()
            } catch (e: Exception) {
                "Import failed: ${e.message}"
            }

            _state.value = ImportState(message = result)
        }
    }

    private fun open(uri: Uri): InputStream {
        return context.contentResolver.openInputStream(uri)
            ?: throw IOException("Cannot open selected file")
    }

    private fun extract(uri: Uri, root: File) {
        val total = fileSize(uri)
        val counter = CountingStream(open(uri))
        val buffered = BufferedInputStream(counter)

        buffered.mark(8)

        val first = buffered.read()
        val second = buffered.read()

        buffered.reset()

        val decoded: InputStream = when {
            first == 0x1F && second == 0x8B -> {
                GzipCompressorInputStream(buffered, true)
            }

            first == 0xFD && second == 0x37 -> {
                XZCompressorInputStream(buffered, true)
            }

            else -> buffered
        }

        TarArchiveInputStream(decoded).use { tar ->
            var entry = tar.nextEntry
            var files = 0

            while (entry != null) {
                extractEntry(tar, entry, root)
                files++

                if (files % 100 == 0 && total > 0) {
                    val progress = counter.count.toFloat() / total

                    _state.value = ImportState(
                        running = true,
                        progress = progress.coerceIn(0f, 1f),
                        message = "Extracting: $files files"
                    )
                }

                entry = tar.nextEntry
            }

            if (files == 0) {
                throw IOException("Not a valid tar archive")
            }
        }
    }

    private fun extractEntry(
        tar: TarArchiveInputStream,
        entry: TarArchiveEntry,
        root: File
    ) {
        val target = resolveEntry(root, entry.name) ?: return
        val parent = target.parentFile ?: return

        ensureInside(parent, root)

        if (entry.isDirectory) {
            if (!target.isDirectory) {
                Files.deleteIfExists(target.toPath())
                target.mkdirs()
            }

            Os.chmod(target.absolutePath, (entry.mode and 511) or 448)
            return
        }

        Files.deleteIfExists(target.toPath())

        when {
            entry.isSymbolicLink -> {
                Os.symlink(entry.linkName, target.absolutePath)
            }

            entry.isLink -> {
                copyHardLink(root, entry.linkName, target)
            }

            entry.isFile -> {
                target.outputStream().use { output ->
                    tar.copyTo(output)
                }

                Os.chmod(target.absolutePath, (entry.mode and 511) or 384)
            }
        }
    }

    private fun resolveEntry(root: File, name: String): File? {
        val parts = name
            .split('/')
            .filter { it.isNotEmpty() && it != "." }

        if (parts.isEmpty()) return null

        if (parts.contains("..")) {
            throw IOException("Unsafe path in archive: $name")
        }

        return File(root, parts.joinToString("/"))
    }

    private fun ensureInside(dir: File, root: File) {
        var existing = dir

        while (!existing.exists()) {
            existing = existing.parentFile ?: break
        }

        val rootPath = root.canonicalPath
        val path = existing.canonicalPath

        if (path != rootPath && !path.startsWith("$rootPath/")) {
            throw IOException("Archive writes outside rootfs: ${dir.path}")
        }

        dir.mkdirs()
    }

    private fun copyHardLink(root: File, linkName: String, target: File) {
        val source = resolveEntry(root, linkName) ?: return
        val parent = source.parentFile ?: return

        ensureInside(parent, root)

        if (Files.isSymbolicLink(source.toPath())) {
            Os.symlink(Os.readlink(source.absolutePath), target.absolutePath)
        } else if (source.isFile) {
            source.copyTo(target)

            val mode = Os.stat(source.absolutePath).st_mode

            Os.chmod(target.absolutePath, mode and 511)
        }
    }

    private fun findRoot(temp: File): File {
        val children = temp.listFiles().orEmpty()
        val only = children.singleOrNull()

        val wrapped = only != null &&
            only.isDirectory &&
            !Files.isSymbolicLink(only.toPath()) &&
            only.name !in listOf("usr", "etc", "bin")

        return if (wrapped) only!! else temp
    }

    private fun writeResolvConf(root: File) {
        val etc = File(root, "etc")

        if (!etc.isDirectory || Files.isSymbolicLink(etc.toPath())) return

        val resolv = File(etc, "resolv.conf")
        val isLink = Files.isSymbolicLink(resolv.toPath())

        if (isLink || !resolv.exists()) {
            Files.deleteIfExists(resolv.toPath())
            resolv.writeText("nameserver 1.1.1.1\nnameserver 8.8.8.8\n")
        }
    }

    private fun deleteTree(file: File) {
        val path = file.toPath()

        if (!Files.isSymbolicLink(path) && file.isDirectory) {
            file.listFiles()?.forEach { deleteTree(it) }
        }

        Files.deleteIfExists(path)
    }

    private fun safeName(name: String): String {
        val clean = name
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .trim('.')

        return clean.ifEmpty { "imported" }
    }

    private fun displayName(uri: Uri): String {
        return queryColumn(uri, OpenableColumns.DISPLAY_NAME) ?: "imported"
    }

    private fun fileSize(uri: Uri): Long {
        return queryColumn(uri, OpenableColumns.SIZE)?.toLongOrNull() ?: 0L
    }

    private fun queryColumn(uri: Uri, column: String): String? {
        val cursor = context.contentResolver.query(
            uri,
            arrayOf(column),
            null,
            null,
            null
        ) ?: return null

        cursor.use {
            return if (it.moveToFirst()) it.getString(0) else null
        }
    }
}