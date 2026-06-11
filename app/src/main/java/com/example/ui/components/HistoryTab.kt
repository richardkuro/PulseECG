package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.classifier.BeatClassifier
import com.example.data.SessionEntity
import com.example.viewmodel.PulseEchoViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryTab(viewModel: PulseEchoViewModel) {
    val history by viewModel.allSessions.collectAsState()
    var showDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Options panel (Total sessions count, clear option)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Database Archives",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Historical records of 1-lead signal collections",
                    color = Color(0xFFA1A1AA),
                    fontSize = 12.sp
                )
            }

            if (history.isNotEmpty()) {
                Button(
                    onClick = { showDialog = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.Transparent,
                        contentColor = Color(0xFFEF4444)
                    ),
                    shape = RoundedCornerShape(8.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.3f)),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier
                        .testTag("clear_database_button")
                        .height(36.dp)
                ) {
                    Text("Clear Database", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Empty State Handler
        if (history.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(Color(0xFF18181B), shape = RoundedCornerShape(12.dp))
                    .border(1.dp, Color(0xFF27272A), shape = RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = "Empty archives icon",
                        tint = Color(0xFF71717A),
                        modifier = Modifier.size(44.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "No telemetry entries logged in local SQLite databases.",
                        color = Color(0xFFA1A1AA),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Start capturing from the Dashboard to record data.",
                        color = Color(0xFF71717A),
                        fontSize = 11.sp
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .testTag("history_list"),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(history, key = { it.id }) { item ->
                    HistoryCard(
                        session = item,
                        onClick = {
                            viewModel.setSelectedSession(item)
                            viewModel.setActiveTab("report")
                        },
                        onDelete = {
                            viewModel.deleteSession(item)
                        }
                    )
                }
            }
        }

        // Custom alert confirmation
        if (showDialog) {
            androidx.compose.material3.AlertDialog(
                onDismissRequest = { showDialog = false },
                title = { Text("Purge Database Archives?", color = Color.White) },
                text = { Text("This will permanently delete all recorded cardiac sessions. This action is irreversible.", color = Color(0xFFA1A1AA)) },
                confirmButton = {
                    androidx.compose.material3.TextButton(
                        onClick = {
                            viewModel.clearDatabase()
                            showDialog = false
                        }
                    ) {
                        Text("Confirm clear", color = Color(0xFFEF4444), fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    androidx.compose.material3.TextButton(onClick = { showDialog = false }) {
                        Text("Dismiss", color = Color(0xFFA1A1AA))
                    }
                },
                containerColor = Color(0xFF18181B),
                textContentColor = Color.White
            )
        }
    }
}

@Composable
fun HistoryCard(
    session: SessionEntity,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val dateFormatter = remember { SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()) }
    val formattedDate = remember(session.timestamp) { dateFormatter.format(Date(session.timestamp)) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF18181B), shape = RoundedCornerShape(10.dp))
            .border(1.dp, Color(0xFF27272A), shape = RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(14.dp)
            .testTag("history_card_${session.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = formattedDate,
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Length: ${session.duration}s",
                        color = Color(0xFFA1A1AA),
                        fontSize = 11.sp
                    )
                    Text(
                        text = "Avg HR: ${session.avgBpm.toInt()} BPM",
                        color = Color(0xFFA1A1AA),
                        fontSize = 11.sp
                    )
                    Text(
                        text = "HRV: ${String.format("%.1f", session.hrvRmssd)} ms",
                        color = Color(0xFFA1A1AA),
                        fontSize = 11.sp
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Block capsule arrays
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ClassificationCapsule("N: ${session.normalCount}", Color(0xFF10B981))
                    ClassificationCapsule("S: ${session.svebCount}", Color(0xFFF59E0B))
                    ClassificationCapsule("V: ${session.vebCount}", Color(0xFFEF4444))
                    ClassificationCapsule("F: ${session.fusionCount}", Color(0xFF3B82F6))
                }
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier
                    .size(36.dp)
                    .testTag("delete_session_button_${session.id}")
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete item",
                    tint = Color(0xFF71717A),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun ClassificationCapsule(text: String, labelColor: Color) {
    Box(
        modifier = Modifier
            .background(labelColor.copy(alpha = 0.12f), shape = RoundedCornerShape(4.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = text,
            color = labelColor,
            fontSize = 9.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold
        )
    }
}
