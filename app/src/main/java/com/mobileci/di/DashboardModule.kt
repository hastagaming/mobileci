package com.mobileci.di

import com.mobileci.build.BuildHistory
import com.mobileci.build.LogCollector
import com.mobileci.dashboard.DashboardServer
import com.mobileci.data.repository.ArtifactRepository
import com.mobileci.data.repository.BuildRepository
import com.mobileci.data.repository.ProjectRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DashboardModule {

    @Provides
    @Singleton
    fun provideBuildHistory(
        buildRepository: BuildRepository,
        projectRepository: ProjectRepository,
        artifactRepository: ArtifactRepository
    ): BuildHistory {
        return BuildHistory(
            buildRepository,
            projectRepository,
            artifactRepository
        )
    }

    @Provides
    @Singleton
    fun provideDashboardServer(
        buildHistory: BuildHistory,
        buildRepository: BuildRepository,
        projectRepository: ProjectRepository,
        artifactRepository: ArtifactRepository,
        logCollector: LogCollector
    ): DashboardServer {
        return DashboardServer(
            buildHistory,
            buildRepository,
            projectRepository,
            artifactRepository,
            logCollector
        )
    }
}