package com.example.dorm.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val UniversityRed = Color(0xFF8B231D)

private val Light = lightColorScheme(
    primary = UniversityRed,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFF9DDD8),
    onPrimaryContainer = Color(0xFF52120E),
    inversePrimary = Color(0xFFFFB4A9),
    secondary = Color(0xFF755650),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF1E2DE),
    onSecondaryContainer = Color(0xFF392723),
    tertiary = Color(0xFF785D3B),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFF7E4C9),
    onTertiaryContainer = Color(0xFF3D2B13),
    background = Color(0xFFFAF8F6),
    onBackground = Color(0xFF241E1C),
    surface = Color(0xFFFFFBF9),
    onSurface = Color(0xFF241E1C),
    surfaceVariant = Color(0xFFF0E6E2),
    onSurfaceVariant = Color(0xFF554A46),
    outline = Color(0xFF8B7B75),
    outlineVariant = Color(0xFFD8CBC5),
    surfaceTint = UniversityRed,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFAF5F2),
    surfaceContainer = Color(0xFFF5EEEA),
    surfaceContainerHigh = Color(0xFFEFE6E2),
    surfaceContainerHighest = Color(0xFFE8DEDA),
    inverseSurface = Color(0xFF392E2B),
    inverseOnSurface = Color(0xFFF9EFEB)
)

private val Dark = darkColorScheme(
    primary = Color(0xFFFFB4A9),
    onPrimary = Color(0xFF5C1611),
    primaryContainer = Color(0xFF70221C),
    onPrimaryContainer = Color(0xFFFFDDD6),
    inversePrimary = UniversityRed,
    secondary = Color(0xFFE5C1BA),
    onSecondary = Color(0xFF432D29),
    secondaryContainer = Color(0xFF513B36),
    onSecondaryContainer = Color(0xFFF8DFD9),
    tertiary = Color(0xFFE3C399),
    onTertiary = Color(0xFF422D13),
    tertiaryContainer = Color(0xFF584229),
    onTertiaryContainer = Color(0xFFF8E3C5),
    background = Color(0xFF1B1514),
    onBackground = Color(0xFFF4EAE7),
    surface = Color(0xFF1F1917),
    onSurface = Color(0xFFF4EAE7),
    surfaceVariant = Color(0xFF403532),
    onSurfaceVariant = Color(0xFFDBCBC5),
    outline = Color(0xFFA4938D),
    outlineVariant = Color(0xFF594A45),
    surfaceTint = Color(0xFFFFB4A9),
    surfaceContainerLowest = Color(0xFF171211),
    surfaceContainerLow = Color(0xFF251E1C),
    surfaceContainer = Color(0xFF2C2422),
    surfaceContainerHigh = Color(0xFF352C29),
    surfaceContainerHighest = Color(0xFF403532),
    inverseSurface = Color(0xFFF4EAE7),
    inverseOnSurface = Color(0xFF342A27)
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(12.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun DormTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) Dark else Light,
        shapes = AppShapes,
        content = content
    )
}
