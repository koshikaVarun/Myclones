package com.wakelock.alarm.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Obsidian = Color(0xFF0A0C10)
val Charcoal = Color(0xFF12161C)
val Graphite = Color(0xFF1A2029)
val Hairline = Color(0xFF262D38)
val Bone = Color(0xFFF4F6F9)
val MutedSlate = Color(0xFF8C96A6)
val SignalAmber = Color(0xFFF59E0B)
val SignalAmberDark = Color(0xFF452A00)
val Emerald = Color(0xFF10B981)
val Crimson = Color(0xFFEF4444)

private val WakeLockColorScheme = darkColorScheme(
    primary = SignalAmber,
    onPrimary = Color(0xFF140D00),
    primaryContainer = SignalAmberDark,
    onPrimaryContainer = Color(0xFFFDE68A),
    secondary = Color(0xFF94A3B8),
    onSecondary = Obsidian,
    background = Obsidian,
    onBackground = Bone,
    surface = Charcoal,
    onSurface = Bone,
    surfaceVariant = Graphite,
    onSurfaceVariant = MutedSlate,
    outline = Hairline,
    error = Crimson,
    onError = Color.White
)

@Composable
fun WakeLockAlarmTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = WakeLockColorScheme,
        content = content
    )
}
