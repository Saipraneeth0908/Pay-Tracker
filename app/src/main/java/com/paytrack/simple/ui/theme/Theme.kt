package com.paytrack.simple.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Define premium color palettes matching developer goals
val RoyalBlue = Color(0xFF1A73E8) // Standard work / Shift 1
val PineGreen = Color(0xFF1E8E3E) // Paid / Clear / Positive flows
val AlertCrimson = Color(0xFFD93025) // Outstanding balance / Due
val GoldenRod = Color(0xFFF9AB00) // Alone Shift Badge accent
val MysticPurple = Color(0xFF7B1FA2) // Alone Shift primary badge tint

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF8AB4F8),
    onPrimary = Color(0xFF174EA6),
    secondary = Color(0xFFADC6FF),
    background = Color(0xFF202124),
    surface = Color(0xFF303134),
    onBackground = Color(0xFFE8EAED),
    onSurface = Color(0xFFE8EAED),
    error = Color(0xFFF28B82)
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF1A73E8),
    onPrimary = Color.White,
    secondary = Color(0xFFE8F0FE),
    background = Color(0xFFF8F9FA),
    surface = Color.White,
    onBackground = Color(0xFF202124),
    onSurface = Color(0xFF202124),
    error = Color(0xFFD93025)
)

@Composable
fun PayTrackSimpleTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography(),
        content = content
    )
}
