package com.mobileci.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "builds",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["project_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("project_id")]
)
data class BuildEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0,

    @ColumnInfo(name = "project_id")
    val projectId: Long,

    @ColumnInfo(name = "build_number")
    val buildNumber: Int,

    @ColumnInfo(name = "status")
    val status: String, // QUEUED, RUNNING, SUCCESS, FAILED, CANCELLED

    @ColumnInfo(name = "trigger")
    val trigger: String = "MANUAL", // MANUAL, GIT, SCHEDULED

    @ColumnInfo(name = "workflow_name")
    val workflowName: String = "",

    @ColumnInfo(name = "job_name")
    val jobName: String = "",

    @ColumnInfo(name = "command")
    val command: String = "",

    @ColumnInfo(name = "exit_code")
    val exitCode: Int = -1,

    @ColumnInfo(name = "log_path")
    val logPath: String = "",

    @ColumnInfo(name = "duration_ms")
    val durationMs: Long = 0L,

    @ColumnInfo(name = "started_at")
    val startedAt: Long = System.currentTimeMillis(),

    @ColumnInfo(name = "finished_at")
    val finishedAt: Long = 0L,

    @ColumnInfo(name = "retry_count")
    val retryCount: Int = 0,

    @ColumnInfo(name = "max_retries")
    val maxRetries: Int = 0,

    @ColumnInfo(name = "commit_hash")
    val commitHash: String = "",

    @ColumnInfo(name = "commit_message")
    val commitMessage: String = "",

    @ColumnInfo(name = "matrix_key")
    val matrixKey: String = "",

    @ColumnInfo(name = "error_message")
    val errorMessage: String = ""
)