package com.mobileci.di

import android.content.Context
import androidx.room.Room
import com.mobileci.data.database.*
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideMobileCIDatabase(@ApplicationContext context: Context): MobileCIDatabase {
        return Room.databaseBuilder(
            context,
            MobileCIDatabase::class.java,
            "mobileci.db"
        )
            .fallbackToDestructiveMigration()
            .build()
    }

    @Provides
    fun provideProjectDao(db: MobileCIDatabase): ProjectDao = db.projectDao()

    @Provides
    fun provideBuildDao(db: MobileCIDatabase): BuildDao = db.buildDao()

    @Provides
    fun provideArtifactDao(db: MobileCIDatabase): ArtifactDao = db.artifactDao()

    @Provides
    fun provideWorkflowDao(db: MobileCIDatabase): WorkflowDao = db.workflowDao()
}