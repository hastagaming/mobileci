package com.mobileci.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0,

    @ColumnInfo(name = "name")
    val name: String,

    @ColumnInfo(name = "path")
    val path: String,

    @ColumnInfo(name = "description")
    val description: String = "",

    @ColumnInfo(name = "workflow_path")
    val workflowPath: String = ".mobileci/workflow.yml",

    @ColumnInfo(name = "git_branch")
    val gitBranch: String = "main",

    @ColumnInfo(name = "auto_build")
    val autoBuild: Boolean = false,

    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis(),

    @ColumnInfo(name = "updated_at")
    val updatedAt: Long = System.currentTimeMillis(),

    @ColumnInfo(name = "last_build_status")
    val lastBuildStatus: String = "NONE",

    @ColumnInfo(name = "last_build_at")
    val lastBuildAt: Long = 0L,

    @ColumnInfo(name = "total_builds")
    val totalBuilds: Int = 0
)