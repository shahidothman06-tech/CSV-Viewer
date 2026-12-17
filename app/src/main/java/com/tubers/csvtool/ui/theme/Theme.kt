package com.tubers.csvtool.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.tubers.csvtool.data.ThemeMode

// Orange-700 on white and white on orange-700 both pass WCAG AA (4.5:1).
private val Light = lightColorScheme(
    primary = Color(0xFFC2410C),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFEDD5),
    onPrimaryContainer = Color(0xFF431407),
    secondary = Color(0xFF1F2A30),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE9EEF0),
    onSecondaryContainer = Color(0xFF1F2A30),
    background = Color(0xFFF6F7F8),
    onBackground = Color(0xFF1F2A30),
    surface = Color(0xFFF6F7F8),
    onSurface = Color(0xFF1F2A30),
    surfaceVariant = Color(0xFFE9EEF0),
    onSurfaceVariant = Color(0xFF4A565E),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color(0xFFF0F3F4),
    outline = Color(0xFF8A969D),
    outlineVariant = Color(0xFFD7DFE3),
    error = Color(0xFFB3261E),
)

private val Dark = darkColorScheme(
    primary = Color(0xFFFDBA74),
    onPrimary = Color(0xFF431407),
    primaryContainer = Color(0xFF7C2D12),
    onPrimaryContainer = Color(0xFFFFEDD5),
    secondary = Color(0xFFCBD5DA),
    onSecondary = Color(0xFF1F2A30),
    secondaryContainer = Color(0xFF2B3A42),
    onSecondaryContainer = Color(0xFFE9EEF0),
    background = Color(0xFF0E1416),
    onBackground = Color(0xFFE6EBED),
    surface = Color(0xFF0E1416),
    onSurface = Color(0xFFE6EBED),
    surfaceVariant = Color(0xFF253036),
    onSurfaceVariant = Color(0xFFB4C0C6),
    surfaceContainerLowest = Color(0xFF151D20),
    surfaceContainerLow = Color(0xFF172024),
    surfaceContainer = Color(0xFF1C262A),
    outline = Color(0xFF7D8A91),
    outlineVariant = Color(0xFF33424B),
    error = Color(0xFFF2B8B5),
)

@Composable
fun CsvToolTheme(mode: ThemeMode, content: @Composable () -> Unit) {
    val dark = when (mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    MaterialTheme(colorScheme = if (dark) Dark else Light, content = content)
}
