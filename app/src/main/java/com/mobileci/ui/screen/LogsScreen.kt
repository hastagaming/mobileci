package com.mobileci.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Article
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.mobileci.ui.theme.Accent
import com.mobileci.ui.theme.Background
import com.mobileci.ui.theme.Primary
import com.mobileci.ui.theme.Secondary
import com.mobileci.ui.theme.StatusFailed
import com.mobileci.ui.theme.Surface
import com.mobileci.ui.theme.TextDisabled
import com.mobileci.ui.theme.TextSecondary
import com.mobileci.ui.viewmodel.BuildsViewModel

@Composable
fun LogsScreen(
    navController: NavController,
    viewModel: BuildsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()

    LaunchedEffect(uiState.buildLogs.size) {
        if (uiState.buildLogs.isNotEmpty()) {
            listState.animateScrollToItem(uiState.buildLogs.size - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
    ) {
        Text(
            text = "Logs",
            modifier = Modifier.padding(16.dp),
            style = MaterialTheme.typography.headlineMedium,
            color = Primary,
            fontWeight = FontWeight.Bold
        )

        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(uiState.builds.take(30), key = { it.id }) { build ->
                FilterChip(
                    selected = uiState.selectedBuild?.id == build.id,
                    onClick = { viewModel.selectBuild(build) },
                    label = {
                        Text(
                            text = "#${build.buildNumber}",
                            style = MaterialTheme.typography.labelSmall
                        )
                    },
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

        if (uiState.selectedBuild == null) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Filled.Article,
                        contentDescription = null,
                        tint = TextDisabled,
                        modifier = Modifier.size(64.dp)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Select a build above to view its log",
                        color = TextDisabled,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF08081A))
            ) {
                if (uiState.isLoadingLogs) {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center),
                        color = Primary
                    )
                } else if (uiState.buildLogs.isEmpty()) {
                    Text(
                        text = "No log output available",
                        modifier = Modifier.align(Alignment.Center),
                        color = TextDisabled,
                        style = MaterialTheme.typography.bodySmall
                    )
                } else {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        items(uiState.buildLogs.size) { index ->
                            val line = uiState.buildLogs[index]

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "${index + 1}",
                                    color = Color(0xFF444466),
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace,
                                    modifier = Modifier.width(30.dp)
                                )

                                Text(
                                    text = line.trimEnd(),
                                    color = logLineColor(line),
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace,
                                    lineHeight = 15.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

fun logLineColor(line: String): Color {
    return when {
        line.contains("ERROR", ignoreCase = true) -> StatusFailed
        line.contains("FAILED", ignoreCase = true) -> StatusFailed
        line.contains("WARNING", ignoreCase = true) -> Accent
        line.startsWith("===") -> Primary
        line.startsWith("$") -> Secondary
        else -> Color(0xFFB0B0C8)
    }
}