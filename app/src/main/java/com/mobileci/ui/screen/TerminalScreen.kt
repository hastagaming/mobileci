package com.mobileci.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.mobileci.ui.theme.Background
import com.mobileci.ui.theme.Border
import com.mobileci.ui.theme.Primary
import com.mobileci.ui.theme.Secondary
import com.mobileci.ui.theme.StatusFailed
import com.mobileci.ui.theme.StatusSuccess
import com.mobileci.ui.theme.TextDisabled
import com.mobileci.ui.theme.TextPrimary
import com.mobileci.ui.theme.TextSecondary
import com.mobileci.ui.viewmodel.TerminalViewModel

@Composable
fun TerminalScreen(
    navController: NavController,
    viewModel: TerminalViewModel = hiltViewModel()
) {
    val output by viewModel.output.collectAsStateWithLifecycle()
    val running by viewModel.running.collectAsStateWithLifecycle()
    val config by viewModel.config.collectAsStateWithLifecycle()

    val listState = rememberLazyListState()
    var input by remember { mutableStateOf("") }

    LaunchedEffect(output.size, output.lastOrNull()) {
        if (output.isNotEmpty()) {
            listState.scrollToItem(output.size - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .imePadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Terminal",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Primary,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = if (config.enabled) "Mode: rootfs" else "Mode: host shell",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (config.enabled) StatusSuccess else TextSecondary
                )
            }

            Row {
                IconButton(onClick = { viewModel.clear() }) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = "Clear",
                        tint = TextSecondary
                    )
                }

                if (running) {
                    IconButton(onClick = { viewModel.stop() }) {
                        Icon(
                            imageVector = Icons.Filled.Stop,
                            contentDescription = "Stop",
                            tint = StatusFailed
                        )
                    }
                } else {
                    IconButton(onClick = { viewModel.start() }) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = "Start",
                            tint = StatusSuccess
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF08081A))
        ) {
            if (output.isEmpty()) {
                Text(
                    text = "No output yet",
                    modifier = Modifier.align(Alignment.Center),
                    color = TextDisabled,
                    style = MaterialTheme.typography.bodySmall
                )
            } else {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(10.dp)
                ) {
                    items(output.size) { index ->
                        val line = output[index]

                        Text(
                            text = line,
                            color = terminalColor(line),
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            lineHeight = 15.sp
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier.weight(1f),
                enabled = running,
                singleLine = true,
                placeholder = { Text("command", color = TextDisabled) },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(
                    onSend = {
                        viewModel.send(input)
                        input = ""
                    }
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    focusedBorderColor = Primary,
                    unfocusedBorderColor = Border
                ),
                shape = RoundedCornerShape(10.dp)
            )

            IconButton(
                onClick = {
                    viewModel.send(input)
                    input = ""
                },
                enabled = running
            ) {
                Icon(
                    imageVector = Icons.Filled.Send,
                    contentDescription = "Send",
                    tint = Primary
                )
            }
        }
    }
}

private fun terminalColor(line: String): Color {
    return when {
        line.startsWith("ERROR") -> StatusFailed
        line.startsWith("[") -> Primary
        line.startsWith("$") -> Secondary
        else -> Color(0xFFB0B0C8)
    }
}