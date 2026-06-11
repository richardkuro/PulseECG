package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

@Composable
fun CardiacHeartLogo(
    modifier: Modifier = Modifier,
    heartColor: Color = Color(0xFFEF4444),
    signalColor: Color = Color.White
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Default.Favorite,
            contentDescription = "Cardiac heart logo with embedded ECG line",
            tint = heartColor,
            modifier = Modifier.fillMaxSize()
        )
        Canvas(
            modifier = Modifier.fillMaxSize(0.65f)
        ) {
            val w = size.width
            val h = size.height
            val cy = h * 0.45f
            
            val path = Path().apply {
                moveTo(0f, cy)
                lineTo(w * 0.25f, cy)
                lineTo(w * 0.35f, cy + h * 0.08f)
                lineTo(w * 0.45f, cy - h * 0.35f)
                lineTo(w * 0.55f, cy + h * 0.4f)
                lineTo(w * 0.65f, cy - h * 0.05f)
                lineTo(w * 0.72f, cy - h * 0.12f)
                quadraticTo(w * 0.78f, cy - h * 0.15f, w * 0.85f, cy)
                lineTo(w, cy)
            }
            
            drawPath(
                path = path,
                color = signalColor,
                style = Stroke(
                    width = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }
    }
}
