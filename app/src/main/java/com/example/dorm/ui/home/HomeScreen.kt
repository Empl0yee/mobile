package com.example.dorm.ui.home

import androidx.compose.foundation.layout.*
import com.example.dorm.data.notice.NoticeState
import com.example.dorm.data.remote.NetworkConfig
import com.example.dorm.ui.notices.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.dorm.data.user.UserProfile
import com.example.dorm.data.booking.Booking
import com.example.dorm.data.booking.groupBookings
import com.example.dorm.data.booking.LaundryRules
import com.example.dorm.ui.laundry.bookingLocation
import com.example.dorm.ui.common.*
import com.example.dorm.ui.guide.GUIDE_STEP_COUNT
import kotlin.math.roundToInt

@Composable
fun HomeScreen(
    profile: UserProfile,
    onProfile: () -> Unit,
    onLaundry: () -> Unit,
    onNotices: () -> Unit,
    onGuide: () -> Unit,
    completed: Set<Int> = emptySet(),
    bookings: List<Booking>? = null,
    bookingError: Boolean = false,
    notices: NoticeState = NoticeState(),
    onRefreshNotices: () -> Unit = {},
    pending: Set<String> = emptySet(),
    rejectedCount: Int = 0,
    onDismissSync: () -> Unit = {},
    onOpenNotice: (String) -> Unit
) {
    val next = groupBookings(
        bookings.orEmpty().filter {
            it.belongsTo(profile.dorm.orEmpty(), profile.room)
        }
    ).firstOrNull { it.end.isAfter(LaundryRules.now()) }
    Scaffold(
        topBar = {
            CompactHeader(
                tr(
                    "Hello, ${profile.name.substringBefore(' ')}!",
                    "Cześć, ${profile.name.substringBefore(' ')}!"
                ),
                tr(
                    "DS ${profile.dorm} · Room ${profile.room}",
                    "DS ${profile.dorm} · Pokój ${profile.room}"
                ),
                action = {
                    Box(Modifier.clickable(onClick = onProfile)) {
                        Avatar(profile.name, true)
                    }
                }
            )
        }
    ) { pad ->
        Column(
            Modifier
                .padding(pad)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (!(1..GUIDE_STEP_COUNT).all { it in completed }) {
                Text(
                    tr("New resident guide", "Poradnik nowego mieszkańca"),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Column(
                        Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            if (completed.size == GUIDE_STEP_COUNT) tr("All steps completed!", "Wszystkie kroki ukończone!") else tr("Make yourself at home", "Poczuj się jak w domu"),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Row {
                            Text(
                                tr(
                                    "${completed.size} of $GUIDE_STEP_COUNT steps completed",
                                    "Ukończono ${completed.size} z $GUIDE_STEP_COUNT kroków"
                                ),
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text("${(completed.size * 100f / GUIDE_STEP_COUNT).roundToInt()}%", color = MaterialTheme.colorScheme.primary)
                        }
                        LinearProgressIndicator(
                            progress = { completed.size.toFloat() / GUIDE_STEP_COUNT },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedButton(onClick = onGuide, modifier = Modifier.fillMaxWidth()) {
                            Text(
                                if (completed.size == 5) tr("Review checklist", "Zobacz listę") else tr("Continue checklist", "Kontynuuj listę")
                            )
                        }
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    tr("Important notices", "Ważne ogłoszenia"),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onNotices) {
                    Text(tr("View all", "Zobacz wszystkie"))
                }
            }
            NoticeStatus(notices, onRefreshNotices)
            orderedNotices(notices.items).take(2).forEach { n ->
                androidx.compose.runtime.key(n.id, notices.dorm) {
                    NoticePreview(n, onClick = { onOpenNotice(n.id) })
                }
            }
            if (notices.items.any { !it.read }) Text(
                tr(
                    "Unread: ${notices.items.count { !it.read }}",
                    "Nieprzeczytane: ${notices.items.count { !it.read }}"
                ),
                style = MaterialTheme.typography.labelMedium
            )
            if (rejectedCount > 0) {
                Text(
                    tr(
                        "$rejectedCount pending slots could not be confirmed. Please choose another time.",
                        "Nie potwierdzono $rejectedCount terminów. Wybierz inny termin."
                    ),
                    color = MaterialTheme.colorScheme.error
                )
                TextButton(onClick = onDismissSync) {
                    Text(tr("Dismiss", "Zamknij"))
                }
            }

            //report issue
            OutlinedButton(
                onClick = {},
                enabled = false,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.outlinedButtonColors(
                    disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outline
                )
            ) {
                Text(tr("Report issue", "Zgłoś problem"))
            }

            //laundry
            Text(
                tr("Laundry", "Pralnia"),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(
                    Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        tr("Next reservation", "Najbliższa rezerwacja"),
                        style = MaterialTheme.typography.titleMedium
                    )
                    if (bookingError) Text(
                        tr(
                            "Unable to refresh local reservations.",
                            "Nie można odświeżyć lokalnych rezerwacji."
                        ),
                        color = MaterialTheme.colorScheme.error
                    )
                    when {
                        next != null -> {
                            Text("${next.date} · ${next.timeLabel}", fontWeight = FontWeight.Bold)
                            Text(bookingLocation(next.dorm, next.laundry))
                            if (next.slots.any { it.key in pending }) Text(
                                tr(
                                    "Contains pending slots · not confirmed",
                                    "Zawiera terminy oczekujące · niepotwierdzone"
                                ),
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        bookings == null -> Text(tr("Loading reservations…", "Wczytywanie rezerwacji…"))
                        else -> Text(tr("No upcoming reservations", "Brak nadchodzących rezerwacji"))
                    }
                    Text(
                        if (NetworkConfig.USE_HTTP) tr("Demo server · local copy", "Serwer testowy · kopia lokalna") else tr(
                            "Local demo · this device only",
                            "Test lokalny · tylko to urządzenie"
                        ),
                        style = MaterialTheme.typography.labelSmall
                    )
                    Button(onClick = onLaundry, modifier = Modifier.fillMaxWidth()) {
                        Text(tr("Open laundry", "Otwórz pralnię"))
                    }
                }
            }
        }
    }
}
