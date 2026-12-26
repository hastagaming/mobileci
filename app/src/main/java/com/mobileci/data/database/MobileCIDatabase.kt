package com.mobileci.data.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.mobileci.data.entity.ArtifactEntity
import com.mobileci.data.entity.BuildEntity
import com.mobileci.data.entity.ProjectEntity
import com.mobileci.data.entity.WorkflowEntity

@Database(
    entities = [
        ProjectEntity::class,
        BuildEntity::class,
        ArtifactEntity::class,
        WorkflowEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(DatabaseConverters::class)
abstract class MobileCIDatabase : RoomDatabase() {
    abstract fun projectDao(): ProjectDao
    abstract fun buildDao(): BuildDao
    abstract fun artifactDao(): ArtifactDao
    abstract fun workflowDao(): WorkflowDao
}

class DatabaseConverters {
    @androidx.room.TypeConverter
    fun fromStringList(value: List<String>): String {
        return value.joinToString("|")
    }

    @androidx.room.TypeConverter
    fun toStringList(value: String): List<String> {
        return if (value.isEmpty()) emptyList() else value.split("|")
    }

    @androidx.room.TypeConverter
    fun fromMap(value: Map<String, String>): String {
        return value.entries.joinToString(";") { "${it.key}=${it.value}" }
    }

    @androidx.room.TypeConverter
    fun toMap(value: String): Map<String, String> {
        if (value.isEmpty()) return emptyMap()
        return value.split(";").associate {
            val parts = it.split("=", limit = 2)
            if (parts.size == 2) parts[0] to parts[1] else parts[0] to ""
        }
    }
}