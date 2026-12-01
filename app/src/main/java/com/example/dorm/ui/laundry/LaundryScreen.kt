package com.example.dorm.ui.laundry

import android.content.ActivityNotFoundException
import android.content.Intent
import android.provider.CalendarContract
import androidx.compose.foundation.layout.*
import com.example.dorm.data.remote.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.CancellationException
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.text.style.TextAlign
import com.example.dorm.data.booking.*
import com.example.dorm.data.user.UserProfile
import com.example.dorm.ui.common.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun bookingLocation(dorm: String, laundry: Int): String = if (dorm == "1") tr("Shared laundry", "Pralnia wspólna") else tr("Floor $laundry", "Piętro $laundry")

private fun BookingResult.message(pl: Boolean, cancel: Boolean): String = when (this) {
    BookingResult.OK -> if (cancel) {
        if (pl) "Anulowano rezerwację." else "Reservation cancelled."
    } else {
        if (pl) "Zapisano rezerwację lokalnie." else "Reservation saved locally."
    }
    BookingResult.INVALID -> if (pl) "Nieprawidłowe dane rezerwacji." else "Invalid reservation details."
    BookingResult.PAST -> if (pl) "Termin już się rozpoczął lub minął." else "This slot has already started or passed."
    BookingResult.OUTSIDE_MONTH -> if (pl) "Rezerwacje są dostępne tylko w bieżącym miesiącu." else "Reservations are available only in the current month."
    BookingResult.TAKEN -> if (pl) "Termin jest zajęty." else "This slot is already booked."
    BookingResult.LIMIT -> if (pl) "Limit: 3 rezerwacje na pokój w tygodniu." else "Limit: 3 reservations per room per week."
    BookingResult.OVERLAP -> if (pl) "Pokój ma już rezerwację w tym czasie." else "Your room already has a booking at this time."
    BookingResult.NOT_FOUND -> if (pl) "Nie znaleziono rezerwacji." else "Reservation not found."
    BookingResult.PENDING_SYNC -> if (pl) "Zapisano do synchronizacji. Termin nie jest potwierdzony." else "Saved for sync. Slot is not confirmed."
    BookingResult.NETWORK_ERROR -> if (pl) "Brak połączenia testowego. Spróbuj ponownie." else "Demo network unavailable. Try again."
    BookingResult.STORAGE_ERROR -> if (pl) "Nie można zapisać danych. Spróbuj ponownie." else "Could not save data. Try again."
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LaundryScreen(
    profile: UserProfile,
    bookings: List<Booking>?,
    storageError: Boolean,
    onReserve: suspend (List<Booking>) -> BookingResult,
    onCancel: suspend (List<Booking>) -> BookingResult,
    onBack: () -> Unit,
    slotCache: SlotCache,
    pending: Set<String>,
    rejectedCount: Int,
    onDismissSync: () -> Unit,
    onSync: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val dark = isSystemInDarkTheme()
    val freeContainer = if (dark) Color(0xFF254B35) else Color(0xFFE5F4E8)
    val freeContent = if (dark) Color(0xFFB8E8C3) else Color(0xFF245D35)
    val dorm = profile.dorm.orEmpty()
    val pl = LocalLanguage.current == "pl"
    val locale = if (pl) Locale.forLanguageTag("pl-PL") else Locale.UK
    val format = DateTimeFormatter.ofPattern("d MMM", locale)
    val dayFormat = DateTimeFormatter.ofPattern("EEE", locale)
    var now by remember { mutableStateOf(LaundryRules.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = LaundryRules.now()
            delay(1000)
        }
    }
    val today = now.toLocalDate()
    val monthStart = today.withDayOfMonth(1)
    val monthEnd = LaundryRules.monthEnd(today)
    val thisWeek = LaundryRules.monday(today)
    val localBookings = bookings.orEmpty()
    val mine = localBookings.filter { it.belongsTo(dorm, profile.room) }
    val upcoming = groupBookings(mine).filter { it.end.isAfter(now) }
    val used = LaundryRules.weeklyCount(localBookings, dorm, profile.room, today)
    val laundries = LaundryRules.laundries(dorm)
    var creating by rememberSaveable(dorm) { mutableStateOf(false) }
    var dateString by rememberSaveable(dorm) { mutableStateOf(today.toString()) }
    val date = LocalDate.parse(dateString).let {
        if (it.isBefore(today) || it.isAfter(monthEnd)) today else it
    }
    val week = LaundryRules.monday(date)
    val mode by DemoSettings.mode.collectAsStateWithLifecycle()
    var reload by remember { mutableStateOf(0) }
    var states by remember(dorm, week) {
        mutableStateOf<Map<LocalDate, SlotState>>(emptyMap())
    }
    LaunchedEffect(dorm, date, creating, mode, reload) {
        if (creating) {
            states = states + (date to SlotState(date, loading = true))
            try {
                states = states + (date to slotCache.cached(dorm, date).copy(loading = true))
                states = states + (date to slotCache.refresh(dorm, date))
            } catch (e: CancellationException) {
                throw e
            }
            catch (_: Exception) {
                states = states + (date to (states[date] ?: SlotState(date)).copy(loading = false, error = true))
            }
        }
    }
    val dayState = states[date]
    val all = localBookings + states.values.flatMap { it.occupied }

    var floor by rememberSaveable(dorm) { mutableStateOf(laundries.firstOrNull() ?: 1) }
    var selectedKeys by rememberSaveable(dorm) { mutableStateOf(arrayListOf<String>()) }
    val selected = selectedKeys.mapNotNull(Booking::decode).filter {
        LaundryRules.inBookingMonth(it.date, today) && it.start.isAfter(now)
    }
    LaunchedEffect(now, date, selectedKeys) {
        val validKeys = selected.map { it.key }
        if (selectedKeys != validKeys) selectedKeys = ArrayList(validKeys)
        if (dateString != date.toString()) dateString = date.toString()
    }
    var pendingCancel by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    var confirm by rememberSaveable { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val editorSnackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val ready = bookings != null && !storageError && !busy
    val selectedUsed = LaundryRules.weeklyCount(localBookings, dorm, profile.room, date)
    val validSelection = LaundryRules.checkBatch(all, selected, now) == BookingResult.OK && selected.all {
        states[it.date]?.updated != null && states[it.date]?.loading == false
    }
    fun closeEditor() {
        if (!busy) {
            creating = false
            selectedKeys = arrayListOf()
            confirm = false
        }
    }
    fun change(candidates: List<Booking>, cancel: Boolean) {
        if (busy) return
        busy = true
        scope.launch {
            try {
                val result = if (cancel) onCancel(candidates) else onReserve(candidates)
                if ((result == BookingResult.OK || result == BookingResult.PENDING_SYNC) && !cancel) {
                    selectedKeys = arrayListOf()
                    creating = false
                }
                else if (result == BookingResult.TAKEN || result == BookingResult.OVERLAP || result == BookingResult.LIMIT) {
                    selectedKeys = arrayListOf()
                    reload++
                }
                busy = false
                val host = if (creating) editorSnackbar else snackbar
                host.showSnackbar(result.message(pl, cancel))
            } finally {
                busy = false
            }
        }
    }
    fun addToCalendar(b: BookingGroup) {
        val intent = Intent(Intent.ACTION_INSERT).setData(CalendarContract.Events.CONTENT_URI)
            .putExtra(
                CalendarContract.Events.TITLE,
                if (pl) "Pralnia DS $dorm" else "Laundry DS $dorm"
            )
            .putExtra(
                CalendarContract.EXTRA_EVENT_BEGIN_TIME,
                b.start.atZone(LaundryRules.zone).toInstant().toEpochMilli()
            )
            .putExtra(
                CalendarContract.EXTRA_EVENT_END_TIME,
                b.end.atZone(LaundryRules.zone).toInstant().toEpochMilli()
            )
            .putExtra(
                CalendarContract.Events.EVENT_LOCATION,
                if (dorm == "1") "DS 1" else "DS $dorm · ${if(pl) "Piętro" else "Floor"} ${b.laundry}"
            )
            .putExtra(
                CalendarContract.Events.DESCRIPTION,
                if (pl) "Rezerwacja zapisana na tym urządzeniu" else "Reservation saved on this device"
            )
        try {
            context.startActivity(intent)
        }
        catch (_: ActivityNotFoundException) {
            scope.launch {
                snackbar.showSnackbar(if (pl) "Brak aplikacji kalendarza." else "No calendar app available.")
            }
        }
        catch (_: SecurityException) {
            scope.launch {
                snackbar.showSnackbar(if (pl) "Nie można otworzyć kalendarza." else "Could not open calendar.")
            }
        }
    }
    Scaffold(
        topBar = {
            CompactHeader(tr("Laundry · DS $dorm", "Pralnia · DS $dorm"))
        },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { pad ->
        Column(
            Modifier
                .padding(pad)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (storageError) Text(
                tr(
                    "Local storage unavailable. Retrying…",
                    "Pamięć lokalna niedostępna. Ponawianie…"
                ),
                color = MaterialTheme.colorScheme.error
            )
            else if (bookings == null) LinearProgressIndicator(Modifier.fillMaxWidth())
            AllowanceCard(
                profile.room,
                used,
                thisWeek,
                format,
                bookings != null
            )
            if (rejectedCount > 0) {
                Text(
                    tr(
                        "$rejectedCount pending slots were rejected. Choose another time.",
                        "Odrzucono $rejectedCount oczekujących terminów. Wybierz inny termin."
                    ),
                    color = colors.error
                )
                TextButton(onClick = onDismissSync) {
                    Text(tr("Dismiss", "Zamknij"))
                }
            }
            if (mine.any { it.key in pending }) OutlinedButton(onClick = onSync) {
                Text(tr("Retry pending synchronization", "Ponów synchronizację"))
            }
            Text(
                tr("Active reservations", "Aktywne rezerwacje"),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            if (bookings == null) Text(tr("Loading…", "Wczytywanie…"))
            else if (upcoming.isEmpty()) OutlinedCard(Modifier.fillMaxWidth()) {
                Text(
                    tr("No upcoming reservations", "Brak nadchodzących rezerwacji"),
                    Modifier.padding(16.dp)
                )
            }
            upcoming.forEach { b ->
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Column(
                        Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            "${b.date.format(format)} · ${b.timeLabel}",
                            fontWeight = FontWeight.Bold
                        )
                        Text(bookingLocation(b.dorm, b.laundry))
                        Text(
                            tr(
                                "${b.slots.size} slots · ${b.slots.size * 2} hours",
                                "${b.slots.size} term. · ${b.slots.size * 2} godz."
                            ),
                            style = MaterialTheme.typography.labelMedium
                        )
                        if (b.slots.any { it.key in pending }) Text(
                            tr(
                                "Contains pending slots · not confirmed",
                                "Zawiera terminy oczekujące · niepotwierdzone"
                            ),
                            color = colors.error
                        )
                        OutlinedButton(
                            enabled = b.slots.none { it.key in pending },
                            onClick = { addToCalendar(b) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(tr("Add to calendar", "Dodaj do kalendarza"))
                        }
                        val future = b.slots.filter { it.start.isAfter(now) }
                        if (future.isNotEmpty()) OutlinedButton(
                            enabled = ready,
                            onClick = {
                                pendingCancel = ArrayList(future.map { it.key })
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                if (future.size == b.slots.size) tr("Cancel reservation", "Anuluj rezerwację") else tr("Cancel remaining slots", "Anuluj pozostałe terminy")
                            )
                        }
                    }
                }
            }
            Button(
                onClick = {
                    dateString = today.toString()
                    floor = laundries.firstOrNull() ?: 1
                    selectedKeys = arrayListOf()
                    creating = true
                },
                enabled = ready,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text(tr("+ New reservation", "+ Nowa rezerwacja"))
            }
        }
    }
    if (creating) Dialog(
        onDismissRequest = { closeEditor() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnClickOutside = false,
            dismissOnBackPress = !busy
        )
    ) {
        Surface(Modifier.fillMaxSize()) {
            Scaffold(
                topBar = {
                    CompactHeader(tr("New reservation", "Nowa rezerwacja"), onBack = { closeEditor() })
                },
                snackbarHost = { SnackbarHost(editorSnackbar) }
            ) { pad ->
                Column(
                    Modifier
                        .padding(pad)
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (storageError) Text(
                        tr("Local storage unavailable.", "Pamięć lokalna niedostępna."),
                        color = MaterialTheme.colorScheme.error
                    )
                    AllowanceCard(
                        profile.room,
                        selectedUsed,
                        week,
                        format,
                        bookings != null
                    )
                    Text(
                        tr("Select a date", "Wybierz datę"),
                        style = MaterialTheme.typography.titleLarge
                    )
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = {
                                dateString = maxOf(week.minusWeeks(1), today).toString()
                                selectedKeys = arrayListOf()
                            },
                            enabled = !busy && week.isAfter(thisWeek),
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier.width(48.dp)
                        ) {
                            Text("‹")
                        }
                        Text(
                            "${maxOf(week, monthStart).format(format)} – ${minOf(week.plusDays(6), monthEnd).format(format)}",
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            fontWeight = FontWeight.SemiBold
                        )
                        OutlinedButton(
                            onClick = {
                                dateString = week.plusWeeks(1).toString()
                                selectedKeys = arrayListOf()
                            },
                            enabled = !busy && !week.plusWeeks(1).isAfter(monthEnd),
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier.width(48.dp)
                        ) {
                            Text("›")
                        }
                    }
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        (0L..6L).forEach { offset ->
                            val d = week.plusDays(offset)
                            val picked = d == date
                            val inMonth = LaundryRules.inBookingMonth(d, today)
                            val past = d.isBefore(today)
                            if (!inMonth) {
                                Spacer(Modifier.weight(1f))
                            } else Surface(
                                onClick = { dateString = d.toString() },
                                enabled = !busy && !past,
                                modifier = Modifier.weight(1f),
                                shape = MaterialTheme.shapes.medium,
                                color = when {
                                    picked -> colors.primary;
                                    past -> colors.onSurface.copy(alpha = 0.08f);
                                    else -> colors.surfaceVariant
                                },
                                contentColor = when {
                                    picked -> colors.onPrimary;
                                    past -> colors.onSurface.copy(alpha = 0.38f);
                                    else -> colors.onSurfaceVariant
                                }
                            ) {
                                Column(
                                    Modifier.padding(vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        d.format(dayFormat),
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1
                                    )
                                    Text(d.dayOfMonth.toString(), fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                    Text(
                        tr(
                            "Reservations open for the current calendar month.",
                            "Rezerwacje są dostępne tylko w bieżącym miesiącu."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                    Text(
                        tr("Select laundry", "Wybierz pralnię"),
                        style = MaterialTheme.typography.titleLarge
                    )
                    if (dorm == "1") OutlinedCard(Modifier.fillMaxWidth()) {
                        Text(bookingLocation(dorm, 1), Modifier.padding(14.dp))
                    }
                    else laundries.chunked(3).forEach { row ->
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            row.forEach { f ->
                                FilterChip(
                                    selected = floor == f,
                                    enabled = !busy,
                                    onClick = { floor = f },
                                    label = { Text(bookingLocation(dorm, f)) },
                                    modifier = Modifier.weight(1f),
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = colors.surfaceVariant,
                                        labelColor = colors.onSurfaceVariant,
                                        selectedContainerColor = colors.primary,
                                        selectedLabelColor = colors.onPrimary
                                    )
                                )
                            }
                            repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                    Text(
                        tr("Available time slots", "Dostępne terminy"),
                        style = MaterialTheme.typography.titleLarge
                    )
                    if (dayState == null || dayState?.loading == true) LinearProgressIndicator(Modifier.fillMaxWidth())
                    if (dayState?.error == true) {
                        Text(
                            if (dayState.updated == null) tr(
                                "No saved availability. Retry to load slots.",
                                "Brak zapisanej dostępności. Ponów pobieranie."
                            ) else tr(
                                "Saved availability may be outdated. Offline requests remain pending.",
                                "Zapisana dostępność może być nieaktualna. Rezerwacje offline oczekują."
                            ),
                            color = colors.error
                        )
                        OutlinedButton(onClick = { reload++ }) {
                            Text(tr("Retry", "Ponów"))
                        }
                    }
                    dayState?.updated?.let {
                        Text(
                            tr("Last updated: ", "Ostatnia aktualizacja: ") + java.text.DateFormat.getDateTimeInstance().format(java.util.Date(it)),
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                    Text(
                        tr(
                            "Choose up to 3 slots in the selected week. Changing weeks clears your selection.",
                            "Wybierz do 3 terminów w wybranym tygodniu. Zmiana tygodnia czyści wybór."
                        ),
                        style = MaterialTheme.typography.bodySmall
                    )
                    LaundryRules.hours.chunked(2).forEach { pair ->
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { hour ->
                                val b = Booking(
                                    dorm,
                                    LaundryRules.normalizeRoom(profile.room),
                                    floor,
                                    date,
                                    hour
                                )
                                val isSelected = b in selected
                                val result = LaundryRules.checkBatch(all, selected + b, now)
                                val base = LaundryRules.check(all, b, now)
                                val label = when {
                                    base == BookingResult.PAST -> tr("Past", "Minione")
                                    isSelected -> tr("Selected", "Wybrano")
                                    b in mine -> tr("Your booking", "Twoja rezerwacja")
                                    base == BookingResult.TAKEN -> tr("Booked", "Zajęte")
                                    base == BookingResult.OVERLAP || result == BookingResult.OVERLAP -> tr("Room busy", "Pokój zajęty")
                                    base == BookingResult.LIMIT || selected.size >= 3 || result == BookingResult.LIMIT -> tr("Limit reached", "Limit osiągnięty")
                                    result == BookingResult.OK -> tr("Free", "Wolne")
                                    else -> tr("Unavailable", "Niedostępne")
                                }
                                val available = bookings != null && !storageError && result == BookingResult.OK && dayState?.updated != null && dayState?.loading == false
                                val slotContainer = when {
                                    base == BookingResult.PAST -> colors.onSurface.copy(alpha = 0.08f)
                                    isSelected -> colors.primary
                                    available -> freeContainer
                                    else -> colors.surfaceVariant
                                }
                                val slotContent = when {
                                    base == BookingResult.PAST -> colors.onSurface.copy(alpha = 0.38f)
                                    isSelected -> colors.onPrimary
                                    available -> freeContent
                                    else -> colors.onSurfaceVariant
                                }
                                OutlinedCard(
                                    onClick = {
                                        selectedKeys = ArrayList(
                                            if (isSelected) selected.map { it.key }.filterNot { it == b.key }
                                            else selected.map { it.key } + b.key
                                        )
                                    },
                                    enabled = ready && base != BookingResult.PAST && (isSelected || available),
                                    modifier = Modifier.weight(1f),
                                    colors = CardDefaults.outlinedCardColors(
                                        containerColor = slotContainer,
                                        contentColor = slotContent,
                                        disabledContainerColor = slotContainer,
                                        disabledContentColor = slotContent
                                    )
                                ) {
                                    Column(
                                        Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(b.timeLabel, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            if (bookings == null || dayState?.updated == null || dayState?.loading == true) "—" else label,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                }
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                    Text(
                        tr("Selected: ${selected.size} / 3", "Wybrano: ${selected.size} / 3"),
                        fontWeight = FontWeight.Bold
                    )
                    groupBookings(selected).forEach { b ->
                        Text(
                            "${b.date.format(format)} · ${b.timeLabel} · ${bookingLocation(b.dorm, b.laundry)}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    if (selected.isNotEmpty()) TextButton(onClick = { selectedKeys = arrayListOf() }, enabled = !busy) {
                        Text(tr("Clear selection", "Wyczyść wybór"))
                    }
                    Button(
                        onClick = { confirm = true },
                        enabled = ready && validSelection,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Text(
                            if (busy) tr("Saving…", "Zapisywanie…") else tr("Confirm reservation", "Potwierdź rezerwację")
                        )
                    }
                }
            }
        }
    }
    if (confirm && creating) AlertDialog(
        onDismissRequest = { confirm = false },
        title = {
            Text(tr("Confirm reservation?", "Potwierdzić rezerwację?"))
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                groupBookings(selected).forEach { b ->
                    Text("${b.date.format(format)} · ${b.timeLabel} · ${bookingLocation(b.dorm, b.laundry)}")
                }
                Text(
                    tr(
                        "Uses ${selected.size} weekly slots. If the demo service is unavailable, the request remains pending.",
                        "Wykorzystuje ${selected.size} terminów tygodniowych. Przy braku usługi testowej rezerwacja oczekuje."
                    )
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = ready && validSelection,
                onClick = {
                    confirm = false
                    change(selected, false)
                }
            ) {
                Text(tr("Confirm", "Potwierdź"))
            }
        },
        dismissButton = {
            TextButton(onClick = { confirm = false }) {
                Text(tr("Back", "Wstecz"))
            }
        }
    )
    val toCancel = pendingCancel.mapNotNull(Booking::decode)
    if (toCancel.isNotEmpty()) AlertDialog(
        onDismissRequest = { pendingCancel = arrayListOf() },
        title = {
            Text(tr("Cancel reservation?", "Anulować rezerwację?"))
        },
        text = {
            Text(
                tr(
                    "${toCancel.size} slots will be returned to your weekly allowance. Calendar events must be removed separately.",
                    "${toCancel.size} term. wróci do limitu tygodniowego. Wydarzenia w kalendarzu należy usunąć osobno."
                )
            )
        },
        confirmButton = {
            TextButton(
                enabled = ready,
                onClick = {
                    pendingCancel = arrayListOf()
                    change(toCancel, true)
                }
            ) {
                Text(tr("Cancel reservation", "Anuluj rezerwację"))
            }
        },
        dismissButton = {
            TextButton(onClick = { pendingCancel = arrayListOf() }) {
                Text(tr("Keep reservation", "Zachowaj rezerwację"))
            }
        }
    )
}

@Composable
private fun AllowanceCard(
    room: String,
    used: Int,
    week: LocalDate,
    format: DateTimeFormatter,
    loaded: Boolean
) {
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(
            Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                tr("Weekly allowance · Room $room", "Limit tygodniowy · Pokój $room"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text("${week.format(format)} – ${week.plusDays(6).format(format)}")
            Text(
                if (!loaded) "— / 3" else tr("$used / 3 slots used", "$used / 3 wykorzystanych terminów")
            )
            LinearProgressIndicator(
                progress = { (used / 3f).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth()
            )
            if (loaded) Text(
                tr(
                    "${(3 - used).coerceAtLeast(0)} slots remaining",
                    "Pozostało ${(3 - used).coerceAtLeast(0)} term."
                ),
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}
