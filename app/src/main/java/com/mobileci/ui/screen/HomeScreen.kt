package com.mobileci.ui.screen

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.mobileci.data.entity.BuildEntity
import com.mobileci.ui.theme.*
import com.mobileci.ui.viewmodel.HomeViewModel
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun HomeScreen(
    navController: NavController,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "MobileCI",
                style = MaterialTheme.typography.headlineLarge,
                color = Primary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Local CI/CD for Android",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }

        // Current Build
        if (uiState.currentBuildId != null) {
            item {
                RunningBuildCard(buildId = uiState.currentBuildId!!)
            }
        }

        // Stats
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatCard(
                    modifier = Modifier.weight(1f),
                    title = "Total",
                    value = uiState.totalBuilds.toString(),
                    icon = Icons.Filled.Build,
                    color = Primary
                )
                StatCard(
                    modifier = Modifier.weight(1f),
                    title = "Success",
                    value = uiState.successBuilds.toString(),
                    icon = Icons.Filled.CheckCircle,
                    color = StatusSuccess
                )
                StatCard(
                    modifier = Modifier.weight(1f),
                    title = "Failed",
                    value = uiState.failedBuilds.toString(),
                    icon = Icons.Filled.Error,
                    color = StatusFailed
                )
                StatCard(
                    modifier = Modifier.weight(1f),
                    title = "Rate",
                    value = "${"%.0f".format(uiState.successRate * 100)}%",
                    icon = Icons.Filled.Analytics,
                    color = Accent
                )
            }
        }

        // Resource Monitor
        item {
            ResourceMonitorCard(
                cpuUsage = uiState.cpuUsage,
                memUsage = uiState.memoryInfo?.usagePercent ?: 0f,
                battery = uiState.batteryInfo?.level ?: 0,
                isCharging = uiState.batteryInfo?.isCharging ?: false,
                storageUsage = uiState.storageInfo?.usagePercent ?: 0f
            )
        }

        // Dashboard
        item {
            DashboardCard(
                isRunning = uiState.isDashboardRunning,
                url = uiState.dashboardUrl,
                onStart = { viewModel.startDashboard() },
                onStop = { viewModel.stopDashboard() }
            )
        }

        // Recent Builds
        item {
            Text(
                text = "Recent Builds",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                fontWeight = FontWeight.SemiBold
            )
        }

        if (uiState.recentBuilds.isEmpty()) {
            item {
                EmptyBuildCard()
            }
        } else {
            items(uiState.recentBuilds) { build ->
                BuildItemCard(build = build)
            }
        }
    }
}

@Composable
fun RunningBuildCard(buildId: Long) {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = EaseInOut),
            repeatMode = RepeatMode.Reverse
        ),
        label = "alpha"
    )

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = StatusRunningBackground),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(StatusRunning.copy(alpha = alpha))
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Build #$buildId Running",
                    style = MaterialTheme.typography.titleSmall,
                    color = StatusRunning,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Build in progress...",
                    style = MaterialTheme.typography.bodySmall,
                    color = StatusRunning.copy(alpha = 0.7f)
                )
            }
            CircularProgressIndicator(
                modifier = Modifier.size(24.dp),
                color = StatusRunning,
                strokeWidth = 2.dp
            )
        }
    }
}

@Composable
fun StatCard(
    modifier: Modifier = Modifier,
    title: String,
    value: String,
    icon: ImageVector,
    color: Color
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = CardBackground),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, Border)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = title, tint = color, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = value, style = MaterialTheme.typography.titleLarge, color = color, fontWeight = FontWeight.Bold)
            Text(text = title, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        }
    }
}

@Composable
fun ResourceMonitorCard(
    cpuUsage: Float,
    memUsage: Float,
    battery: Int,
    isCharging: Boolean,
    storageUsage: Float
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = CardBackground),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, Border)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "System Resources",
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(12.dp))
            ResourceBar(label = "CPU", value = cpuUsage, color = Primary)
            Spacer(modifier = Modifier.height(8.dp))
            ResourceBar(label = "RAM", value = memUsage, color = Secondary)
            Spacer(modifier = Modifier.height(8.dp))
            ResourceBar(label = "Storage", value = storageUsage, color = Accent)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "Battery", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (isCharging) {
                        Icon(Icons.Filled.BatteryChargingFull, null, tint = StatusSuccess, modifier = Modifier.size(16.dp))
                    }
                    Text(
                        text = "$battery%",
                        style = MaterialTheme.typography.bodySmall,
                        color = when {
                            battery <= 20 -> StatusFailed
                            battery <= 50 -> Accent
                            else -> StatusSuccess
                        },
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun ResourceBar(label: String, value: Float, color: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            modifier = Modifier.width(60.dp)
        )
        LinearProgressIndicator(
            progress = { (value / 100f).coerceIn(0f, 1f) },
            modifier = Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(3.dp)),
            color = color,
            trackColor = Border
        )
        Text(
            text = "${"%.1f".format(value)}%",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            modifier = Modifier.width(44.dp)
        )
    }
}

@Composable
fun DashboardCard(
    isRunning: Boolean,
    url: String,
    onStart: () -> Unit,
    onStop: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = CardBackground),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, Border)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(Icons.Filled.Dashboard, null, tint = Primary, modifier = Modifier.size(28.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = "Web Dashboard", style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.SemiBold)
                Text(
                    text = if (isRunning) url else "Not running",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isRunning) StatusSuccess else TextSecondary
                )
            }
            Button(
                onClick = if (isRunning) onStop else onStart,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isRunning) StatusFailedBackground else Primary
                ),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(text = if (isRunning) "Stop" else "Start", color = Color.White)
            }
        }
    }
}

@Composable
fun EmptyBuildCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = CardBackground),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, Border)
    ) {
        Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Filled.Build, null, tint = TextDisabled, modifier = Modifier.size(48.dp))
                Spacer(modifier = Modifier.height(8.dp))
                Text(text = "No builds yet", color = TextDisabled, style = MaterialTheme.typography.bodyMedium)
                Text(text = "Add a project and trigger a build", color = TextDisabled, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
fun BuildItemCard(build: BuildEntity) {
    val statusColor = when (build.status) {
        "SUCCESS" -> StatusSuccess
        "FAILED" -> StatusFailed
        "RUNNING" -> StatusRunning
        "QUEUED" -> StatusQueued
        else -> TextSecondary
    }
    val statusBg = when (build.status) {
        "SUCCESS" -> StatusSuccessBackground
        "FAILED" -> StatusFailedBackground
        "RUNNING" -> StatusRunningBackground
        "QUEUED" -> StatusQueuedBackground
        else -> Surface
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = CardBackground),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, Border)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(statusBg),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "#${build.buildNumber}",
                    style = MaterialTheme.typography.labelSmall,
                    color = statusColor,
                    fontWeight = FontWeight.Bold
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = build.workflowName.ifBlank { "Build #${build.buildNumber}" },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = buildDuration(build.durationMs),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
            Surface(
                color = statusBg,
                shape = RoundedCornerShape(6.dp)
            ) {
                Text(
                    text = build.status,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = statusColor,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

private fun buildDuration(ms: Long): String {
    if (ms <= 0L) return "In progress..."
    val sec = ms / 1000
    return if (sec < 60) "${sec}s" else "${sec / 60}m ${sec % 60}s"
}