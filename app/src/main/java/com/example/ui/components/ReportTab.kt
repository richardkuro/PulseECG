package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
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
import com.example.data.SessionEntity
import com.example.dsp.ECGDSP
import com.example.ui.theme.AlertYellow
import com.example.ui.theme.FusionBlue
import com.example.ui.theme.MedicalRed
import com.example.ui.theme.NormalGreen
import com.example.viewmodel.PulseEchoViewModel

@Composable
fun ReportTab(viewModel: PulseEchoViewModel) {
    val session by viewModel.selectedSession.collectAsState()
    val generatingReport by viewModel.generatingReport.collectAsState()
    var subTab by remember { mutableStateOf("metrics") } // "metrics", "report"

    val currentSession = session ?: return

    val peaks = remember(currentSession.rawSignal) {
        ECGDSP.detectRPeaks(currentSession.rawSignal)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Document Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Diagnostic Report",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Autonomic biomarkers & beat metrics",
                    color = Color(0xFFA1A1AA),
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }

            // Sub-nav switch
            Row(
                modifier = Modifier
                    .background(Color(0xFF18181B), shape = RoundedCornerShape(8.dp))
                    .border(1.dp, Color(0xFF27272A), shape = RoundedCornerShape(8.dp))
                    .padding(2.dp)
            ) {
                listOf("metrics" to "Data Metrics", "report" to "AI Clinical Report").forEach { (key, label) ->
                    val isSelected = subTab == key
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (isSelected) Color(0xFFEF4444) else Color.Transparent)
                            .clickable { subTab = key }
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                            .testTag("report_subtab_$key"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = if (isSelected) Color.White else Color(0xFFA1A1AA),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Sub tab contents
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (subTab == "metrics") {
                MetricsSubTab(currentSession = currentSession, peaks = peaks)
            } else {
                AIReportSubTab(
                    currentSession = currentSession,
                    generatingReport = generatingReport,
                    onRegenerate = { viewModel.refreshGemmaReportForSelected() }
                )
            }
        }
    }
}

@Composable
fun MetricsSubTab(currentSession: SessionEntity, peaks: List<Int>) {
    // 1. Grid of metrics
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        MetricCard(
            title = "MEAN HEART RATE",
            value = "${currentSession.avgBpm.toInt()}",
            unit = "BPM",
            color = MedicalRed,
            modifier = Modifier.weight(1f)
        )
        MetricCard(
            title = "AUTONOMIC HRV",
            value = String.format("%.1f", currentSession.hrvRmssd),
            unit = "ms",
            color = NormalGreen,
            modifier = Modifier.weight(1f)
        )
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        MetricCard(
            title = "EVALUATED BEATS",
            value = "${currentSession.normalCount + currentSession.svebCount + currentSession.vebCount + currentSession.fusionCount}",
            unit = "beats",
            color = FusionBlue,
            modifier = Modifier.weight(1f)
        )
        MetricCard(
            title = "RECORDED LENGTH",
            value = "${currentSession.duration}",
            unit = "sec",
            color = AlertYellow,
            modifier = Modifier.weight(1f)
        )
    }

    // 2. ECG line visualizer
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF18181B), shape = RoundedCornerShape(12.dp))
            .border(1.dp, Color(0xFF27272A), shape = RoundedCornerShape(12.dp))
            .padding(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = "Signal Preview (Filtered 2s segment)",
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )

            ECGWaveformVisualizer(
                signal = currentSession.rawSignal,
                peaks = peaks,
                modifier = Modifier.clip(RoundedCornerShape(8.dp))
            )
        }
    }

    // 3. Beat Class Distribution Graphs
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF18181B), shape = RoundedCornerShape(12.dp))
            .border(1.dp, Color(0xFF27272A), shape = RoundedCornerShape(12.dp))
            .padding(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(
                text = "Multi-class Morphology Classifier Distribution",
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )

            val totalBeats = (currentSession.normalCount + currentSession.svebCount + currentSession.vebCount + currentSession.fusionCount).coerceAtLeast(1)

            DistributionBar(label = "Normal Beats (N)", count = currentSession.normalCount, total = totalBeats, color = NormalGreen)
            DistributionBar(label = "Supraventricular Ectopic (S)", count = currentSession.svebCount, total = totalBeats, color = AlertYellow)
            DistributionBar(label = "Ventricular Ectopic (V)", count = currentSession.vebCount, total = totalBeats, color = MedicalRed)
            DistributionBar(label = "Fusion / Paced (F)", count = currentSession.fusionCount, total = totalBeats, color = FusionBlue)
        }
    }
}

@Composable
fun AIReportSubTab(
    currentSession: SessionEntity,
    generatingReport: Boolean,
    onRegenerate: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF18181B), shape = RoundedCornerShape(12.dp))
            .border(1.dp, Color(0xFF27272A), shape = RoundedCornerShape(12.dp))
            .padding(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Clinical AI Findings",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )

                if (!generatingReport) {
                    IconButton(
                        onClick = onRegenerate,
                        modifier = Modifier
                            .size(32.dp)
                            .testTag("regenerate_report_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Regenerate findings",
                            tint = Color(0xFFEF4444),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            if (generatingReport) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = Color(0xFFEF4444), modifier = Modifier.testTag("loading_spinner"))
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Assembling signal parameters & requesting AI response...",
                            color = Color(0xFFA1A1AA),
                            fontSize = 12.sp
                        )
                    }
                }
            } else {
                val report = currentSession.gemmaReport
                if (report.isNullOrEmpty()) {
                    Text(
                        text = "No clinical findings available. Use a valid API Key to compile report.",
                        color = Color(0xFF71717A),
                        fontSize = 12.sp
                    )
                } else {
                    MarkdownFormatter(text = report)
                }
            }
        }
    }
}

@Composable
fun MarkdownFormatter(text: String) {
    // Splitting lines and formatting headers, sub-headers, lists beautifully
    val lines = remember(text) { text.split("\n") }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        lines.forEach { line ->
            val trimmed = line.trim()
            when {
                trimmed.startsWith("###") -> {
                    val header = trimmed.removePrefix("###").trim()
                    Text(
                        text = header,
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
                trimmed.startsWith("##") -> {
                    val header = trimmed.removePrefix("##").trim()
                    Text(
                        text = header,
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(top = 10.dp)
                    )
                }
                trimmed.startsWith("#") -> {
                    val header = trimmed.removePrefix("#").trim()
                    Text(
                        text = header,
                        color = Color(0xFFEF4444),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.padding(top = 12.dp)
                    )
                }
                trimmed.startsWith("*") || trimmed.startsWith("-") -> {
                    val content = trimmed.substring(1).trim()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = "•",
                            color = Color(0xFFEF4444),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        Text(
                            text = content,
                            color = Color(0xFFE4E4E7),
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                trimmed.isNotEmpty() -> {
                    Text(
                        text = trimmed,
                        color = Color(0xFFE4E4E7),
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )
                }
                else -> {
                    // Empty space lines
                    Spacer(modifier = Modifier.height(2.dp))
                }
            }
        }
    }
}

@Composable
fun MetricCard(
    title: String,
    value: String,
    unit: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .background(Color(0xFF18181B), shape = RoundedCornerShape(10.dp))
            .border(1.dp, Color(0xFF27272A), shape = RoundedCornerShape(10.dp))
            .padding(14.dp)
    ) {
        Column {
            Text(
                text = title,
                color = Color(0xFFA1A1AA),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp
            )

            Spacer(modifier = Modifier.height(6.dp))

            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = value,
                    color = Color.White,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = unit,
                    color = color,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun DistributionBar(
    label: String,
    count: Int,
    total: Int,
    color: Color
) {
    val percentage = (count.toFloat() / total.toFloat()) * 100f
    
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                color = Color(0xFFE4E4E7),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = "$count (${String.format("%.1f", percentage)}%)",
                color = Color(0xFFA1A1AA),
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .background(Color(0xFF09090B), shape = RoundedCornerShape(4.dp))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(fraction = (count.toFloat() / total.toFloat()).coerceIn(0f, 1f))
                    .background(color, shape = RoundedCornerShape(4.dp))
            )
        }
    }
}

