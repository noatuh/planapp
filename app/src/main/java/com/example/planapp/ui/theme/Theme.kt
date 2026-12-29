package com.example.planapp.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val light = lightColorScheme(
    primary = Color(0xFF4741D6),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEEEDFF),
    onPrimaryContainer = Color(0xFF3530AE),
    background = Color(0xFFF5F6FA),
    onBackground = Color(0xFF17192D),
    surface = Color.White,
    onSurface = Color(0xFF17192D),
    onSurfaceVariant = Color(0xFF62667B),
    surfaceVariant = Color(0xFFEDEEF4),
    outline = Color(0xFF797D92),
    outlineVariant = Color(0xFFE8E9F1),
    surfaceTint = Color.Transparent
)

private val dark = darkColorScheme(
    primary = Color(0xFFBBB7FF),
    onPrimary = Color(0xFF231E79),
    primaryContainer = Color(0xFF302E59),
    onPrimaryContainer = Color(0xFFE3E1FF),
    background = Color(0xFF10111C),
    onBackground = Color(0xFFF2F3FF),
    surface = Color(0xFF1C1E2C),
    onSurface = Color(0xFFF2F3FF),
    onSurfaceVariant = Color(0xFFB9BDD3),
    surfaceVariant = Color(0xFF303244),
    outline = Color(0xFF9599B2),
    outlineVariant = Color(0xFF323549),
    surfaceTint = Color.Transparent
)

@Composable
fun PlanappTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (darkTheme) dark else light, content = content)
}
