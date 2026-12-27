package com.mobileci.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.WorkManager
import com.mobileci.data.entity.ProjectEntity
import com.mobileci.data.repository.ProjectRepository
import com.mobileci.data.repository.WorkflowRepository
import com.mobileci.worker.BuildWorker
import com.mobileci.project.ProjectLocations
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

data class ProjectsUiState(
    val projects: List<ProjectEntity> = emptyList(),
    val searchQuery: String = "",
    val isLoading: Boolean = false,
    val error: String? = null,
    val showAddDialog: Boolean = false,
    val editingProject: ProjectEntity? = null
)

@HiltViewModel
class ProjectsViewModel @Inject constructor(
    private val projectRepository: ProjectRepository,
    private val workflowRepository: WorkflowRepository,
    private val workManager: WorkManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProjectsUiState())
    val uiState: StateFlow<ProjectsUiState> = _uiState.asStateFlow()

    private val _searchQuery = MutableStateFlow("")

    init {
        viewModelScope.launch {
            _searchQuery
                .debounce(300)
                .flatMapLatest { query ->
                    if (query.isBlank()) {
                        projectRepository.getAllProjects()
                    } else {
                        projectRepository.searchProjects(query)
                    }
                }
                .collect { projects ->
                    _uiState.update { it.copy(projects = projects, isLoading = false) }
                }
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun addProject(
        name: String,
        path: String,
        description: String,
        workflowPath: String,
        gitBranch: String,
        autoBuild: Boolean
    ) {
        if (ProjectLocations.sanitize(name).isEmpty() || path.isBlank()) {
            _uiState.update { it.copy(error = "Name and path are required") }
            return
        }

        val workflow = workflowPath
            .trim()
            .ifBlank { ".mobileci/workflow.yml" }

        viewModelScope.launch {
            val ready = withContext(Dispatchers.IO) {
                runCatching {
                    ProjectLocations.prepare(path.trim(), workflow)
                }.getOrDefault(false)
            }

            if (!ready) {
                _uiState.update {
                    it.copy(
                        showAddDialog = false,
                        error = "Cannot create folder. Grant All files access in Settings."
                    )
                }

                return@launch
            }

            projectRepository.addProject(
                ProjectEntity(
                    name = name.trim(),
                    path = path.trim(),
                    description = description.trim(),
                    workflowPath = workflow,
                    gitBranch = gitBranch.trim().ifBlank { "main" },
                    autoBuild = autoBuild
                )
            )

            _uiState.update { it.copy(showAddDialog = false, error = null) }
        }
    }

    fun updateProject(project: ProjectEntity) {
        viewModelScope.launch {
            projectRepository.updateProject(project.copy(updatedAt = System.currentTimeMillis()))
            _uiState.update { it.copy(editingProject = null) }
        }
    }

    fun deleteProject(project: ProjectEntity) {
        viewModelScope.launch {
            projectRepository.deleteProject(project)
        }
    }

    fun triggerBuild(project: ProjectEntity) {
        viewModelScope.launch {
            val workflowFile = File(project.path, project.workflowPath)
            val workflowContent = if (workflowFile.exists()) {
                workflowFile.readText()
            } else {
                generateDefaultWorkflow()
            }

            val request = BuildWorker.buildRequest(
                projectId = project.id,
                workflowContent = workflowContent,
                trigger = "MANUAL"
            )
            workManager.enqueue(request)
        }
    }

    private fun generateDefaultWorkflow(): String {
        return """
name: Default Build

on:
  manual:

jobs:
  build:
    run: ./gradlew assembleDebug
""".trimIndent()
    }

    fun showAddDialog() = _uiState.update { it.copy(showAddDialog = true, error = null) }
    fun hideAddDialog() = _uiState.update { it.copy(showAddDialog = false, error = null) }
    fun setEditingProject(project: ProjectEntity?) = _uiState.update { it.copy(editingProject = project) }
    fun clearError() = _uiState.update { it.copy(error = null) }
}