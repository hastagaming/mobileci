package com.mobileci.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mobileci.build.BuildQueue
import com.mobileci.build.LogCollector
import com.mobileci.data.entity.BuildEntity
import com.mobileci.data.repository.BuildRepository
import com.mobileci.data.repository.ProjectRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class BuildsUiState(
    val builds: List<BuildEntity> = emptyList(),
    val selectedBuild: BuildEntity? = null,
    val buildLogs: List<String> = emptyList(),
    val isLoadingLogs: Boolean = false,
    val currentBuildId: Long? = null,
    val filterStatus: String = "ALL"
)

@HiltViewModel
class BuildsViewModel @Inject constructor(
    private val buildRepository: BuildRepository,
    private val projectRepository: ProjectRepository,
    private val buildQueue: BuildQueue,
    private val logCollector: LogCollector
) : ViewModel() {

    private val _uiState = MutableStateFlow(BuildsUiState())
    val uiState: StateFlow<BuildsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                buildRepository.getRecentBuilds(100),
                buildQueue.currentBuildId,
                buildQueue.buildLogs
            ) { builds, currentId, logs ->
                Triple(builds, currentId, logs)
            }.collect { (builds, currentId, logs) ->
                val selectedBuild = _uiState.value.selectedBuild
                val currentLogs = selectedBuild?.let {
                    logs[it.id]?.toList() ?: emptyList()
                } ?: emptyList()

                _uiState.update {
                    it.copy(
                        builds = builds,
                        currentBuildId = currentId,
                        buildLogs = if (selectedBuild != null && currentId == selectedBuild.id) currentLogs else it.buildLogs
                    )
                }
            }
        }
    }

    fun selectBuild(build: BuildEntity) {
        _uiState.update { it.copy(selectedBuild = build, isLoadingLogs = true, buildLogs = emptyList()) }
        loadLogsForBuild(build)
    }

    private fun loadLogsForBuild(build: BuildEntity) {
        viewModelScope.launch {
            // Check in-memory logs first (for running builds)
            val memLogs = buildQueue.getLogsForBuild(build.id)
            if (memLogs.isNotEmpty()) {
                _uiState.update { it.copy(buildLogs = memLogs, isLoadingLogs = false) }
                return@launch
            }

            // Otherwise read from file
            val fileLog = logCollector.readLog(build.id)
            val lines = if (fileLog.isNotEmpty()) fileLog.lines() else emptyList()
            _uiState.update { it.copy(buildLogs = lines, isLoadingLogs = false) }
        }
    }

    fun cancelSelectedBuild() {
        viewModelScope.launch {
            val selected = _uiState.value.selectedBuild ?: return@launch
            buildRepository.updateBuildStatus(
                buildId = selected.id,
                status = "CANCELLED",
                exitCode = -1,
                finishedAt = System.currentTimeMillis(),
                durationMs = System.currentTimeMillis() - selected.startedAt,
                errorMessage = "Cancelled by user"
            )
        }
    }

    fun deleteBuild(build: BuildEntity) {
        viewModelScope.launch {
            buildRepository.deleteBuild(build)
            if (_uiState.value.selectedBuild?.id == build.id) {
                _uiState.update { it.copy(selectedBuild = null, buildLogs = emptyList()) }
            }
        }
    }

    fun setFilter(status: String) {
        _uiState.update { it.copy(filterStatus = status) }
    }

    fun getFilteredBuilds(): List<BuildEntity> {
        val builds = _uiState.value.builds
        val filter = _uiState.value.filterStatus
        return if (filter == "ALL") builds else builds.filter { it.status == filter }
    }

    suspend fun getProjectName(projectId: Long): String {
        return projectRepository.getProjectById(projectId)?.name ?: "Unknown"
    }
}