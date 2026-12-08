package com.example.dorm.ui.server

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.provider.CalendarContract
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.res.painterResource
import com.example.dorm.R
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.core.view.WindowCompat
import com.example.dorm.ui.theme.UniversityRed
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.dorm.data.server.*
import com.example.dorm.ui.common.*
import com.example.dorm.ui.guide.GUIDE_STEP_COUNT
import com.example.dorm.ui.guide.GuideScreen
import java.time.Instant
import java.time.format.DateTimeFormatter

@Composable
fun ServerRoot(vm: ServerViewModel = viewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    val language by vm.language.collectAsStateWithLifecycle()
    val activity = LocalContext.current as? Activity
    DisposableEffect(activity) {
        val controller = activity?.window?.let { WindowCompat.getInsetsController(it, it.decorView) }
        val previous = controller?.isAppearanceLightStatusBars
        controller?.isAppearanceLightStatusBars = false
        onDispose { if (previous != null) controller?.isAppearanceLightStatusBars = previous }
    }
    CompositionLocalProvider(LocalLanguage provides language) {
        if (state.booting) {
            Box(Modifier.fillMaxSize().background(UniversityRed), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = androidx.compose.ui.graphics.Color.White) }
        } else {
            val p = state.profile
            if (p == null) {
                AuthScreen(state, vm, language)
            } else {
                key(p.id, p.role, p.dormId) {
                    if (p.isAdmin) AdminRoot(p, vm, language)
                    else ResidentTabs(p, state, vm, language)
                }
            }
        }
    }
}

@Composable
private fun AuthScreen(s: ServerUiState, vm: ServerViewModel, language: String) {
    var registering by rememberSaveable { mutableStateOf(false) }
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var room by rememberSaveable { mutableStateOf("") }
    var dormId by rememberSaveable { mutableStateOf(0) }
    var passwordVisible by remember { mutableStateOf(false) }
    val dorm = s.dorms.firstOrNull { it.id == dormId }
    val valid = email.trim().contains('@') && password.length >= 8 &&
        (!registering || (dorm != null && name.isNotBlank() && room.isNotBlank()))
    LaunchedEffect(registering) { if (registering && s.dorms.isEmpty()) vm.loadDorms() }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { CompactHeader(tr("Dormitory", "Akademik"), "Politechnika Łódzka") }
    ) { pad ->
        BoxWithConstraints(
            Modifier.fillMaxSize().padding(pad).consumeWindowInsets(pad).imePadding()
        ) {
            val availableHeight = maxHeight
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                    .heightIn(min = availableHeight).padding(horizontal = 24.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    Modifier.fillMaxWidth().heightIn(min = (availableHeight - 84.dp).coerceAtLeast(0.dp)),
                    contentAlignment = if (registering) Alignment.TopCenter else Alignment.Center
                ) {
                    Column(Modifier.widthIn(max = 420.dp).fillMaxWidth()) {
                        Text(
                            if (registering) tr("Create account", "Utwórz konto") else tr("Welcome back", "Witaj ponownie"),
                            style = if (registering) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(if (registering) 4.dp else 10.dp))
                        Text(
                            if (registering) tr("Enter your details to join your dormitory.", "Podaj dane, aby dołączyć do akademika.")
                            else tr("Sign in to manage your dormitory and laundry reservations.", "Zaloguj się, aby zarządzać rezerwacjami pralni."),
                            style = if (registering) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(if (registering) 6.dp else 16.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(if (registering) 3.dp else 12.dp)) {
                            if (registering) {
                                DormitoryDropdown(s.dorms, dormId, { dormId = it }, !s.busy)
                                if (s.dorms.isEmpty() && !s.busy) {
                                    OutlinedButton(onClick = vm::loadDorms, modifier = Modifier.fillMaxWidth()) {
                                        Text(tr("Retry loading dormitories", "Ponów pobieranie akademików"))
                                    }
                                }
                                ResidentField(name, { name = it }, tr("Full name", "Imię i nazwisko"), !s.busy)
                                ResidentField(room, { room = it }, tr("Room number", "Numer pokoju"), !s.busy,
                                    keyboardType = KeyboardType.Ascii, placeholder = "603")
                            }
                            ResidentField(email, { email = it }, "Email", !s.busy,
                                keyboardType = KeyboardType.Email, placeholder = "student@example.com")
                            ResidentField(password, { password = it }, tr("Password", "Hasło"), !s.busy,
                                keyboardType = KeyboardType.Password, secret = !passwordVisible,
                                trailing = {
                                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                        Icon(painterResource(if (passwordVisible) R.drawable.ic_eye_off else R.drawable.ic_eye),
                                            contentDescription = if (passwordVisible) tr("Hide password", "Ukryj hasło") else tr("Show password", "Pokaż hasło"),
                                            modifier = Modifier.size(22.dp))
                                    }
                                })
                        }
                        s.error?.let {
                            Spacer(Modifier.height(8.dp))
                            Surface(color = MaterialTheme.colorScheme.errorContainer, shape = MaterialTheme.shapes.small) {
                                Text(it, color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.fillMaxWidth().padding(12.dp), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        Button(
                            onClick = {
                                if (registering) vm.authenticate(email.trim(), password, name.trim(), dormId, room.trim())
                                else vm.authenticate(email.trim(), password)
                            },
                            enabled = !s.busy && valid,
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                            shape = MaterialTheme.shapes.small
                        ) {
                            Text(if (registering) tr("Create account", "Utwórz konto") else tr("Sign in", "Zaloguj się"),
                                fontWeight = FontWeight.SemiBold)
                        }
                        Spacer(Modifier.height(4.dp))
                        TextButton(
                            onClick = { registering = !registering; password = ""; passwordVisible = false },
                            enabled = !s.busy,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        ) {
                            Text(if (registering) tr("Already registered? Sign in", "Masz konto? Zaloguj się") else tr("Create an account", "Utwórz konto"))
                        }
                        if (!registering && s.error != null) {
                            TextButton(onClick = vm::restore, enabled = !s.busy, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                                Text(tr("Retry saved session", "Ponów zapisaną sesję"))
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                LanguagePicker(language, vm::setLanguage)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DormitoryDropdown(dorms: List<ServerDorm>, selected: Int, onSelect: (Int) -> Unit, enabled: Boolean) {
    var expanded by remember { mutableStateOf(false) }
    val available = enabled && dorms.isNotEmpty()
    ExposedDropdownMenuBox(
        expanded = expanded && available,
        onExpandedChange = { expanded = it && available },
        modifier = Modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = dorms.firstOrNull { it.id == selected }?.name.orEmpty(),
            onValueChange = {}, readOnly = true, enabled = available,
            label = { Text(tr("Dormitory", "Akademik")) },
            placeholder = { Text(if (dorms.isEmpty()) tr("No dormitories loaded", "Brak pobranych akademików") else tr("Select dormitory", "Wybierz akademik")) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded && available) },
            singleLine = true,
            modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled = available).fillMaxWidth(),
            shape = MaterialTheme.shapes.small,
            colors = residentFieldColors()
        )
        ExposedDropdownMenu(expanded = expanded && available, onDismissRequest = { expanded = false }) {
            dorms.forEach { dorm ->
                DropdownMenuItem(
                    text = { Text(dorm.name) },
                    onClick = { onSelect(dorm.id); expanded = false },
                    trailingIcon = { if (dorm.id == selected) Text("✓", color = MaterialTheme.colorScheme.primary) }
                )
            }
        }
    }
}

@Composable
internal fun residentFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = MaterialTheme.colorScheme.surface,
    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
    disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    focusedBorderColor = MaterialTheme.colorScheme.primary,
    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
    focusedLabelColor = MaterialTheme.colorScheme.primary,
    cursorColor = MaterialTheme.colorScheme.primary
)

@Composable
internal fun ResidentField(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    enabled: Boolean,
    keyboardType: KeyboardType = KeyboardType.Text,
    placeholder: String = "",
    secret: Boolean = false,
    trailing: (@Composable () -> Unit)? = null
) {
    OutlinedTextField(
        value = value, onValueChange = onChange,
        label = { Text(label) },
        placeholder = { if (placeholder.isNotEmpty()) Text(placeholder) },
        singleLine = true, enabled = enabled,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        visualTransformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None,
        trailingIcon = trailing,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        colors = residentFieldColors()
    )
}

private fun ServerProfile.guideDorm(): String {
    val names = listOf("I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX")
    val index = names.indexOf(dormName.substringBefore(' ').uppercase())
    return if (index >= 0) (index + 1).toString() else dormName
}

@Composable
private fun ResidentTabs(p: ServerProfile, s: ServerUiState, vm: ServerViewModel, language: String) {
    var tab by rememberSaveable { mutableStateOf("home") }
    var guideOpen by rememberSaveable { mutableStateOf(false) }
    val tabs = listOf("home" to tr("Home", "Start"), "laundry" to tr("Laundry", "Pralnia"),
        "notices" to tr("Notices", "Ogłoszenia"), "profile" to tr("Profile", "Profil"))
    LaunchedEffect(tab, guideOpen) { if (tab == "laundry" && !guideOpen) vm.openLaundry() }
    BackHandler(guideOpen || tab != "home") { if (guideOpen) guideOpen = false else tab = "home" }
    Scaffold(contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom), bottomBar = {
        if (!guideOpen) NavigationBar {
            tabs.forEach { (id, label) -> NavigationBarItem(selected = tab == id, onClick = { tab = id },
                icon = { NavGlyph(id) }, label = { Text(label) }) }
        }
    }) { pad ->
        Box(Modifier.fillMaxSize().padding(pad).consumeWindowInsets(pad)) {
            if (guideOpen) GuideScreen(p.guideDorm(), s.guide, vm::toggleGuide, { guideOpen = false; tab = "laundry" }, { guideOpen = false })
            else androidx.compose.animation.Crossfade(targetState = tab, animationSpec = tween(220), label = "serverTab") { target ->
                when (target) {
                    "home" -> ServerHome(p, s, { tab = "laundry" }, { tab = "notices" }, { guideOpen = true })
                    "laundry" -> ServerLaundry(s, vm)
                    "notices" -> ServerNotices()
                    "profile" -> ServerProfileScreen(p, s, language, vm, { guideOpen = true })
                }
            }
        }
    }
}

@Composable
private fun ServerHome(p: ServerProfile, s: ServerUiState, laundry: () -> Unit, notices: () -> Unit, guide: () -> Unit) {
    val count = (1..GUIDE_STEP_COUNT).count { it in s.guide }
    val next = groupServerBookings(s.own).firstOrNull { it.endsAt > Instant.now() }
    Scaffold(topBar = { CompactHeader(tr("Hello, ${p.name.substringBefore(' ')}!", "Cześć, ${p.name.substringBefore(' ')}!"),
        tr("${p.dormName} · Room ${p.room}", "${p.dormName} · Pokój ${p.room}")) }) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (count < GUIDE_STEP_COUNT) {
                Text(tr("New resident guide", "Poradnik nowego mieszkańca"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(tr("Make yourself at home", "Poczuj się jak w domu"), style = MaterialTheme.typography.titleMedium)
                        Text(tr("$count of $GUIDE_STEP_COUNT steps completed", "Ukończono $count z $GUIDE_STEP_COUNT kroków"))
                        LinearProgressIndicator(progress = { count.toFloat() / GUIDE_STEP_COUNT }, modifier = Modifier.fillMaxWidth())
                        OutlinedButton(onClick = guide, modifier = Modifier.fillMaxWidth()) { Text(tr("Continue checklist", "Kontynuuj listę")) }
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(tr("Important notices", "Ważne ogłoszenia"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                TextButton(onClick = notices) { Text(tr("View all", "Zobacz wszystkie")) }
            }
            Text(tr("Not available yet.", "Jeszcze nie jest dostępne."), style = MaterialTheme.typography.bodySmall)
            OutlinedButton(onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth()) { Text(tr("Report issue", "Zgłoś problem")) }
            Text(tr("Laundry", "Pralnia"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(tr("Next known reservation", "Najbliższa znana rezerwacja"), style = MaterialTheme.typography.titleMedium)
                    if (next != null) { Text("${next.date} · ${next.timeLabel}", fontWeight = FontWeight.Bold); Text(next.machineName) }
                    else Text(tr("No reservations saved on this device", "Brak rezerwacji zapisanych na tym urządzeniu"))
                    Button(onClick = laundry, modifier = Modifier.fillMaxWidth()) { Text(tr("Open laundry", "Otwórz pralnię")) }
                }
            }
        }
    }
}

@Composable
private fun ServerNotices() {
    Scaffold(topBar = { CompactHeader(tr("Notice board", "Tablica ogłoszeń")) }) { pad ->
        Column(Modifier.padding(pad).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(tr("Messages from your dormitory", "Ogłoszenia Twojego akademika"), style = MaterialTheme.typography.titleLarge)
        }
    }
}

@Composable
private fun ServerProfileScreen(p: ServerProfile, s: ServerUiState, language: String, vm: ServerViewModel, guide: () -> Unit) {
    Scaffold(topBar = { CompactHeader(tr("My profile", "Mój profil")) }) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Avatar(p.name)
            Text(p.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(p.email)
            Text(tr("Signed in", "Zalogowano"), color = MaterialTheme.colorScheme.primary)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedCard(Modifier.weight(1f)) { Column(Modifier.padding(16.dp)) { Text(tr("Dormitory", "Akademik")); Text(p.dormName, style = MaterialTheme.typography.titleLarge) } }
                OutlinedCard(Modifier.weight(1f)) { Column(Modifier.padding(16.dp)) { Text(tr("Room", "Pokój")); Text(p.room, style = MaterialTheme.typography.titleLarge) } }
            }
            if ((1..GUIDE_STEP_COUNT).all { it in s.guide }) OutlinedButton(onClick = guide, modifier = Modifier.fillMaxWidth()) { Text(tr("New resident guide · Completed", "Poradnik mieszkańca · Ukończono")) }
            OutlinedButton(onClick = vm::logout, enabled = !s.busy, modifier = Modifier.fillMaxWidth()) { Text(tr("Sign out", "Wyloguj się")) }
            Spacer(Modifier.height(12.dp))
            LanguagePicker(language, vm::setLanguage)
        }
    }
}

@Composable
private fun ServerLaundry(s: ServerUiState, vm: ServerViewModel) {
    var machineId by rememberSaveable { mutableStateOf(0) }
    var selected by remember { mutableStateOf<List<ServerSlot>>(emptyList()) }
    var confirm by remember { mutableStateOf<List<ServerSlot>?>(null) }
    var cancelling by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    var now by remember { mutableStateOf(Instant.now()) }
    LaunchedEffect(Unit) { while (true) { now = Instant.now(); kotlinx.coroutines.delay(1000) } }
    LaunchedEffect(s.error, s.message) {
        val feedback = s.error ?: s.message
        if (feedback != null) {
            snackbar.showSnackbar(feedback)
            vm.consumeFeedback(s.error, s.message)
        }
    }
    LaunchedEffect(s.slotError) { s.slotError?.let { snackbar.showSnackbar(it) } }
    val today = now.atZone(dormZone).toLocalDate()
    val monday = weekStart(s.day)
    LaunchedEffect(today) { if (!isBookableDate(s.day, today)) vm.openLaundry() }
    val locale = if (LocalLanguage.current == "pl") java.util.Locale.forLanguageTag("pl-PL") else java.util.Locale.UK
    val dateFormat = DateTimeFormatter.ofPattern("dd MMM", locale)
    val machines = if (s.machines.isNotEmpty()) s.machines else s.slots.distinctBy { it.machineId }.map { ServerMachine(it.machineId, it.machineName, it.machineNumber, it.working) }
    val chosen = machines.firstOrNull { it.id == machineId } ?: machines.firstOrNull()
    val active = groupServerBookings(s.own).filter { it.endsAt > now }
    val weekCount = weeklySlotCount(s.own, s.day)
    val left = (SERVER_WEEK_LIMIT - weekCount).coerceAtLeast(0)
    LaunchedEffect(monday) { selected = selected.filter { weekStart(it.date) == monday } }
    LaunchedEffect(s.slots, s.stale, s.loading, s.own, now) {
        val checked = mutableListOf<ServerSlot>()
        for (old in selected) {
            val current = if (old.date == s.day && !s.stale && !s.loading)
                s.slots.firstOrNull { it.id == old.id && it.startsAt == old.startsAt && it.endsAt == old.endsAt && it.machineId == old.machineId }
            else old
            if (current != null && weekStart(current.date) == monday && canSelectSlot(current, s.own, checked, now)) checked.add(current)
        }
        if (checked != selected) selected = checked
    }
    Scaffold(topBar = { CompactHeader(tr("Laundry", "Pralnia")) }, snackbarHost = { SnackbarHost(snackbar) }) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(tr("My reservations", "Moje rezerwacje"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            if (active.isEmpty()) Text(tr("No saved reservations", "Brak zapisanych rezerwacji"))
            active.forEach { group ->
                val future = group.slots.filter { it.startsAt > now }
                OutlinedCard(Modifier.fillMaxWidth()) { Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("${group.date.format(dateFormat)} · ${group.timeLabel}", fontWeight = FontWeight.Bold)
                    Text("${group.machineName} · ${group.machineNumber}")
                    if (group.slots.size > 1) Text(tr("${group.slots.size} slots", "${group.slots.size} terminy"), style = MaterialTheme.typography.labelSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = {
                            val intent = Intent(Intent.ACTION_INSERT).setData(CalendarContract.Events.CONTENT_URI)
                                .putExtra(CalendarContract.Events.TITLE, "Laundry · ${group.machineName}")
                                .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, group.startsAt.toEpochMilli())
                                .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, group.endsAt.toEpochMilli())
                            try { context.startActivity(intent) } catch (_: ActivityNotFoundException) {
                                android.widget.Toast.makeText(context, "Calendar unavailable", android.widget.Toast.LENGTH_SHORT).show()
                            } catch (_: SecurityException) {
                                android.widget.Toast.makeText(context, "Calendar unavailable", android.widget.Toast.LENGTH_SHORT).show()
                            }
                        }, modifier = Modifier.weight(1f)) { Text(tr("Calendar", "Kalendarz")) }
                        OutlinedButton(onClick = { cancelling = true; confirm = future }, enabled = !s.busy && !s.loading && future.isNotEmpty(), modifier = Modifier.weight(1f)) {
                            Text(if (future.size < group.slots.size) tr("Cancel remaining", "Anuluj pozostałe") else tr("Cancel", "Anuluj"))
                        }
                    }
                } }
            }
            HorizontalDivider()
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(tr("New reservation", "Nowa rezerwacja"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(tr("Last updated: ", "Ostatnia aktualizacja: ") + (s.updated?.let { DateTimeFormatter.ofPattern("dd MMM HH:mm", locale).withZone(dormZone).format(Instant.ofEpochMilli(it)) } ?: "—"),
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ServerWeekCalendar(
                        selectedDay = s.day, today = today, enabled = !s.busy,
                        residentLimits = true, onSelect = { day ->
                            if (weekStart(day) != monday) selected = emptyList()
                            vm.refresh(day)
                        }
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(tr("Weekly slots", "Terminy tygodniowe"), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        Text("$weekCount / $SERVER_WEEK_LIMIT", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                    }
                    LinearProgressIndicator(progress = { (weekCount.toFloat() / SERVER_WEEK_LIMIT).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                    Text(tr("$left remaining · ${selected.size} selected", "Pozostało: $left · Wybrano: ${selected.size}"), style = MaterialTheme.typography.labelSmall)
                }
            }
            if (s.stale && !s.loading) Text(tr("Availability is not up to date. Select a day or reopen Laundry.", "Dostępność jest nieaktualna. Wybierz dzień lub otwórz ponownie pralnię."), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(tr("Machine", "Pralka"), style = MaterialTheme.typography.titleMedium)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                machines.forEach { m -> FilterChip(selected = chosen?.id == m.id, onClick = { machineId = m.id }, label = { Text(m.number) }, enabled = !s.busy) }
            }
            chosen?.let { Text(it.name); if (!it.working) Text(tr("Out of service", "Nieczynna"), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            val slots = s.slots.filter { it.machineId == chosen?.id && !it.crossesLocalDate }.sortedBy { it.startsAt }
            if (slots.isEmpty() && !s.loading) Text(tr("No available schedule for this machine.", "Brak harmonogramu dla tej pralki."), style = MaterialTheme.typography.bodySmall)
            slots.chunked(2).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { slot ->
                        val picked = selected.any { it.id == slot.id }
                        val mine = s.own.any { it.id == slot.id }
                        val past = slot.startsAt <= now
                        val overlap = s.own.any { slotsOverlap(it, slot) } || selected.any { it.id != slot.id && slotsOverlap(it, slot) }
                        val free = chosen?.working == true && canSelectSlot(slot, s.own, selected, now)
                        val enabled = !s.busy && !s.loading && (picked || (free && !s.stale))
                        val colors = MaterialTheme.colorScheme
                        val light = colors.surface.luminance() > 0.5f
                        val freeColor = if (light) androidx.compose.ui.graphics.Color(0xFFE5F4E8) else androidx.compose.ui.graphics.Color(0xFF254B35)
                        val freeText = if (light) androidx.compose.ui.graphics.Color(0xFF245D35) else androidx.compose.ui.graphics.Color(0xFFB8E8C3)
                        val bg = if (picked) colors.primary else if (enabled) freeColor else colors.surfaceVariant
                        val fg = if (picked) colors.onPrimary else if (enabled) freeText else colors.onSurfaceVariant
                        Card(onClick = { selected = if (picked) selected.filterNot { it.id == slot.id } else selected + slot }, enabled = enabled, modifier = Modifier.weight(1f),
                            colors = CardDefaults.cardColors(containerColor = bg, contentColor = fg, disabledContainerColor = bg, disabledContentColor = fg)) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(slot.timeLabel, fontWeight = FontWeight.Medium)
                                Text(when { picked -> tr("Selected", "Wybrano"); mine -> tr("Your booking", "Twoja rezerwacja"); past -> tr("Past", "Minione"); !slot.working || chosen?.working != true -> tr("Unavailable", "Niedostępne"); slot.booked -> tr("Booked", "Zajęte"); overlap -> tr("Overlap", "Nakładanie"); weekCount + selected.size >= SERVER_WEEK_LIMIT -> tr("Limit reached", "Limit wykorzystany"); s.stale -> tr("Unverified", "Niezweryfikowane"); else -> tr("Free", "Wolne") }, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
            if (selected.isNotEmpty()) {
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(tr("Selected times", "Wybrane terminy"), fontWeight = FontWeight.SemiBold)
                        groupServerBookings(selected).forEach { group ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text("${group.date.format(dateFormat)} · ${group.timeLabel}")
                                    Text(group.machineNumber, style = MaterialTheme.typography.labelSmall)
                                }
                                TextButton(onClick = { selected = selected.filterNot { slot -> group.slots.any { it.id == slot.id } } }, enabled = !s.busy) { Text(tr("Remove", "Usuń")) }
                            }
                        }
                    }
                }
                Button(onClick = { cancelling = false; confirm = selected.toList() }, enabled = !s.busy && !s.loading && !s.stale, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                    Text(tr("Confirm reservation (${selected.size})", "Potwierdź rezerwację (${selected.size})"))
                }
            }
        }
    }
    confirm?.let { requested ->
        CompactDialog(onDismissRequest = { confirm = null }, title = { Text(if (cancelling) tr("Cancel reservation?", "Anulować rezerwację?") else tr("Confirm reservation?", "Potwierdzić rezerwację?")) },
            text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                groupServerBookings(requested).forEach { group -> Text("${group.date.format(dateFormat)} · ${group.timeLabel}\n${group.machineName}") }
                if (requested.size > 1) Text(tr("${requested.size} separate slots", "${requested.size} osobne terminy"), style = MaterialTheme.typography.labelSmall)
            } },
            confirmButton = { TextButton(onClick = {
                if (cancelling) vm.cancel(requested) else { vm.book(requested); selected = emptyList() }
                confirm = null
            }, enabled = !s.busy && !s.loading && (cancelling || !s.stale) && requested.all { it.startsAt > now }) { Text(tr("Confirm", "Potwierdź")) } },
            dismissButton = { TextButton(onClick = { confirm = null }) { Text(tr("Back", "Wstecz")) } })
    }
}
