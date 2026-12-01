package com.example.dorm.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Light = lightColorScheme(primary = Color(0xFFA6192E), onPrimary = Color.White)
private val Dark = darkColorScheme(primary = Color(0xFFD05F6F), onPrimary = Color(0xFF1A0A0D))

@Composable
fun DormTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Dark else Light, content = content)
}