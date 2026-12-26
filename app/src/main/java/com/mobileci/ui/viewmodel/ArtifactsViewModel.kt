package com.mobileci.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mobileci.artifact.ArtifactManager
import com.mobileci.artifact.ApkInstaller
import com.mobileci.data.entity.ArtifactEntity
import com.mobileci.data.repository.ArtifactRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ArtifactsUiState(
    val artifacts: List<ArtifactEntity> = emptyList(),
    val filterType: String = "ALL",
    val isLoading: Boolean = false,
    val message: String? = null
)

@HiltViewModel
class ArtifactsViewModel @Inject constructor(
    private val artifactRepository: ArtifactRepository,
    private val artifactManager: ArtifactManager,
    private val apkInstaller: ApkInstaller
) : ViewModel() {

    private val _uiState = MutableStateFlow(ArtifactsUiState())
    val uiState: StateFlow<ArtifactsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            artifactRepository.getAllArtifacts().collect { artifacts ->
                _uiState.update { it.copy(artifacts = artifacts, isLoading = false) }
            }
        }
    }

    fun setFilter(type: String) = _uiState.update { it.copy(filterType = type) }

    fun getFilteredArtifacts(): List<ArtifactEntity> {
        val type = _uiState.value.filterType
        return if (type == "ALL") _uiState.value.artifacts
        else _uiState.value.artifacts.filter { it.type == type }
    }

    fun installArtifact(artifact: ArtifactEntity) {
        viewModelScope.launch {
            val success = artifactManager.installApk(artifact.id)
            _uiState.update {
                it.copy(message = if (success) "Installing ${artifact.name}" else "Install failed")
            }
        }
    }

    fun deleteArtifact(artifact: ArtifactEntity) {
        viewModelScope.launch {
            val success = artifactManager.deleteArtifact(artifact.id)
            _uiState.update {
                it.copy(message = if (success) "Deleted ${artifact.name}" else "Delete failed")
            }
        }
    }

    fun formatSize(bytes: Long): String = artifactManager.formatSize(bytes)

    fun clearMessage() = _uiState.update { it.copy(message = null) }
}