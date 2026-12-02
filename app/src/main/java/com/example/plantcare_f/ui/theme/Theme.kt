package com.example.plantcare_f.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

// У приложения одна светлая тема: дизайн со схемы построен на светлых тонах.
private val PlantCareColors = lightColorScheme(
    primary = LeafGreen,
    onPrimary = CreamBackground,
    secondary = Tan,
    onSecondary = TextBrown,
    background = CreamBackground,
    onBackground = TextBrown,
    surface = CardFillLight,
    onSurface = TextBrown,
    surfaceVariant = ButtonFill,
    onSurfaceVariant = TextBrownSoft,
    error = Danger,
)

@Composable
fun PlantCareTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = PlantCareColors,
        typography = Typography,
        content = content,
    )
}
