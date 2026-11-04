package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val AuroraColorScheme = darkColorScheme(
    primary = AuroraCyan,
    onPrimary = AuroraBgDark,
    secondary = AuroraEmerald,
    onSecondary = AuroraBgDark,
    tertiary = AuroraPurple,
    background = AuroraBgDark,
    surface = AuroraSurfaceDark,
    surfaceVariant = AuroraSurfaceVariant,
    onBackground = TextPrimary,
    onSurface = TextPrimary,
    onSurfaceVariant = TextSecondary
)

@Composable
fun AuroraTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = AuroraColorScheme,
        typography = Typography,
        content = content
    )
}
