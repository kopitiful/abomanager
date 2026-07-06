package com.kopitiful.abomanager.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val AboWaechterColors = lightColorScheme(
    primary          = Color(0xFFE84444),
    onPrimary        = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFDADA),
    onPrimaryContainer = Color(0xFF3B0000),
    secondary        = Color(0xFF2A3078),
    onSecondary      = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDDE1FF),
    onSecondaryContainer = Color(0xFF000C62),
    tertiary         = Color(0xFF94A3B8),
    background       = Color(0xFFF8F9FE),
    surface          = Color(0xFFFFFFFF),
    surfaceVariant   = Color(0xFFEEF0F8),
    onSurface        = Color(0xFF1A1C2E),
    onSurfaceVariant = Color(0xFF44475A),
    outline          = Color(0xFFBCC0D4),
    error            = Color(0xFFBA1A1A),
)

@Composable
fun AboManagerTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = AboWaechterColors, content = content)
}
