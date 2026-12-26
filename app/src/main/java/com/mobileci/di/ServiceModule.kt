package com.mobileci.di

import android.content.Context
import com.mobileci.artifact.ArtifactManager
import com.mobileci.artifact.ArtifactScanner
import com.mobileci.artifact.ApkInstaller
import com.mobileci.build.BuildQueue
import com.mobileci.build.BuildRunner
import com.mobileci.build.LogCollector
import com.mobileci.build.RetryManager
import com.mobileci.cache.CacheManager
import com.mobileci.data.repository.ArtifactRepository
import com.mobileci.data.repository.BuildRepository
import com.mobileci.data.repository.ProjectRepository
import com.mobileci.data.repository.WorkflowRepository
import com.mobileci.git.GitMonitor
import com.mobileci.monitor.CpuMonitor
import com.mobileci.monitor.MemoryMonitor
import com.mobileci.monitor.BatteryMonitor
import com.mobileci.monitor.StorageMonitor
import com.mobileci.notification.MobileCINotificationManager
import com.mobileci.workflow.WorkflowEngine
import com.mobileci.workflow.WorkflowParser
import com.mobileci.runtime.RootfsCommandBuilder
import com.mobileci.runtime.RuntimeSettings
import androidx.work.WorkManager
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object ServiceModule {

    @Provides
    @Singleton
    fun provideWorkflowParser(): WorkflowParser = WorkflowParser()

    @Provides
    @Singleton
    fun provideLogCollector(@ApplicationContext context: Context): LogCollector =
        LogCollector(context)

    @Provides
    @Singleton
    fun provideBuildRunner(
        @ApplicationContext context: Context,
        logCollector: LogCollector,
        runtimeSettings: RuntimeSettings,
        commandBuilder: RootfsCommandBuilder
    ): BuildRunner {
        return BuildRunner(
            context,
            logCollector,
            runtimeSettings,
            commandBuilder
        )
    }

    @Provides
    @Singleton
    fun provideRetryManager(): RetryManager = RetryManager()

    @Provides
    @Singleton
    fun provideNotificationManager(
        @ApplicationContext context: Context
    ): MobileCINotificationManager = MobileCINotificationManager(context)

    @Provides
    @Singleton
    fun provideArtifactScanner(): ArtifactScanner = ArtifactScanner()

    @Provides
    @Singleton
    fun provideApkInstaller(@ApplicationContext context: Context): ApkInstaller =
        ApkInstaller(context)

    @Provides
    @Singleton
    fun provideArtifactManager(
        artifactScanner: ArtifactScanner,
        artifactRepository: ArtifactRepository,
        apkInstaller: ApkInstaller
    ): ArtifactManager = ArtifactManager(artifactScanner, artifactRepository, apkInstaller)

    @Provides
    @Singleton
    fun provideBuildQueue(
        buildRepository: BuildRepository,
        projectRepository: ProjectRepository,
        workflowParser: WorkflowParser,
        buildRunner: BuildRunner,
        artifactManager: ArtifactManager,
        notificationManager: MobileCINotificationManager,
        retryManager: RetryManager
    ): BuildQueue = BuildQueue(
        buildRepository,
        projectRepository,
        workflowParser,
        buildRunner,
        artifactManager,
        notificationManager,
        retryManager
    )

    @Provides
    @Singleton
    fun provideWorkflowEngine(
        workflowParser: WorkflowParser,
        buildQueue: BuildQueue,
        buildRepository: BuildRepository,
        projectRepository: ProjectRepository
    ): WorkflowEngine = WorkflowEngine(workflowParser, buildQueue, buildRepository, projectRepository)

    @Provides
    @Singleton
    fun provideCacheManager(@ApplicationContext context: Context): CacheManager =
        CacheManager(context)

    @Provides
    @Singleton
    fun provideGitMonitor(
        @ApplicationContext context: Context,
        workflowEngine: WorkflowEngine,
        projectRepository: ProjectRepository
    ): GitMonitor = GitMonitor(context, workflowEngine, projectRepository)

    @Provides
    @Singleton
    fun provideCpuMonitor(): CpuMonitor = CpuMonitor()

    @Provides
    @Singleton
    fun provideMemoryMonitor(@ApplicationContext context: Context): MemoryMonitor =
        MemoryMonitor(context)

    @Provides
    @Singleton
    fun provideBatteryMonitor(@ApplicationContext context: Context): BatteryMonitor =
        BatteryMonitor(context)

    @Provides
    @Singleton
    fun provideStorageMonitor(): StorageMonitor = StorageMonitor()

    @Provides
    @Singleton
    fun provideWorkManager(
        @ApplicationContext context: Context
    ): WorkManager {
        return WorkManager.getInstance(context)
    }
}