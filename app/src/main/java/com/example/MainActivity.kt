package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModelProvider
import com.example.ui.components.DashboardTab
import com.example.ui.components.HistoryTab
import com.example.ui.components.ReportTab
import com.example.ui.components.CardiacHeartLogo
import com.example.ui.theme.DeepObsidian
import com.example.ui.theme.MedicalRed
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.ConnectionStatus
import com.example.viewmodel.PulseEchoViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: PulseEchoViewModel by lazy {
        ViewModelProvider(
            this,
            PulseEchoViewModel.Factory(application)
        )[PulseEchoViewModel::class.java]
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                Scaffold(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(DeepObsidian),
                    bottomBar = {
                        PulseEchoFooter()
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(DeepObsidian)
                            .padding(innerPadding)
                            .statusBarsPadding()
                    ) {
                        PulseEchoLayout(viewModel = viewModel)
                    }
                }
            }
        }
    }
}

@Composable
fun PulseEchoLayout(viewModel: PulseEchoViewModel) {
    val activeTab by viewModel.activeTab.collectAsState()
    val status by viewModel.status.collectAsState()
    val selectedSession by viewModel.selectedSession.collectAsState()
    val history by viewModel.allSessions.collectAsState()
    val isRunning by viewModel.isRunning.collectAsState()

    // Smooth pulsing status dot when recording
    val pulseTransition = rememberInfiniteTransition(label = "StatusPulse")
    val dotAlpha by if (status != ConnectionStatus.Disconnected) {
        pulseTransition.animateFloat(
            initialValue = 0.4f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable<Float>(
                animation = tween(600),
                repeatMode = RepeatMode.Reverse
            ),
            label = "alpha"
        )
    } else {
        remember { androidx.compose.runtime.mutableStateOf(1f) }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        
        // 1. TOP HEADER APP ACTION BAR
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF18181B).copy(alpha = 0.6f))
                .drawBehind {
                    val strokeWidth = 1.dp.toPx()
                    val y = size.height - strokeWidth / 2
                    drawLine(
                        color = Color(0xFF27272A),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = strokeWidth
                    )
                }
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Title + Pulse Anim
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CardiacHeartLogo(
                    heartColor = MedicalRed,
                    modifier = Modifier
                        .size(24.dp)
                        .scale(if (isRunning) 1.2f else 1f)
                )
                Text(
                    text = "PulseECG",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = "BETA",
                    color = MedicalRed,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .background(MedicalRed.copy(alpha = 0.12f), shape = RoundedCornerShape(4.dp))
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                )
            }

            // Status Badge
            val (badgeBg, badgeText, statusLabel, dotColor) = when (status) {
                is ConnectionStatus.Connected -> Quadruple(Color(0xFF10B981).copy(alpha = 0.15f), Color(0xFF10B981), "Connected", Color(0xFF10B981))
                is ConnectionStatus.Scanning -> Quadruple(Color(0xFF3B82F6).copy(alpha = 0.15f), Color(0xFF3B82F6), "Scanning", Color(0xFF3B82F6))
                is ConnectionStatus.Syncing -> Quadruple(Color(0xFFF59E0B).copy(alpha = 0.15f), Color(0xFFF59E0B), "Syncing", Color(0xFFF59E0B))
                else -> Quadruple(Color(0xFF27272A), Color(0xFFA1A1AA), "Disconnected", Color(0xFF71717A))
            }

            Row(
                modifier = Modifier
                    .background(badgeBg, shape = RoundedCornerShape(50.dp))
                    .border(1.dp, badgeText.copy(alpha = 0.25f), shape = RoundedCornerShape(50.dp))
                    .padding(horizontal = 12.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .scale(dotAlpha)
                        .background(dotColor, shape = CircleShape)
                )
                Text(
                    text = statusLabel,
                    color = badgeText,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // 2. MAIN APP NAVIGATION MENU TABS
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF18181B).copy(alpha = 0.3f))
                .drawBehind {
                    val strokeWidth = 1.dp.toPx()
                    val y = size.height - strokeWidth / 2
                    drawLine(
                        color = Color(0xFF27272A),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = strokeWidth
                    )
                }
        ) {
            listOf(
                Triple("dashboard", "Telemetry Dashboard", null),
                Triple("history", "History", "(${history.size})"),
                Triple("report", "Report", if (selectedSession != null) "*" else null)
            ).forEach { (tabId, label, flag) ->
                if (tabId != "report" || selectedSession != null) {
                    val isActive = activeTab == tabId
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { viewModel.setActiveTab(tabId) }
                            .padding(vertical = 12.dp)
                            .testTag("nav_tab_$tabId"),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = label,
                                    color = if (isActive) MedicalRed else TextSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold
                                )
                                if (flag != null) {
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = flag,
                                        color = if (isActive) MedicalRed else Color(0xFF71717A),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .width(44.dp)
                                    .height(2.dp)
                                    .background(if (isActive) MedicalRed else Color.Transparent)
                            )
                        }
                    }
                }
            }
        }

        // 3. TAB SCENE PAGES
        Box(modifier = Modifier.weight(1f)) {
            when (activeTab) {
                "dashboard" -> DashboardTab(viewModel = viewModel)
                "history" -> HistoryTab(viewModel = viewModel)
                "report" -> ReportTab(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun PulseEchoFooter() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(DeepObsidian)
            .drawBehind {
                val strokeWidth = 1.dp.toPx()
                drawLine(
                    color = Color(0xFF18181B),
                    start = Offset(0f, 0f),
                    end = Offset(size.width, 0f),
                    strokeWidth = strokeWidth
                )
            }
            .padding(vertical = 10.dp)
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "PulseECG Platform • Raw telemetry sampled at 250Hz",
            color = Color(0xFF71717A),
            fontSize = 10.sp,
            textAlign = TextAlign.Center,
            fontWeight = FontWeight.Medium
        )
    }
}

// Simple quadruple container helper for layout configs
data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
