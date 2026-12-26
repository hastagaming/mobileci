package com.mobileci.artifact

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ApkInstaller @Inject constructor(
    private val context: Context
) {
    suspend fun install(apkPath: String): Boolean = withContext(Dispatchers.Main) {
        try {
            val apkFile = File(apkPath)
            if (!apkFile.exists()) return@withContext false

            val uri: Uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    apkFile
                )
            } else {
                Uri.fromFile(apkFile)
            }

            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }

            context.startActivity(intent)
            true
        } catch (e: Exception) {
            android.util.Log.e("ApkInstaller", "Failed to install APK", e)
            false
        }
    }

    fun canInstall(apkPath: String): Boolean {
        val file = File(apkPath)
        return file.exists() && file.extension.equals("apk", ignoreCase = true)
    }
}