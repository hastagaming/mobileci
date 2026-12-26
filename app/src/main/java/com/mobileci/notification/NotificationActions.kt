package com.mobileci.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class NotificationActions : BroadcastReceiver() {

    @Inject
    lateinit var notificationManager: MobileCINotificationManager

    override fun onReceive(context: Context, intent: Intent) {
        val buildId = intent.getLongExtra("buildId", -1L)
        if (buildId == -1L) return

        when (intent.action) {
            ACTION_RETRY -> handleRetry(context, buildId)
            ACTION_SHARE_LOG -> handleShareLog(context, buildId)
            ACTION_INSTALL -> handleInstall(context, buildId)
        }
    }

    private fun handleRetry(context: Context, buildId: Long) {
        // Open app with retry action
        val launchIntent = context.packageManager
            .getLaunchIntentForPackage(context.packageName)?.apply {
                putExtra("action", "retry")
                putExtra("buildId", buildId)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        launchIntent?.let { context.startActivity(it) }
    }

    private fun handleShareLog(context: Context, buildId: Long) {
        CoroutineScope(Dispatchers.IO).launch {
            val logFile = java.io.File(context.filesDir, "logs/build_$buildId.log")
            if (!logFile.exists()) return@launch

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, logFile.readText())
                putExtra(Intent.EXTRA_SUBJECT, "MobileCI Build #$buildId Log")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Share Log").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
        }
    }

    private fun handleInstall(context: Context, buildId: Long) {
        val launchIntent = context.packageManager
            .getLaunchIntentForPackage(context.packageName)?.apply {
                putExtra("action", "install")
                putExtra("buildId", buildId)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        launchIntent?.let { context.startActivity(it) }
    }

    companion object {
        const val ACTION_RETRY = "com.mobileci.ACTION_RETRY"
        const val ACTION_SHARE_LOG = "com.mobileci.ACTION_SHARE_LOG"
        const val ACTION_INSTALL = "com.mobileci.ACTION_INSTALL"
    }
}