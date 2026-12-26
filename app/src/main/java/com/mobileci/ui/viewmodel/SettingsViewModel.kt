package com.mobileci.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mobileci.cache.CacheInfo
import com.mobileci.cache.CacheManager
import com.mobileci.dashboard.DashboardServer
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val caches: List<CacheInfo> = emptyList(),
    val totalSize: String = "0 B",
    val isLoading: Boolean = false,
    val message: String? = null
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val cacheManager: CacheManager,
    private val dashboardServer: DashboardServer
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }

            val list = cacheManager.getCacheInfoList()
            val total = cacheManager.getTotalCacheSize()

            _uiState.update {
                it.copy(
                    caches = list,
                    totalSize = cacheManager.formatSize(total),
                    isLoading = false
                )
            }
        }
    }

    fun clearCache(name: String) {
        viewModelScope.launch {
            val ok = cacheManager.clearCache(name)

            val text = if (ok) {
                "$name cache cleared"
            } else {
                "Failed to clear $name cache"
            }

            postMessage(text)
            refresh()
        }
    }

    fun clearAllCaches() {
        viewModelScope.launch {
            cacheManager.clearAllCaches()

            postMessage("All caches cleared")
            refresh()
        }
    }

    fun formatSize(bytes: Long): String = cacheManager.formatSize(bytes)

    fun dashboardUrl(): String = dashboardServer.getUrl()

    fun isDashboardRunning(): Boolean = dashboardServer.isRunning

    fun postMessage(text: String) {
        _uiState.update { it.copy(message = text) }
    }

    fun clearMessage() {
        _uiState.update { it.copy(message = null) }
    }
}