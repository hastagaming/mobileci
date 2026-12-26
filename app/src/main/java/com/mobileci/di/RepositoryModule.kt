package com.mobileci.di

import com.mobileci.data.database.*
import com.mobileci.data.repository.*
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object RepositoryModule {

    @Provides
    @Singleton
    fun provideProjectRepository(projectDao: ProjectDao): ProjectRepository =
        ProjectRepository(projectDao)

    @Provides
    @Singleton
    fun provideBuildRepository(buildDao: BuildDao): BuildRepository =
        BuildRepository(buildDao)

    @Provides
    @Singleton
    fun provideArtifactRepository(artifactDao: ArtifactDao): ArtifactRepository =
        ArtifactRepository(artifactDao)

    @Provides
    @Singleton
    fun provideWorkflowRepository(workflowDao: WorkflowDao): WorkflowRepository =
        WorkflowRepository(workflowDao)
}