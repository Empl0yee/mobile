package com.example.dorm.ui.common

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

val LocalLanguage = staticCompositionLocalOf { "en" }

@Composable
fun tr(en: String, pl: String): String = if (LocalLanguage.current == "pl") pl else en

@Composable
fun CompactHeader(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    action: @Composable RowScope.() -> Unit = {}
) {
    Surface(
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(60.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitle != null) Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            action()
            if (onBack != null) OutlinedButton(
                onClick = onBack,
                modifier = Modifier.heightIn(min = 48.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.onPrimary.copy(alpha = .8f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onPrimary)
            ) {
                Text(tr("Back", "Wstecz"))
            }
        }
    }
}

@Composable
fun LanguagePicker(language: String, onLanguage: (String) -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        listOf("en" to "English", "pl" to "Polski").forEach { (code, label) ->
            if (language == code) Button(onClick = { onLanguage(code) }, modifier = Modifier.weight(1f)) {
                Text(label)
            }
            else OutlinedButton(onClick = { onLanguage(code) }, modifier = Modifier.weight(1f)) {
                Text(label)
            }
        }
    }
}

@Composable
fun Avatar(name: String, small: Boolean = false) {
    val initials = name.trim().split(Regex("\\s+")).take(2).mapNotNull { it.firstOrNull() }.joinToString("").uppercase()
    Surface(
        shape = CircleShape,
        color = if (small) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
        contentColor = if (small) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onPrimary,
        modifier = Modifier.size(if (small) 40.dp else 80.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                initials,
                style = if (small) MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun NavGlyph(route: String, modifier: Modifier = Modifier) {
    val color = LocalContentColor.current
    Canvas(modifier.size(24.dp)) {
        val u = size.width / 24f
        fun line(x: Float, y: Float, a: Float, b: Float) = drawLine(
            color,
            Offset(x*u, y*u),
            Offset(a*u, b*u),
            strokeWidth=1.8f*u
        )
        fun rect(x: Float, y: Float, w: Float, h: Float) = drawRect(
            color,
            Offset(x*u, y*u),
            Size(w*u, h*u),
            style=Stroke(1.7f*u)
        )
        fun circle(x: Float, y: Float, r: Float) = drawCircle(
            color,
            r*u,
            Offset(x*u, y*u),
            style=Stroke(1.7f*u)
        )
        when (route) {
            "home" -> {
                line(2f, 11f, 12f, 3f)
                line(12f, 3f, 22f, 11f)
                rect(5f, 11f, 14f, 10f)
                rect(10f, 15f, 4f, 6f)
            }
            "laundry" -> {
                rect(4f, 2f, 16f, 20f)
                circle(12f, 13f, 5f)
                line(6f, 5f, 18f, 5f)
            }
            "notices" -> {
                line(5f, 17f, 19f, 17f)
                line(5f, 17f, 7f, 13f)
                line(19f, 17f, 17f, 13f)
                line(7f, 13f, 7f, 8f)
                line(17f, 13f, 17f, 8f)
                line(7f, 8f, 9f, 5f)
                line(9f, 5f, 15f, 5f)
                line(15f, 5f, 17f, 8f)
                line(12f, 3f, 12f, 5f)
                line(10f, 20f, 14f, 20f)
            }
            "guide" -> {
                rect(5f, 4f, 14f, 18f)
                rect(9f, 2f, 6f, 4f)
                line(8f, 12f, 11f, 15f)
                line(11f, 15f, 16f, 9f)
            }
            else -> {
                circle(12f, 7f, 4f)
                line(4f, 21f, 4f, 17f)
                line(4f, 17f, 8f, 14f)
                line(8f, 14f, 16f, 14f)
                line(16f, 14f, 20f, 17f)
                line(20f, 17f, 20f, 21f)
                line(20f, 21f, 4f, 21f)
            }
        }
    }
}
