package com.mobileci.notification

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.mobileci.MainActivity
import com.mobileci.MobileCIApplication
import com.mobileci.R
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MobileCINotificationManager @Inject constructor(
    private val context: Context
) {
    private val notificationManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    fun showBuildProgress(
        buildId: Long,
        buildNumber: Int,
        projectName: String
    ) {
        val notification = NotificationCompat.Builder(
            context,
            MobileCIApplication.CHANNEL_PROGRESS
        )
            .setSmallIcon(R.drawable.ic_build)
            .setContentTitle("Building #$buildNumber")
            .setContentText(projectName)
            .setProgress(0, 0, true)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(openAppIntent(buildId))
            .build()

        notificationManager.notify(buildId.toInt(), notification)
    }

    fun showBuildSuccess(
        buildId: Long,
        buildNumber: Int,
        projectName: String
    ) {
        notificationManager.cancel(buildId.toInt())

        val notification = NotificationCompat.Builder(
            context,
            MobileCIApplication.CHANNEL_BUILD
        )
            .setSmallIcon(R.drawable.ic_success)
            .setContentTitle("Build Success")
            .setContentText("#$buildNumber - $projectName")
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(openAppIntent(buildId))
            .addAction(
                R.drawable.ic_install,
                "Install",
                installIntent(buildId)
            )
            .addAction(
                R.drawable.ic_project,
                "Open",
                openAppIntent(buildId)
            )
            .addAction(
                R.drawable.ic_share,
                "Share",
                shareLogIntent(buildId)
            )
            .build()

        notificationManager.notify((buildId + 10000).toInt(), notification)
    }

    fun showBuildFailure(
        buildId: Long,
        buildNumber: Int,
        projectName: String,
        errorMsg: String
    ) {
        notificationManager.cancel(buildId.toInt())

        val detail = if (errorMsg.isBlank()) "Command exited with an error" else errorMsg

        val notification = NotificationCompat.Builder(
            context,
            MobileCIApplication.CHANNEL_BUILD
        )
            .setSmallIcon(R.drawable.ic_failed)
            .setContentTitle("Build Failed")
            .setContentText("#$buildNumber - $projectName")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("#$buildNumber - $projectName\n$detail")
            )
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(openAppIntent(buildId))
            .addAction(
                R.drawable.ic_logs,
                "View Log",
                openAppIntent(buildId)
            )
            .addAction(
                R.drawable.ic_retry,
                "Retry",
                retryIntent(buildId)
            )
            .addAction(
                R.drawable.ic_share,
                "Share Log",
                shareLogIntent(buildId)
            )
            .build()

        notificationManager.notify((buildId + 20000).toInt(), notification)
    }

    private fun installIntent(buildId: Long): PendingIntent {
        val intent = Intent(context, NotificationActions::class.java).apply {
            action = NotificationActions.ACTION_INSTALL
            putExtra("buildId", buildId)
        }

        return PendingIntent.getBroadcast(
            context,
            (buildId + 50000).toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun showGitCommitDetected(projectName: String, commitMessage: String) {
        val notification = NotificationCompat.Builder(context, MobileCIApplication.CHANNEL_GIT)
            .setSmallIcon(R.drawable.ic_build)
            .setContentTitle("New commit in $projectName")
            .setContentText(commitMessage)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        notificationManager.notify(System.currentTimeMillis().toInt(), notification)
    }

    fun cancelBuildNotification(buildId: Long) {
        notificationManager.cancel(buildId.toInt())
    }

    private fun openAppIntent(buildId: Long): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            putExtra("buildId", buildId)
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        return PendingIntent.getActivity(
            context,
            buildId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun retryIntent(buildId: Long): PendingIntent {
        val intent = Intent(context, NotificationActions::class.java).apply {
            action = NotificationActions.ACTION_RETRY
            putExtra("buildId", buildId)
        }
        return PendingIntent.getBroadcast(
            context,
            (buildId + 30000).toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun shareLogIntent(buildId: Long): PendingIntent {
        val intent = Intent(context, NotificationActions::class.java).apply {
            action = NotificationActions.ACTION_SHARE_LOG
            putExtra("buildId", buildId)
        }
        return PendingIntent.getBroadcast(
            context,
            (buildId + 40000).toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}