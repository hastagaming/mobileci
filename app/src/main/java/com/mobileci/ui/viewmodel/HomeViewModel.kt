package com.mobileci.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.WorkManager
import com.mobileci.build.BuildHistory
import com.mobileci.build.BuildQueue
import com.mobileci.cache.CacheManager
import com.mobileci.dashboard.DashboardServer
import com.mobileci.data.entity.BuildEntity
import com.mobileci.data.entity.ProjectEntity
import com.mobileci.data.repository.BuildRepository
import com.mobileci.data.repository.ProjectRepository
import com.mobileci.git.GitMonitor
import com.mobileci.monitor.BatteryInfo
import com.mobileci.monitor.BatteryMonitor
import com.mobileci.monitor.CpuMonitor
import com.mobileci.monitor.MemoryInfo
import com.mobileci.monitor.MemoryMonitor
import com.mobileci.monitor.StorageInfo
import com.mobileci.monitor.StorageMonitor
import com.mobileci.worker.GitWorker
import com.mobileci.worker.QueueWorker
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HomeUiState(
    val recentBuilds: List<BuildEntity> = emptyList(),
    val projects: List<ProjectEntity> = emptyList(),
    val totalBuilds: Int = 0,
    val successBuilds: Int = 0,
    val failedBuilds: Int = 0,
    val successRate: Float = 0f,
    val isDashboardRunning: Boolean = false,
    val dashboardUrl: String = "",
    val currentBuildId: Long? = null,
    val cpuUsage: Float = 0f,
    val memoryInfo: MemoryInfo? = null,
    val batteryInfo: BatteryInfo? = null,
    val storageInfo: StorageInfo? = null
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val buildRepository: BuildRepository,
    private val projectRepository: ProjectRepository,
    private val buildQueue: BuildQueue,
    private val buildHistory: BuildHistory,
    private val dashboardServer: DashboardServer,
    private val cpuMonitor: CpuMonitor,
    private val memoryMonitor: MemoryMonitor,
    private val batteryMonitor: BatteryMonitor,
    private val storageMonitor: StorageMonitor,
    private val gitMonitor: GitMonitor,
    private val workManager: WorkManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        loadData()
        startMonitoring()
        startServices()
    }

    private fun loadData() {
        viewModelScope.launch {
            combine(
                buildRepository.getRecentBuilds(10),
                projectRepository.getAllProjects(),
                buildQueue.currentBuildId
            ) { builds, projects, currentBuildId ->
                Triple(builds, projects, currentBuildId)
            }.collect { (builds, projects, currentBuildId) ->
                val summary = buildHistory.getBuildSummary()
                _uiState.update {
                    it.copy(
                        recentBuilds = builds,
                        projects = projects,
                        totalBuilds = summary.totalBuilds,
                        successBuilds = summary.successBuilds,
                        failedBuilds = summary.failedBuilds,
                        successRate = summary.successRate,
                        currentBuildId = currentBuildId
                    )
                }
            }
        }
    }

    private fun startMonitoring() {
        viewModelScope.launch {
            cpuMonitor.getCpuUsageFlow(2000L).collect { cpu ->
                _uiState.update { it.copy(cpuUsage = cpu) }
            }
        }
        viewModelScope.launch {
            memoryMonitor.getMemoryInfoFlow(2000L).collect { mem ->
                _uiState.update { it.copy(memoryInfo = mem) }
            }
        }
        viewModelScope.launch {
            batteryMonitor.getBatteryFlow().collect { battery ->
                _uiState.update { it.copy(batteryInfo = battery) }
            }
        }
        viewModelScope.launch {
            storageMonitor.getStorageInfoFlow(5000L).collect { storage ->
                _uiState.update { it.copy(storageInfo = storage) }
            }
        }
    }

    private fun startServices() {
        buildQueue.startProcessing()
        scheduleBackgroundWorkers()
    }

    private fun scheduleBackgroundWorkers() {
        workManager.enqueueUniquePeriodicWork(
            QueueWorker.WORK_NAME,
            androidx.work.ExistingPeriodicWorkPolicy.KEEP,
            QueueWorker.buildPeriodicRequest()
        )
        workManager.enqueueUniquePeriodicWork(
            GitWorker.WORK_NAME,
            androidx.work.ExistingPeriodicWorkPolicy.KEEP,
            GitWorker.buildPeriodicRequest()
        )
    }

    fun startDashboard() {
        dashboardServer.start()
        _uiState.update {
            it.copy(
                isDashboardRunning = dashboardServer.isRunning,
                dashboardUrl = dashboardServer.getUrl()
            )
        }
    }

    fun stopDashboard() {
        dashboardServer.stop()
        _uiState.update { it.copy(isDashboardRunning = false) }
    }

    fun refreshDashboardStatus() {
        _uiState.update {
            it.copy(
                isDashboardRunning = dashboardServer.isRunning,
                dashboardUrl = if (dashboardServer.isRunning) dashboardServer.getUrl() else ""
            )
        }
    }
}