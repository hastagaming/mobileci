package com.mobileci

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class MobileCIApplication : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .setMinimumLoggingLevel(android.util.Log.INFO)
            .build()

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager = getSystemService(NotificationManager::class.java)

            val buildChannel = NotificationChannel(
                CHANNEL_BUILD,
                "Build Status",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifications for build success and failure"
                enableVibration(true)
                setShowBadge(true)
            }

            val progressChannel = NotificationChannel(
                CHANNEL_PROGRESS,
                "Build Progress",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Ongoing build progress notifications"
                setShowBadge(false)
            }

            val gitChannel = NotificationChannel(
                CHANNEL_GIT,
                "Git Monitor",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Git commit detection notifications"
            }

            notificationManager.createNotificationChannels(
                listOf(buildChannel, progressChannel, gitChannel)
            )
        }
    }

    companion object {
        const val CHANNEL_BUILD = "mobileci_build"
        const val CHANNEL_PROGRESS = "mobileci_progress"
        const val CHANNEL_GIT = "mobileci_git"
    }
}