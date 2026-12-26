package com.mobileci.ui.screen

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.mobileci.data.entity.ArtifactEntity
import com.mobileci.ui.theme.Background
import com.mobileci.ui.theme.Border
import com.mobileci.ui.theme.CardBackground
import com.mobileci.ui.theme.Primary
import com.mobileci.ui.theme.StatusFailed
import com.mobileci.ui.theme.StatusSuccess
import com.mobileci.ui.theme.Surface
import com.mobileci.ui.theme.TextDisabled
import com.mobileci.ui.theme.TextPrimary
import com.mobileci.ui.theme.TextSecondary
import com.mobileci.ui.viewmodel.ArtifactsViewModel
import java.io.File

@Composable
fun ArtifactsScreen(
    navController: NavController,
    viewModel: ArtifactsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val artifacts = viewModel.getFilteredArtifacts()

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
        Column(modifier = Modifier.fillMaxSize()) {
            Text(
                text = "Artifacts",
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
                items(listOf("ALL", "APK", "AAB", "ZIP", "JAR", "AAR")) { type ->
                    FilterChip(
                        selected = uiState.filterType == type,
                        onClick = { viewModel.setFilter(type) },
                        label = {
                            Text(
                                text = type,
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

            if (artifacts.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Filled.Archive,
                            contentDescription = null,
                            tint = TextDisabled,
                            modifier = Modifier.size(64.dp)
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = "No artifacts yet",
                            color = TextDisabled,
                            style = MaterialTheme.typography.bodyMedium
                        )

                        Text(
                            text = "Successful builds will list APK, AAB and ZIP here",
                            color = TextDisabled,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(artifacts, key = { it.id }) { artifact ->
                        ArtifactCard(
                            artifact = artifact,
                            sizeText = viewModel.formatSize(artifact.sizeBytes),
                            onInstall = { viewModel.installArtifact(artifact) },
                            onShare = { shareArtifact(context, artifact) },
                            onDelete = { viewModel.deleteArtifact(artifact) }
                        )
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@Composable
private fun ArtifactCard(
    artifact: ArtifactEntity,
    sizeText: String,
    onInstall: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = CardBackground),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, Border)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = artifact.name,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )

                Text(
                    text = artifact.type,
                    style = MaterialTheme.typography.labelMedium,
                    color = StatusSuccess,
                    fontWeight = FontWeight.Bold
                )
            }

            Text(
                text = sizeText,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )

            if (artifact.checksum.isNotBlank()) {
                Text(
                    text = "MD5 ${artifact.checksum}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextDisabled,
                    maxLines = 1
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                if (artifact.isInstallable) {
                    IconButton(onClick = onInstall) {
                        Icon(
                            imageVector = Icons.Filled.Download,
                            contentDescription = "Install",
                            tint = Primary
                        )
                    }
                }

                IconButton(onClick = onShare) {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = "Share",
                        tint = TextSecondary
                    )
                }

                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = "Delete",
                        tint = StatusFailed
                    )
                }
            }
        }
    }
}

private fun shareArtifact(context: Context, artifact: ArtifactEntity) {
    val file = File(artifact.path)

    if (!file.exists()) return

    val uri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        file
    )

    val mime = if (artifact.type == "APK") {
        "application/vnd.android.package-archive"
    } else {
        "application/octet-stream"
    }

    val intent = Intent(Intent.ACTION_SEND).apply {
        type = mime
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }

    val chooser = Intent.createChooser(intent, "Share ${artifact.name}")

    context.startActivity(chooser)
}