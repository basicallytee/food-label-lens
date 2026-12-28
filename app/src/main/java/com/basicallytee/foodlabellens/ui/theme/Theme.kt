package com.basicallytee.foodlabellens.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val ForestGreen = Color(0xFF1B6B46)
val SoftMint = Color(0xFFD8F3E5)
val DeepSlate = Color(0xFF1A2220)
val WarmSurface = Color(0xFFF7F9F7)
val CardWhite = Color(0xFFFFFFFF)
val AmberWarn = Color(0xFFD97706)
val SoftAmber = Color(0xFFFEF3C7)
val CrimsonBad = Color(0xFFC62828)
val SoftRed = Color(0xFFFEE2E2)
val InfoBlue = Color(0xFF1D4ED8)
val SoftBlue = Color(0xFFDBEAFE)

private val LightColors = lightColorScheme(
    primary = ForestGreen,
    onPrimary = Color.White,
    primaryContainer = SoftMint,
    onPrimaryContainer = DeepSlate,
    secondary = Color(0xFF3E6352),
    onSecondary = Color.White,
    background = WarmSurface,
    onBackground = DeepSlate,
    surface = CardWhite,
    onSurface = DeepSlate,
    surfaceVariant = Color(0xFFEAF0EC),
    onSurfaceVariant = Color(0xFF42524B),
    error = CrimsonBad,
    errorContainer = SoftRed
)

@Composable
fun FoodLabelLensTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColors,
        content = content
    )
}
