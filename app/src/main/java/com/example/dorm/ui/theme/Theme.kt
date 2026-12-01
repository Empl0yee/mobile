package com.example.dorm.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Light = lightColorScheme(
    primary = Color(0xFFA6192E), onPrimary = Color.White,
    tertiaryContainer = Color(0xFFFFE3B0), onTertiaryContainer = Color(0xFF3B2A00)
)
private val Dark = darkColorScheme(
    primary = Color(0xFFE0566B), onPrimary = Color(0xFF1A0A0D),
    tertiaryContainer = Color(0xFF5A4300), onTertiaryContainer = Color(0xFFFFE3B0)
)

@Composable
fun DormTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (darkTheme) Dark else Light, typography = Typography, content = content)
}
