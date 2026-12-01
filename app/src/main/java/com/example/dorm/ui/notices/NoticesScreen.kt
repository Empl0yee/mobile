package com.example.dorm.ui.notices

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.dorm.data.notice.*
import com.example.dorm.ui.common.*
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

fun orderedNotices(items: List<Notice>): List<Notice> = items.sortedWith(
    compareByDescending<Notice> { it.important }.thenByDescending { it.receivedAt ?: 0L }
)

@Composable
private fun formattedTime(value: Long): String {
    val locale = if (LocalLanguage.current == "pl") Locale.forLanguageTag("pl-PL") else Locale.UK
    return DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm", locale)
        .withZone(ZoneId.of("Europe/Warsaw")).format(Instant.ofEpochMilli(value))
}

@Composable
private fun ReceivedLabel(n: Notice) {
    val received = n.receivedAt
    Text(
        if (received != null) tr("Received: ", "Otrzymano: ") + formattedTime(received)
        else tr("Receipt date unavailable", "Brak daty otrzymania"),
        style = MaterialTheme.typography.labelSmall
    )
}

@Composable
fun NoticeChevron(up: Boolean = false, right: Boolean = false) {
    val color = LocalContentColor.current
    Canvas(Modifier.size(16.dp)) {
        val a = if (right) Offset(size.width * .35f, size.height * .2f) else Offset(size.width * .2f, size.height * (if (up) .65f else .35f))
        val b = if (right) Offset(size.width * .65f, size.height * .5f) else Offset(size.width * .5f, size.height * (if (up) .35f else .65f))
        val c = if (right) Offset(size.width * .35f, size.height * .8f) else Offset(size.width * .8f, a.y)
        drawLine(color, a, b, strokeWidth = 2.dp.toPx())
        drawLine(color, b, c, strokeWidth = 2.dp.toPx())
    }
}

@Composable
fun NoticeStatus(state: NoticeState, onRetry: () -> Unit) {
    if (state.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
    if (state.error) {
        Text(
            if (state.updated == null) tr(
                "Unable to load notices. No saved data.",
                "Nie można pobrać ogłoszeń. Brak zapisanych danych."
            ) else tr(
                "Refresh failed. Saved information may be outdated.",
                "Odświeżanie nieudane. Zapisane dane mogą być nieaktualne."
            ),
            color = MaterialTheme.colorScheme.error
        )
        OutlinedButton(onClick = onRetry, enabled = !state.loading) {
            Text(tr("Retry", "Ponów"))
        }
    }
    state.updated?.let {
        Text(
            tr("Last updated: ", "Ostatnia aktualizacja: ") + formattedTime(it),
            style = MaterialTheme.typography.labelSmall
        )
    }
    if (!state.loading && !state.error && state.updated != null && state.items.isEmpty()) Text(tr("No announcements", "Brak ogłoszeń"))
}

@Composable
private fun noticeColors(n: Notice) = CardDefaults.cardColors(
    containerColor = if (n.important) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceVariant
)

@Composable
private fun NoticeCategory(n: Notice) {
    Text(
        (if (!n.read) tr("NEW · ", "NOWE · ") else "") + if (n.important) tr("IMPORTANT", "WAŻNE") else tr("ADMINISTRATION", "ADMINISTRACJA"),
        style = MaterialTheme.typography.labelSmall
    )
}

// Compact clickable preview on Home, with an independent expand action.
@Composable
fun NoticePreview(n: Notice, onClick: () -> Unit) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val body = tr(n.body, n.bodyPl)
    var overflowing by remember(body) { mutableStateOf(false) }
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = noticeColors(n)
    ) {
        Column(
            Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    NoticeCategory(n)
                    Text(
                        tr(n.title, n.titlePl),
                        fontWeight = FontWeight.SemiBold,
                        style = MaterialTheme.typography.titleSmall
                    )
                }
                NoticeChevron(right = true)
            }
            ReceivedLabel(n)
            Text(
                body,
                style = MaterialTheme.typography.bodySmall,
                maxLines = if (expanded) Int.MAX_VALUE else 2,
                overflow = TextOverflow.Ellipsis,
                onTextLayout = {
                    if (!expanded) overflowing = it.hasVisualOverflow
                }
            )
            if (overflowing || expanded) {
                TextButton(
                    onClick = { expanded = !expanded },
                    modifier = Modifier.align(Alignment.End),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                ) {
                    Text(if (expanded) tr("Show less", "Zwiń") else tr("Read more", "Czytaj więcej"))
                    Spacer(Modifier.width(4.dp))
                    NoticeChevron(up = expanded)
                }
            }
        }
    }
}

@Composable
fun NoticeCard(
    n: Notice,
    onClick: () -> Unit,
    markOnTap: Boolean = true
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = noticeColors(n)
    ) {
        Row(
            Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                NoticeCategory(n)
                Text(
                    tr(n.title, n.titlePl),
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium
                )
                ReceivedLabel(n)
                Text(
                    tr(n.body, n.bodyPl),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            Spacer(Modifier.width(10.dp))
            NoticeChevron(right = true)
        }
    }
}

@Composable
fun NoticesScreen(
    state: NoticeState,
    onRetry: () -> Unit,
    onRead: (String) -> Unit,
    onBack: (() -> Unit)? = null
) {
    Scaffold(
        topBar = {
            CompactHeader(tr("Notice board", "Tablica ogłoszeń"), onBack = onBack)
        }
    ) { pad ->
        Column(
            Modifier
                .padding(pad)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                tr("Messages from your dormitory", "Ogłoszenia Twojego akademika"),
                style = MaterialTheme.typography.titleLarge
            )
            NoticeStatus(state, onRetry)
            OutlinedButton(onClick = onRetry, enabled = !state.loading) {
                Text(tr("Refresh", "Odśwież"))
            }
            orderedNotices(state.items).forEach { n -> NoticeCard(n, { onRead(n.id) }) }
        }
    }
}

@Composable
fun NoticeDetailsScreen(
    n: Notice?,
    state: NoticeState,
    onRetry: () -> Unit,
    onBack: () -> Unit
) {
    Scaffold(
        topBar = {
            CompactHeader(tr("Announcement", "Ogłoszenie"), onBack = onBack)
        }
    ) { pad ->
        Column(
            Modifier
                .padding(pad)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (n == null) {
                if (state.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
                else {
                    Text(tr("Announcement unavailable", "Ogłoszenie niedostępne"))
                    OutlinedButton(onClick = onRetry) {
                        Text(tr("Retry", "Ponów"))
                    }
                }
            } else {
                val categoryColor = if (n.important) MaterialTheme.colorScheme.errorContainer
                else MaterialTheme.colorScheme.surfaceVariant
                val categoryContent = if (n.important) MaterialTheme.colorScheme.onErrorContainer
                else MaterialTheme.colorScheme.onSurfaceVariant
                Surface(
                    color = categoryColor,
                    contentColor = categoryContent,
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, categoryColor)
                ) {
                    Box(Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                        NoticeCategory(n)
                    }
                }
                Text(
                    tr(n.title, n.titlePl),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    tr(
                        "Administration · DS ${state.dorm}",
                        "Administracja · DS ${state.dorm}"
                    ),
                    style = MaterialTheme.typography.bodyMedium
                )
                ReceivedLabel(n)
                if (state.error) Text(
                    tr(
                        "Saved information may be outdated.",
                        "Zapisane dane mogą być nieaktualne."
                    ),
                    color = MaterialTheme.colorScheme.error
                )
                HorizontalDivider()
                Text(tr(n.body, n.bodyPl), style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}
