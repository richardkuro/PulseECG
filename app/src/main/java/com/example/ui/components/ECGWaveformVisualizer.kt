package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.DeepObsidian
import com.example.ui.theme.MedicalRed
import com.example.ui.theme.ZincBorder

@Composable
fun ECGWaveformVisualizer(
    signal: List<Float>,
    modifier: Modifier = Modifier,
    peaks: List<Int> = emptyList(),
    isRecording: Boolean = false
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(160.dp)
            .background(DeepObsidian, shape = RoundedCornerShape(8.dp))
            .border(1.dp, ZincBorder, shape = RoundedCornerShape(8.dp))
            .testTag("ecg_waveform_container"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height

            // 1. Draw ECG Millimeter Grid (background)
            val gridColor = Color(0xFFEF4444).copy(alpha = 0.08f)
            val majorGridColor = Color(0xFFEF4444).copy(alpha = 0.18f)

            val minorSpacing = 10f  // minor division (1mm equivalent)
            val majorInterval = 5    // major lines every 5 minor divisions (5mm / 0.2s equivalent)

            // Draw vertical gridlines
            var colIndex = 0
            var x = 0f
            while (x < width) {
                val strokeWidth = if (colIndex % majorInterval == 0) 1.5f else 0.5f
                val color = if (colIndex % majorInterval == 0) majorGridColor else gridColor
                drawLine(
                    color = color,
                    start = Offset(x, 0f),
                    end = Offset(x, height),
                    strokeWidth = strokeWidth
                )
                x += minorSpacing
                colIndex++
            }

            // Draw horizontal gridlines
            var rowIndex = 0
            var y = 0f
            while (y < height) {
                val strokeWidth = if (rowIndex % majorInterval == 0) 1.5f else 0.5f
                val color = if (rowIndex % majorInterval == 0) majorGridColor else gridColor
                drawLine(
                    color = color,
                    start = Offset(0f, y),
                    end = Offset(width, y),
                    strokeWidth = strokeWidth
                )
                y += minorSpacing
                rowIndex++
            }

            // 2. Draw ECG Signal Waveform
            if (signal.isNotEmpty()) {
                // Focus on showing up to 500 samples (approx 2s at 250Hz sample rate)
                val displayChunk = if (signal.size > 500) signal.take(500) else signal
                val maxVal = displayChunk.maxOrNull() ?: 4096f
                val minVal = displayChunk.minOrNull() ?: 0f
                val range = if (maxVal - minVal == 0f) 1f else maxVal - minVal

                val path = Path()
                val stepX = width / (displayChunk.size - 1).coerceAtLeast(1)

                displayChunk.forEachIndexed { index, sample ->
                    // Normalize and invert for standard Y-axis coordination (0 is top)
                    val normY = (sample - minVal) / range
                    val posX = index * stepX
                    val posY = height - (normY * (height - 30f) + 15f) // padding of 15px

                    if (index == 0) {
                        path.moveTo(posX, posY)
                    } else {
                        path.lineTo(posX, posY)
                    }

                    // Draw a indicator dot if this index matches an R-peak!
                    if (peaks.contains(index)) {
                        drawCircle(
                            color = Color.White,
                            radius = 4f,
                            center = Offset(posX, posY)
                        )
                        drawCircle(
                            color = MedicalRed,
                            radius = 7f,
                            center = Offset(posX, posY),
                            style = Stroke(width = 1.5f)
                        )
                    }
                }

                drawPath(
                    path = path,
                    color = MedicalRed,
                    style = Stroke(width = 2.dp.toPx())
                )
            }
        }

        // Overlay status indicators
        if (signal.isEmpty()) {
            if (isRecording) {
                Text(
                    text = "Streaming live 250Hz payload...",
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 12.sp
                )
            } else {
                Text(
                    text = "Ready. Start capturing to plot wave",
                    color = Color.White.copy(alpha = 0.4f),
                    fontSize = 12.sp
                )
            }
        }
    }
}
