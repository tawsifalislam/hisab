package com.hisab.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val HisabLightColors = lightColorScheme(
    primary = PrimaryGreen,
    onPrimary = Color.Black,
    primaryContainer = PrimaryLight,
    onPrimaryContainer = Color.Black,
    secondary = PrimaryGreen,
    onSecondary = Color.Black,
    secondaryContainer = PrimaryLight,
    onSecondaryContainer = TextPrimary,
    tertiary = PrimaryGreen,
    onTertiary = Color.Black,
    background = Color.White,
    onBackground = TextPrimary,
    surface = Color.White,
    onSurface = TextPrimary,
    surfaceVariant = PrimaryLight,
    onSurfaceVariant = TextSecondary,
    error = OverdueRed,
    onError = Color.White,
    outline = DividerColor
)

@Composable
fun HisabTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = HisabLightColors,
        content = content
    )
}
