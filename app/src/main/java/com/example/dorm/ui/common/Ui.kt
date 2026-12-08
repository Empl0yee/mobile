package com.example.dorm.ui.common

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.ui.draw.rotate
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import com.example.dorm.R
import com.example.dorm.ui.theme.UniversityRed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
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
        color = UniversityRed,
        contentColor = Color.White
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .height(76.dp)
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
                border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = .8f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
            ) {
                Text(tr("Back", "Wstecz"))
            }
            Spacer(Modifier.width(10.dp))
            Image(
                painter = painterResource(R.drawable.tul_header_logo),
                contentDescription = "Politechnika Łódzka",
                contentScale = ContentScale.Fit,
                modifier = Modifier.width(54.dp).height(64.dp)
            )
        }
    }
}

@Composable
fun LanguagePicker(language: String, onLanguage: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(
            onClick = { expanded = true },
            modifier = Modifier.heightIn(min = 40.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_language),
                contentDescription = tr("Language", "Język"),
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(7.dp))
            Text(if (language == "pl") "Polski" else "English", style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.width(6.dp))
            SmallChevron(expanded)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            listOf("en" to "English", "pl" to "Polski").forEach { (code, label) ->
                DropdownMenuItem(
                    text = { Text(label, fontWeight = if (code == language) FontWeight.SemiBold else FontWeight.Normal) },
                    onClick = { expanded = false; onLanguage(code) },
                    trailingIcon = { if (code == language) Text("✓", color = MaterialTheme.colorScheme.primary) }
                )
            }
        }
    }
}

@Composable
fun SmallChevron(up: Boolean = false) {
    val color = LocalContentColor.current
    Canvas(Modifier.size(14.dp)) {
        val left = Offset(size.width * .20f, size.height * if (up) .65f else .35f)
        val middle = Offset(size.width * .50f, size.height * if (up) .35f else .65f)
        val right = Offset(size.width * .80f, left.y)
        drawLine(color, left, middle, strokeWidth = 1.6.dp.toPx())
        drawLine(color, middle, right, strokeWidth = 1.6.dp.toPx())
    }
}

@Composable
fun Avatar(name: String, small: Boolean = false) {
    val initials = name.trim().split(Regex("\\s+")).take(2).mapNotNull { it.firstOrNull() }.joinToString("").uppercase()
    Surface(
        shape = CircleShape,
        color = if (small) Color.White else MaterialTheme.colorScheme.primary,
        contentColor = if (small) UniversityRed else MaterialTheme.colorScheme.onPrimary,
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
    val resource = when (route) {
        "home" -> R.drawable.ic_nav_home
        "laundry" -> R.drawable.ic_nav_laundry
        "notices" -> R.drawable.ic_nav_notices
        else -> R.drawable.ic_nav_profile
    }
    Icon(painterResource(resource), contentDescription = null, modifier = modifier.size(24.dp))
}

@Composable
fun AdminNavGlyph(route: String, modifier: Modifier = Modifier) {
    val resource = when (route) {
        "rooms" -> R.drawable.ic_admin_rooms
        "machines" -> R.drawable.ic_admin_laundry
        "users" -> R.drawable.ic_admin_users
        else -> R.drawable.ic_admin_dashboard
    }
    Icon(painterResource(resource), contentDescription = null, modifier = modifier.size(24.dp))
}

/** Rotate at least once on a manual refresh and keep spinning until loading finishes. */
@Composable
fun HeaderRefresh(
    enabled: Boolean = true,
    refreshing: Boolean = false,
    onClick: () -> Unit
) {
    var request by remember { mutableIntStateOf(0) }
    val angle = remember { Animatable(0f) }
    val stillRefreshing by rememberUpdatedState(refreshing)
    LaunchedEffect(request) {
        if (request != 0) {
            do {
                angle.snapTo(0f)
                angle.animateTo(-360f, animationSpec = tween(650, easing = LinearEasing))
            } while (stillRefreshing)
            angle.snapTo(0f)
        }
    }
    IconButton(
        onClick = {
            request++
            onClick()
        },
        enabled = enabled
    ) {
        Icon(
            painterResource(R.drawable.ic_refresh),
            contentDescription = tr("Refresh", "Odśwież"),
            modifier = Modifier.size(24.dp).rotate(angle.value)
        )
    }
}
