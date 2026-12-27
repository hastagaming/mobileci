package com.mobileci.ui.screen

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.mobileci.ui.theme.Background
import com.mobileci.ui.theme.Border
import com.mobileci.ui.theme.CardBackground
import com.mobileci.ui.theme.Primary
import com.mobileci.ui.theme.StatusFailed
import com.mobileci.ui.theme.StatusSuccess
import com.mobileci.ui.theme.TextPrimary
import com.mobileci.ui.theme.TextSecondary
import com.mobileci.ui.viewmodel.SettingsViewModel

@Composable
fun SettingsScreen(
    navController: NavController,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    val hasAllFiles = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        Environment.isExternalStorageManager()
    } else {
        true
    }

    LaunchedEffect(uiState.message) {
        val message = uiState.message

        if (message != null) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearMessage()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.headlineMedium,
                color = Primary,
                fontWeight = FontWeight.Bold
            )

            SettingsCard(title = "Storage Access") {
                Text(
                    text = if (hasAllFiles) "All files access granted" else "All files access not granted",
                    color = if (hasAllFiles) StatusSuccess else StatusFailed,
                    style = MaterialTheme.typography.bodyMedium
                )

                Text(
                    text = "Required to read project folders and build outputs.",
                    color = TextSecondary,
                    style = MaterialTheme.typography.bodySmall
                )

                if (!hasAllFiles && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    Spacer(modifier = Modifier.height(8.dp))

                    Button(
                        onClick = {
                            val intent = Intent(
                                Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                                Uri.parse("package:${context.packageName}")
                            )

                            context.startActivity(intent)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Primary)
                    ) {
                        Text("Grant Access")
                    }
                }
            }

            SettingsCard(title = "Web Dashboard") {
                val running = viewModel.isDashboardRunning()

                Text(
                    text = if (running) viewModel.dashboardUrl() else "Not running",
                    color = if (running) StatusSuccess else TextSecondary,
                    style = MaterialTheme.typography.bodyMedium
                )

                Text(
                    text = "Start or stop the dashboard from the Home tab.",
                    color = TextSecondary,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            RootfsImportCard()

            RootfsSettingsCard(
                onMessage = { viewModel.postMessage(it) }
            )

            SettingsCard(title = "Build Caches") {
                Text(
                    text = "Total: ${uiState.totalSize}",
                    color = TextPrimary,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )

                Spacer(modifier = Modifier.height(8.dp))

                uiState.caches.forEach { cache ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = cache.name,
                                color = TextPrimary,
                                style = MaterialTheme.typography.bodyMedium
                            )

                            Text(
                                text = if (cache.exists) viewModel.formatSize(cache.sizeBytes) else "Not found",
                                color = TextSecondary,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }

                        TextButton(
                            onClick = { viewModel.clearCache(cache.name) },
                            enabled = cache.exists
                        ) {
                            Text("Clear", color = StatusFailed)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { viewModel.refresh() }) {
                        Text("Refresh")
                    }

                    Button(
                        onClick = { viewModel.clearAllCaches() },
                        colors = ButtonDefaults.buttonColors(containerColor = StatusFailed)
                    ) {
                        Text("Clear All")
                    }
                }
            }

            SettingsCard(title = "About") {
                Text(
                    text = "MobileCI 1.0.0",
                    color = TextPrimary,
                    style = MaterialTheme.typography.bodyMedium
                )

                Text(
                    text = "Retry count is configured per job with max-retries in the workflow YAML.",
                    color = TextSecondary,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = CardBackground),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, Border)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = Primary,
                fontWeight = FontWeight.SemiBold
            )

            Spacer(modifier = Modifier.height(8.dp))

            content()
        }
    }
}