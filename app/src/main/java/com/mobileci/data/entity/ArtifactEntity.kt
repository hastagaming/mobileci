package com.mobileci.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "artifacts",
    foreignKeys = [
        ForeignKey(
            entity = BuildEntity::class,
            parentColumns = ["id"],
            childColumns = ["build_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("build_id")]
)
data class ArtifactEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0,

    @ColumnInfo(name = "build_id")
    val buildId: Long,

    @ColumnInfo(name = "project_id")
    val projectId: Long,

    @ColumnInfo(name = "name")
    val name: String,

    @ColumnInfo(name = "path")
    val path: String,

    @ColumnInfo(name = "type")
    val type: String, // APK, AAB, ZIP, OTHER

    @ColumnInfo(name = "size_bytes")
    val sizeBytes: Long = 0L,

    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis(),

    @ColumnInfo(name = "checksum")
    val checksum: String = "",

    @ColumnInfo(name = "is_installable")
    val isInstallable: Boolean = false
)