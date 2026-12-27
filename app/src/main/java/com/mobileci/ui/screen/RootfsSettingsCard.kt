package com.mobileci.ui.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mobileci.runtime.RuntimeConfig
import com.mobileci.ui.theme.Border
import com.mobileci.ui.theme.CardBackground
import com.mobileci.ui.theme.Primary
import com.mobileci.ui.theme.PrimaryVariant
import com.mobileci.ui.theme.TextDisabled
import com.mobileci.ui.theme.TextPrimary
import com.mobileci.ui.theme.TextSecondary
import com.mobileci.ui.viewmodel.RuntimeSettingsViewModel

@Composable
fun RootfsSettingsCard(
    onMessage: (String) -> Unit,
    viewModel: RuntimeSettingsViewModel = hiltViewModel()
) {
    val loaded by viewModel.config.collectAsStateWithLifecycle()

    loaded?.let { initial ->
        RootfsForm(
            initial = initial,
            onSave = { value -> viewModel.save(value, onMessage) }
        )
    }
}

@Composable
private fun RootfsForm(
    initial: RuntimeConfig,
    onSave: (RuntimeConfig) -> Unit
) {
    var enabled by remember { mutableStateOf(initial.enabled) }
    var launcher by remember(initial.launcherPath) {
        mutableStateOf(initial.launcherPath)
    }

    var rootfs by remember(initial.rootfsPath) {
        mutableStateOf(initial.rootfsPath)
    }
    var guestDir by remember { mutableStateOf(initial.guestWorkDir) }
    var template by remember { mutableStateOf(initial.template) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = CardBackground),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, Border)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Rootfs Runtime (fake-chroot-ng)",
                style = MaterialTheme.typography.titleSmall,
                color = Primary,
                fontWeight = FontWeight.SemiBold
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Run builds inside rootfs",
                        color = TextPrimary,
                        style = MaterialTheme.typography.bodyMedium
                    )

                    Text(
                        text = "Also used by the Terminal tab",
                        color = TextSecondary,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Switch(
                    checked = enabled,
                    onCheckedChange = { enabled = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Primary,
                        checkedTrackColor = PrimaryVariant
                    )
                )
            }

            RootfsField(
                value = launcher,
                onChange = { launcher = it },
                label = "Launcher path",
                hint = "/data/data/com.mobileci/files/runtime/debian"
            )

            RootfsField(
                value = rootfs,
                onChange = { rootfs = it },
                label = "Rootfs folder",
                hint = "/data/data/com.mobileci/files/rootfs/debian"
            )

            RootfsField(
                value = guestDir,
                onChange = { guestDir = it },
                label = "Guest work dir (optional)",
                hint = "Empty = same path as the project"
            )

            RootfsField(
                value = template,
                onChange = { template = it },
                label = "Command template",
                hint = RuntimeConfig.DEFAULT_TEMPLATE
            )

            Text(
                text = "Placeholders: {launcher} {rootfs} {cmd}. {cmd} is required.",
                color = TextSecondary,
                style = MaterialTheme.typography.bodySmall
            )

            Spacer(modifier = Modifier.height(2.dp))

            Button(
                onClick = {
                    onSave(
                        RuntimeConfig(
                            enabled = enabled,
                            launcherPath = launcher,
                            rootfsPath = rootfs,
                            guestWorkDir = guestDir,
                            template = template.ifBlank { RuntimeConfig.DEFAULT_TEMPLATE }
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = Primary)
            ) {
                Text("Save")
            }
        }
    }
}

@Composable
private fun RootfsField(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    hint: String
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(label, color = TextSecondary) },
        placeholder = { Text(hint, color = TextDisabled) },
        singleLine = true,
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = TextPrimary,
            unfocusedTextColor = TextPrimary,
            focusedBorderColor = Primary,
            unfocusedBorderColor = Border
        ),
        shape = RoundedCornerShape(8.dp)
    )
}