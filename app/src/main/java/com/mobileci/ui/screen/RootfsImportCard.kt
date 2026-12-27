package com.mobileci.ui.screen

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mobileci.ui.theme.CardBackground
import com.mobileci.ui.theme.Primary
import com.mobileci.ui.theme.TextSecondary
import com.mobileci.ui.viewmodel.RootfsImportViewModel

@Composable
fun RootfsImportCard(
    viewModel: RootfsImportViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    val rootfsPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importRootfs(uri)
    }

    val launcherPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importLauncher(uri)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = CardBackground)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Upload Runtime",
                style = MaterialTheme.typography.titleSmall,
                color = Primary
            )

            Button(
                onClick = { rootfsPicker.launch(arrayOf("*/*")) },
                enabled = !state.running
            ) {
                Text("Upload Rootfs (.tar.gz / .tar.xz)")
            }

            OutlinedButton(
                onClick = { launcherPicker.launch(arrayOf("*/*")) },
                enabled = !state.running
            ) {
                Text("Upload Launcher")
            }

            if (state.running) {
                LinearProgressIndicator(
                    progress = { state.progress },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (state.message.isNotEmpty()) {
                Text(
                    text = state.message,
                    color = TextSecondary,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}