package com.electrofurniture.mobile.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val DarkSlate900 = Color(0xFF0F172A)
val DarkSlate800 = Color(0xFF1E293B)
val DarkSlate700 = Color(0xFF334155)
val ElectricBlue = Color(0xFF3B82F6)
val ElectricBlueLight = Color(0xFF60A5FA)
val EmeraldGreen = Color(0xFF10B981)
val AmberGold = Color(0xFFF59E0B)
val CrimsonRed = Color(0xFFEF4444)
val PureWhite = Color(0xFFFFFFFF)
val MutedSlate = Color(0xFF94A3B8)

private val DarkColorScheme = darkColorScheme(
    primary = ElectricBlue,
    onPrimary = PureWhite,
    primaryContainer = DarkSlate800,
    secondary = EmeraldGreen,
    onSecondary = PureWhite,
    tertiary = AmberGold,
    background = DarkSlate900,
    surface = DarkSlate800,
    surfaceVariant = DarkSlate700,
    onBackground = PureWhite,
    onSurface = PureWhite,
    onSurfaceVariant = MutedSlate
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF2563EB),
    onPrimary = PureWhite,
    secondary = Color(0xFF059669),
    onSecondary = PureWhite,
    background = Color(0xFFF8FAFC),
    surface = PureWhite,
    surfaceVariant = Color(0xFFF1F5F9),
    onBackground = Color(0xFF0F172A),
    onSurface = Color(0xFF0F172A),
    onSurfaceVariant = Color(0xFF64748B)
)

@Composable
fun ElectroFurnitureTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography(),
        content = content
    )
}
