package com.hisab.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val HisabLightColors = lightColorScheme(
    primary = DarkTeal,
    onPrimary = Color.White,
    primaryContainer = BrightTeal.copy(alpha = 0.22f),
    onPrimaryContainer = DarkTeal,
    secondary = BrightTeal,
    onSecondary = DarkTeal,
    secondaryContainer = SoftCream,
    onSecondaryContainer = TextPrimary,
    tertiary = Gold,
    onTertiary = Color.White,
    background = Cream,
    onBackground = TextPrimary,
    surface = SurfaceCard,
    onSurface = TextPrimary,
    surfaceVariant = SoftCream,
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
