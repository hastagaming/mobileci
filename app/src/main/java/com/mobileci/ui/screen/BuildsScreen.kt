package com.mobileci.ui.screen

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.font.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.compose.ui.font.*
import com.mobileci.data.entity.BuildEntity
import com.mobileci.ui.theme.*
import com.mobileci.ui.viewmodel.BuildsViewModel
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun BuildsScreen(
    navController: NavController,
    viewModel: BuildsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val filteredBuilds = viewModel.getFilteredBuilds()

    Row(modifier = Modifier.fillMaxSize().background(Background)) {
        // Left panel: build list
        Column(
            modifier = Modifier
                .weight(if (uiState.selectedBuild != null) 0.4f else 1f)
                .fillMaxHeight()
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Builds",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Primary,
                    fontWeight = FontWeight.Bold
                )
                if (uiState.currentBuildId != null) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), color = StatusRunning, strokeWidth = 2.dp)
                        Text("Running", color = StatusRunning, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            // Filter chips
            LazyRow(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val statuses = listOf("ALL", "SUCCESS", "FAILED", "RUNNING", "QUEUED", "CANCELLED")
                items(statuses) { status ->
                    FilterChip(
                        selected = uiState.filterStatus == status,
                        onClick = { viewModel.setFilter(status) },
                        label = { Text(status, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Primary,
                            selectedLabelColor = Color.White,
                            containerColor = Surface,
                            labelColor = TextSecondary
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (filteredBuilds.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No builds found", color = TextDisabled)
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredBuilds, key = { it.id }) { build ->
                        BuildListItem(
                            build = build,
                            isSelected = uiState.selectedBuild?.id == build.id,
                            isRunning = uiState.currentBuildId == build.id,
                            onClick = { viewModel.selectBuild(build) },
                            onDelete = { viewModel.deleteBuild(build) }
                        )
                    }
                }
            }
        }

        // Right panel: logs
        uiState.selectedBuild?.let { build ->
            VerticalDivider(color = Border, thickness = 1.dp)
            Column(
                modifier = Modifier
                    .weight(0.6f)
                    .fillMaxHeight()
                    .background(Background)
            ) {
                BuildDetailPanel(
                    build = build,
                    logs = uiState.buildLogs,
                    isLoading = uiState.isLoadingLogs,
                    isRunning = uiState.currentBuildId == build.id,
                    onCancel = { viewModel.cancelSelectedBuild() },
                    onClose = { viewModel.selectBuild(build) }
                )
            }
        }
    }
}

@Composable
fun BuildListItem(
    build: BuildEntity,
    isSelected: Boolean,
    isRunning: Boolean,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val statusColor = statusToColor(build.status)
    val statusBg = statusToBg(build.status)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) Surface else CardBackground
        ),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (isSelected) Primary else Border)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(statusBg),
                contentAlignment = Alignment.Center
            ) {
                if (isRunning) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), color = StatusRunning, strokeWidth = 2.dp)
                } else {
                    Text(
                        text = "#${build.buildNumber}",
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColor,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = build.workflowName.ifBlank { "Build #${build.buildNumber}" },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1
                )
                Text(
                    text = SimpleDateFormat("MM/dd HH:mm", Locale.getDefault())
                        .format(Date(build.startedAt)),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Filled.Delete, null, tint = TextDisabled, modifier = Modifier.size(14.dp))
            }
        }
    }
}

@Composable
fun BuildDetailPanel(
    build: BuildEntity,
    logs: List<String>,
    isLoading: Boolean,
    isRunning: Boolean,
    onCancel: () -> Unit,
    onClose: () -> Unit
) {
    val listState = rememberLazyListState()

    LaunchedEffect(logs.size) {
        if (logs.isNotEmpty()) {
            listState.animateScrollToItem(logs.size - 1)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Build #${build.buildNumber}",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${build.status} • ${build.trigger}",
                    style = MaterialTheme.typography.labelSmall,
                    color = statusToColor(build.status)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (isRunning) {
                    TextButton(onClick = onCancel) {
                        Text("Cancel", color = StatusFailed)
                    }
                }
            }
        }

        // Build info
        Card(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
            colors = CardDefaults.cardColors(containerColor = Surface),
            shape = RoundedCornerShape(8.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                BuildInfoRow("Command", build.command.take(80))
                BuildInfoRow("Duration", formatDuration(build.durationMs))
                BuildInfoRow("Exit Code", if (build.exitCode == -1) "-" else build.exitCode.toString())
                if (build.commitHash.isNotBlank()) {
                    BuildInfoRow("Commit", build.commitHash.take(8))
                }
                if (build.matrixKey.isNotBlank()) {
                    BuildInfoRow("Matrix", build.matrixKey)
                }
                if (build.retryCount > 0) {
                    BuildInfoRow("Retry", "${build.retryCount}/${build.maxRetries}")
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Log header
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Log Output", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
            Text("${logs.size} lines", style = MaterialTheme.typography.labelSmall, color = TextDisabled)
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Log viewer
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 4.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF0A0A1A))
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center),
                    color = Primary
                )
            } else if (logs.isEmpty()) {
                Text(
                    text = "No log output",
                    modifier = Modifier.align(Alignment.Center),
                    color = TextDisabled,
                    style = MaterialTheme.typography.bodySmall
                )
            } else {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(8.dp)
                ) {
                    items(logs.size) { index ->
                        val line = logs[index]
                        val color = when {
                            line.startsWith("ERROR") || line.contains("FAILED") -> StatusFailed
                            line.startsWith("===") -> Primary
                            line.startsWith("$") -> Secondary
                            line.startsWith("WARNING") || line.startsWith("WARN") -> Accent
                            else -> Color(0xFFB0B0C8)
                        }
                        Text(
                            text = line,
                            color = color,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            lineHeight = 16.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BuildInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        Text(value, style = MaterialTheme.typography.labelSmall, color = TextPrimary, fontWeight = FontWeight.Medium)
    }
}

fun statusToColor(status: String) = when (status) {
    "SUCCESS" -> StatusSuccess
    "FAILED" -> StatusFailed
    "RUNNING" -> StatusRunning
    "QUEUED" -> StatusQueued
    else -> TextSecondary
}

fun statusToBg(status: String) = when (status) {
    "SUCCESS" -> StatusSuccessBackground
    "FAILED" -> StatusFailedBackground
    "RUNNING" -> StatusRunningBackground
    "QUEUED" -> StatusQueuedBackground
    else -> Surface
}

fun formatDuration(ms: Long): String {
    if (ms <= 0L) return "-"
    val sec = ms / 1000
    return if (sec < 60) "${sec}s" else "${sec / 60}m ${sec % 60}s"
}