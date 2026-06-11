package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val PulseEchoDarkColorScheme = darkColorScheme(
    primary = MedicalRed,
    onPrimary = Color.White,
    secondary = ZincBorder,
    onSecondary = TextPrimary,
    tertiary = NormalGreen,
    background = DeepObsidian,
    onBackground = TextPrimary,
    surface = ZincCard,
    onSurface = TextPrimary,
    surfaceVariant = ZincBorder,
    onSurfaceVariant = TextSecondary,
    outline = ZincBorder,
    error = MedicalRed,
    onError = Color.White
)

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = PulseEchoDarkColorScheme,
        typography = Typography,
        content = content
    )
}
