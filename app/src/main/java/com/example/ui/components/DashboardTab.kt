package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.viewmodel.ConnectionStatus
import com.example.viewmodel.PulseEchoViewModel

@Composable
fun DashboardTab(viewModel: PulseEchoViewModel) {
    val isRunning by viewModel.isRunning.collectAsState()
    val timeLeft by viewModel.timeLeft.collectAsState()
    val activeSamples by viewModel.activeSessionSamples.collectAsState()
    val apiKey by viewModel.apiKey.collectAsState()
    val status by viewModel.status.collectAsState()
    val currentLength by viewModel.selectedSessionLength.collectAsState()

    var editingKey by remember { mutableStateOf(apiKey) }
    var durationText by remember { mutableStateOf(currentLength.toString()) }

    // Sync state text when preset values are changed via dropdown selections
    androidx.compose.runtime.LaunchedEffect(currentLength) {
        if (durationText != currentLength.toString()) {
            durationText = currentLength.toString()
        }
    }

    // Synchronize editing state if loaded in background
    remember(apiKey) {
        editingKey = apiKey
        apiKey
    }

    // Infinite breathing heart pulse when running
    val heartTransition = rememberInfiniteTransition(label = "HeartBeat")
    val heartScale by if (isRunning) {
        heartTransition.animateFloat(
            initialValue = 0.9f,
            targetValue = 1.25f,
            animationSpec = infiniteRepeatable(
                animation = tween(400),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulse"
        )
    } else {
        remember { mutableStateOf(1f) }
    }

    var dropdownExpanded by remember { mutableStateOf(false) }
    val presetDurations = listOf(10, 30, 60, 120, 300, 900)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Telemetry Live Card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF18181B), shape = RoundedCornerShape(12.dp))
                .border(1.dp, Color(0xFF27272A), shape = RoundedCornerShape(12.dp))
                .padding(20.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header details
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Capture Telemetry Session",
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Acquire 1-lead virtual simulated hardware readings at 250Hz",
                            color = Color(0xFFA1A1AA),
                            fontSize = 12.sp,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Column(
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            text = String.format("%02d:%02d", if (isRunning) timeLeft / 60 else currentLength / 60, if (isRunning) timeLeft % 60 else currentLength % 60),
                            color = if (isRunning) Color(0xFFEF4444) else Color(0xFFA1A1AA),
                            fontSize = 24.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.testTag("timer_countdown")
                        )
                        Text(
                            text = if (isRunning) "REMAINING" else "DURATION",
                            color = if (isRunning) Color(0xFFEF4444).copy(alpha = 0.8f) else Color(0xFF71717A),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                // Waveform drawing placeholder & animated medical heartbeat logo
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .background(Color(0xFF09090B), shape = RoundedCornerShape(8.dp))
                        .border(1.dp, Color(0xFF27272A).copy(alpha = 0.6f), shape = RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    ECGWaveformVisualizer(
                        signal = if (isRunning) activeSamples.takeLast(400) else emptyList(),
                        modifier = Modifier.clip(RoundedCornerShape(8.dp)),
                        isRecording = isRunning
                    )

                    if (isRunning) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .background(Color(0xFF09090B).copy(alpha = 0.75f), shape = RoundedCornerShape(8.dp))
                                .padding(12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CardiacHeartLogo(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .scale(heartScale)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Simulating Real-Time Stream: ${activeSamples.size} samples",
                                    color = Color(0xFFEF4444),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }
                }

                // Lower control actions with Dropdown Preset Select and custom digits Text Box
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Limits configurations
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "LIMITS:",
                            color = Color(0xFFA1A1AA),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )

                        // Preset Dropdown Box
                        Box(modifier = Modifier.wrapContentSize()) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFF09090B))
                                    .border(1.dp, Color(0xFF27272A), RoundedCornerShape(8.dp))
                                    .clickable(enabled = !isRunning) { dropdownExpanded = true }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                val currentPresetLabel = when (currentLength) {
                                    10 -> "10s"
                                    30 -> "30s"
                                    60 -> "60s"
                                    120 -> "2m"
                                    300 -> "5m"
                                    900 -> "15m"
                                    else -> "${currentLength}s"
                                }
                                Text(
                                    text = currentPresetLabel,
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Icon(
                                    imageVector = Icons.Default.ArrowDropDown,
                                    contentDescription = "Select preset",
                                    tint = Color(0xFFA1A1AA),
                                    modifier = Modifier.size(16.dp)
                                )
                            }

                            androidx.compose.material3.DropdownMenu(
                                expanded = dropdownExpanded,
                                onDismissRequest = { dropdownExpanded = false },
                                modifier = Modifier
                                    .background(Color(0xFF18181B))
                                    .border(1.dp, Color(0xFF27272A), RoundedCornerShape(8.dp))
                            ) {
                                presetDurations.forEach { seconds ->
                                    val label = when (seconds) {
                                        10 -> "10 seconds (10s)"
                                        30 -> "30 seconds (30s)"
                                        60 -> "1 minute (60s)"
                                        120 -> "2 minutes (2m)"
                                        300 -> "5 minutes (5m)"
                                        900 -> "15 minutes (15m)"
                                        else -> "$seconds seconds"
                                    }
                                    androidx.compose.material3.DropdownMenuItem(
                                        text = { Text(label, color = Color.White, fontSize = 12.sp) },
                                        onClick = {
                                            if (!isRunning) {
                                                viewModel.setSessionLength(seconds)
                                                durationText = seconds.toString()
                                            }
                                            dropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        // Editable custom duration input box
                        OutlinedTextField(
                            value = durationText,
                            onValueChange = { newValue ->
                                if (!isRunning) {
                                    val filtered = newValue.filter { it.isDigit() }
                                    durationText = filtered
                                    val parsed = filtered.toIntOrNull()
                                    if (parsed != null && parsed in 5..3600) {
                                        viewModel.setSessionLength(parsed)
                                    }
                                }
                            },
                            enabled = !isRunning,
                            placeholder = { Text("Secs", fontSize = 11.sp, color = Color(0xFF71717A)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedContainerColor = Color(0xFF09090B),
                                unfocusedContainerColor = Color(0xFF09090B),
                                focusedBorderColor = Color(0xFFEF4444),
                                unfocusedBorderColor = Color(0xFF27272A)
                            ),
                            shape = RoundedCornerShape(8.dp),
                            singleLine = true,
                            modifier = Modifier
                                .width(72.dp)
                                .testTag("custom_duration_input")
                        )

                        Text(
                            text = "s",
                            color = Color(0xFF71717A),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    // Run Trigger Button
                    if (!isRunning) {
                        Button(
                            onClick = { viewModel.startSession() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFEF4444),
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .testTag("start_session_button")
                                .height(40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = "Play icon"
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = "Start", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Button(
                            onClick = { viewModel.stopSession(aborted = false) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF27272A),
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .testTag("stop_session_button")
                                .height(40.dp)
                        ) {
                            Text(text = "Process early", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Stacking these panels vertically so they fit perfectly and look clean on any device width/density
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Setup Google AI Studio Secrets Panel
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF18181B), shape = RoundedCornerShape(12.dp))
                    .border(1.dp, Color(0xFF27272A), shape = RoundedCornerShape(12.dp))
                    .padding(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Key configuration",
                            tint = Color(0xFFEF4444),
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Google AI Studio Setup",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Text(
                        text = "Input an API key to compile local clinical analytics via Gemini models securely.",
                        color = Color(0xFFA1A1AA),
                        fontSize = 11.sp,
                        lineHeight = 15.sp
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = editingKey,
                            onValueChange = { editingKey = it },
                            placeholder = { Text("Enter API Key Override", fontSize = 11.sp, color = Color(0xFF71717A)) },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedContainerColor = Color(0xFF09090B),
                                unfocusedContainerColor = Color(0xFF09090B),
                                focusedBorderColor = Color(0xFFEF4444),
                                unfocusedBorderColor = Color(0xFF27272A)
                            ),
                            shape = RoundedCornerShape(8.dp),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("api_key_input")
                        )

                        Button(
                            onClick = { viewModel.saveApiKey(editingKey) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF27272A),
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .height(56.dp) // Perfect alignment with the height of OutlinedTextField
                                .testTag("save_api_key_button")
                        ) {
                            Text("Save", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Text(
                        text = "Saved client-side in secure app configuration.",
                        color = Color(0xFF71717A),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            // Connection guides panel
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF18181B), shape = RoundedCornerShape(12.dp))
                    .border(1.dp, Color(0xFF27272A), shape = RoundedCornerShape(12.dp))
                    .padding(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = "Placement warning",
                            tint = Color(0xFFF59E0B),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Electrode Guidelines",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Text(
                        text = "• Place LA (Black) and RA (White) on left/right wrists or upper chest.\n• Place RL (Green) on the lower right flank as a ground reference.\n• Stay completely stationary to prevent skeletal muscle noise artifacts.",
                        color = Color(0xFFA1A1AA),
                        fontSize = 11.sp,
                        lineHeight = 16.sp
                    )
                }
            }
        }
    }
}
