package com.example.dorm.ui.server

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.dorm.data.server.*
import com.example.dorm.ui.common.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.time.LocalDate

private val slotDurationOptions = listOf(1, 2, 3, 4, 6)

private data class AdminData(
    val dorms: List<AdminDorm> = emptyList(), val rooms: List<AdminRoom> = emptyList(),
    val machines: List<AdminMachine> = emptyList(), val users: List<AdminUser> = emptyList(),
    val slots: List<ServerSlot> = emptyList(), val selected: Int = 0, val slotDay: LocalDate? = null
)

private sealed interface AdminEdit {
    data class Dorm(val value: AdminDorm? = null) : AdminEdit
    data class Room(val value: AdminRoom? = null) : AdminEdit
    data class Machine(val value: AdminMachine? = null) : AdminEdit
    data class Role(val user: AdminUser) : AdminEdit
    data class Assignment(val user: AdminUser) : AdminEdit
}
private data class AdminConfirm(val title: String, val detail: String, val action: suspend AdminApi.() -> Unit)


@Composable
private fun roleLabel(role: String): String = when (role) {
    "ROOT_ADMIN" -> tr("Root administrator", "Administrator główny")
    "DORMITORY_ADMIN" -> tr("Dormitory administrator", "Administrator akademika")
    else -> tr("Resident", "Mieszkaniec")
}

@Composable
internal fun AdminRoot(p: ServerProfile, vm: ServerViewModel, language: String) {
    val api = remember(p) { vm.adminClient() }
    if (api == null) {
        Scaffold(topBar = { CompactHeader(tr("Administration", "Administracja")) }) { pad ->
            Column(Modifier.padding(pad).padding(16.dp)) {
                Text(tr("Session unavailable", "Sesja niedostępna"))
                Button(onClick = vm::logout) { Text(tr("Sign out", "Wyloguj")) }
            }
        }
        return
    }
    var tab by rememberSaveable { mutableStateOf("home") }
    val mainTab = if (tab == "slots") "machines" else tab
    var selected by rememberSaveable { mutableStateOf(p.managedDormitoryId ?: 0) }
    var query by rememberSaveable(tab) { mutableStateOf("") }
    var dayString by rememberSaveable { mutableStateOf(LocalDate.now(dormZone).toString()) }
    val day = LocalDate.parse(dayString)
    var revision by remember { mutableIntStateOf(0) }
    var data by remember { mutableStateOf(AdminData()) }
    var loading by remember { mutableStateOf(true) }
    var busy by remember { mutableStateOf(false) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var mutationError by remember { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var edit by remember { mutableStateOf<AdminEdit?>(null) }
    var confirmation by remember { mutableStateOf<AdminConfirm?>(null) }
    var logout by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val success = tr("Changes saved", "Zmiany zapisane")
    val noAssignment = tr("No dormitory is assigned to this administrator.", "Do administratora nie przypisano akademika.")
    val permissionsChanged = tr("Account permissions changed.", "Zmieniono uprawnienia.")

    LaunchedEffect(selected, tab, dayString, revision, api) {
        loading = true
        loadError = null
        try {
            val current = api.profile()
            if (current != p) {
                loadError = permissionsChanged
                vm.restore()
                return@LaunchedEffect
            }
            if (!p.isRoot && p.managedDormitoryId == null) {
                data = AdminData()
                loadError = noAssignment
                return@LaunchedEffect
            }
            val dorms = api.dorms().filter { p.isRoot || it.id == p.managedDormitoryId }
            val target = if (p.isRoot) dorms.firstOrNull { it.id == selected }?.id ?: dorms.firstOrNull()?.id ?: 0
                         else p.managedDormitoryId ?: 0
            if (target != selected) { selected = target; return@LaunchedEffect }
            val rooms = if (target > 0) api.rooms(target) else emptyList()
            val machines = if (target > 0) api.machines(target) else emptyList()
            val users = api.users()
            val fetchedSlots = target > 0 && tab == "slots"
            val slots = if (fetchedSlots) api.slots(target, day) else if (data.selected == target) data.slots else emptyList()
            val slotDay = if (fetchedSlots) day else if (data.selected == target) data.slotDay else null
            data = AdminData(dorms, rooms, machines, users, slots, target, slotDay)
        } catch (e: CancellationException) { throw e }
        catch (e: Exception) {
            if (e is ApiException && e.status == 401) vm.expireAdminSession()
            loadError = friendlyServerError(e, language)
        } finally { loading = false }
    }

    fun mutate(action: suspend AdminApi.() -> Unit) {
        if (busy || loading || loadError != null || data.selected != selected) return
        busy = true
        mutationError = null
        message = null
        scope.launch {
            try {
                api.action()
                edit = null
                confirmation = null
                message = success
                loading = true
                revision++
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) {
                if (e is ApiException && e.status == 401) vm.expireAdminSession()
                mutationError = friendlyServerError(e, language)
                if (e !is ApiException || e.status >= 500) {
                    edit = null
                    confirmation = null
                    loading = true
                    revision++
                }
            } finally { busy = false }
        }
    }
    val canWrite = !busy && !loading && loadError == null && selected == data.selected
    val chosen = data.dorms.firstOrNull { it.id == selected }
    val tabs = listOf("home" to tr("Admin", "Panel"), "rooms" to tr("Rooms", "Pokoje"),
        "machines" to tr("Laundry", "Pralnia"), "users" to tr("Users", "Osoby"))
    val title = when (tab) {
        "rooms" -> tr("Rooms", "Pokoje")
        "machines", "slots" -> tr("Laundry", "Pralnia")
        "users" -> tr("User management", "Użytkownicy")
        else -> tr("Administration", "Administracja")
    }
    fun matches(vararg values: String?) = values.any { it.orEmpty().contains(query.trim(), ignoreCase = true) }
    val listState = key(tab) { rememberLazyListState() }
    BackHandler(tab != "home" && !busy) { tab = "home" }
    Scaffold(
        topBar = {
            CompactHeader(title, if (p.isRoot) tr("Root administrator", "Administrator główny") else p.dormName.ifBlank { roleLabel(p.role) }) {
                HeaderRefresh(enabled = !busy && !loading, refreshing = loading) {
                    mutationError = null
                    message = null
                    loading = true
                    revision++
                }
            }
        },
        bottomBar = {
            NavigationBar {
                tabs.forEach { (id, label) ->
                    NavigationBarItem(selected = mainTab == id, onClick = { if (!busy && mainTab != id) { tab = id; mutationError = null; message = null } },
                        enabled = !busy, icon = { AdminNavGlyph(id) }, label = { Text(label) })
                }
            }
        }
    ) { pad ->
        Column(Modifier.padding(pad).consumeWindowInsets(pad).fillMaxSize()) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)) {
                if (p.isRoot && data.dorms.isNotEmpty()) AdminChoice(tr("Managed dormitory", "Zarządzany akademik"), selected.toString(), data.dorms.map { it.id.toString() to it.name }, !busy && !loading) { selected = it.toInt(); mutationError = null; message = null }
                if (mainTab == "machines") {
                    Spacer(Modifier.height(4.dp))
                    AdminLaundrySwitch(
                        slots = tab == "slots", enabled = !busy,
                        onSelect = { showSlots ->
                            tab = if (showSlots) "slots" else "machines"
                            mutationError = null; message = null
                        }
                    )
                    Spacer(Modifier.height(8.dp))
                }
                if (tab == "rooms" || tab == "users") ResidentField(query, { query = it }, tr("Search", "Szukaj"), !busy)
                if (tab == "home" && p.isRoot) Button(
                    onClick = { mutationError = null; edit = AdminEdit.Dorm() },
                    enabled = canWrite,
                    modifier = Modifier.fillMaxWidth()
                ) { Text(tr("Add dormitory", "Dodaj akademik")) }
                if (tab == "rooms") Button(
                    onClick = { mutationError = null; edit = AdminEdit.Room() },
                    enabled = canWrite && chosen != null,
                    modifier = Modifier.fillMaxWidth()
                ) { Text(tr("Add room", "Dodaj pokój")) }
                if (tab == "machines") Button(
                    onClick = { mutationError = null; edit = AdminEdit.Machine() },
                    enabled = canWrite && chosen != null,
                    modifier = Modifier.fillMaxWidth()
                ) { Text(tr("Add machine", "Dodaj pralkę")) }
                if (tab == "slots") {
                    OutlinedCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(8.dp)) {
                            ServerWeekCalendar(selectedDay = day, today = LocalDate.now(dormZone),
                                enabled = !busy, residentLimits = false, onSelect = { dayString = it.toString() })
                        }
                    }
                }
            }
            LazyColumn(Modifier.weight(1f).fillMaxWidth(),
                state = listState,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        loadError?.let { AdminMessage(it, true) }
                        mutationError?.let { AdminMessage(it, true) }
                        message?.let { AdminMessage(it, false) }
                    if (tab == "home") {
                        OutlinedCard(Modifier.fillMaxWidth()) {
                            Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Avatar(p.name, true)
                                Column(Modifier.weight(1f)) {
                                    Text(p.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(p.email, style = MaterialTheme.typography.bodySmall)
                                    Text(roleLabel(p.role), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                    }
                }
            if (data.selected == selected && loadError == null) when (tab) {
                "home" -> {
                    if (chosen != null) item {
                        OutlinedCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(chosen.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    AdminMetric(tr("Rooms", "Pokoje"), chosen.rooms.toString(), Modifier.weight(1f))
                                    AdminMetric(tr("Machines", "Pralki"), chosen.machines.toString(), Modifier.weight(1f))
                                    AdminMetric(tr("Slot hours", "Godziny"), chosen.duration.toString(), Modifier.weight(1f))
                                }
                                Text(tr("Working machines: ${data.machines.count { it.working }} / ${data.machines.size}", "Czynne pralki: ${data.machines.count { it.working }} / ${data.machines.size}"))
                                AdminActions {
                                    TextButton(onClick = { mutationError = null; edit = AdminEdit.Dorm(chosen) }, enabled = canWrite) { Text(tr("Edit dormitory", "Edytuj akademik")) }
                                    val delete = AdminConfirm(tr("Delete ${chosen.name}?", "Usunąć ${chosen.name}?"), tr("Permanently deletes its rooms, machines and slots. Residents lose their room.", "Trwale usuwa pokoje, pralki i terminy. Mieszkańcy tracą pokój.")) { deleteDorm(chosen.id) }
                                    if (p.isRoot) TextButton(onClick = { mutationError = null; confirmation = delete }, enabled = canWrite) { Text(tr("Delete", "Usuń"), color = MaterialTheme.colorScheme.error) }
                                }
                            }
                        }
                    }
                    if (chosen == null && !loading) item { Text(tr("No dormitories", "Brak akademików")) }
                }
                "rooms" -> {
                    val rows = data.rooms.filter { matches(it.number, it.type, it.residents.joinToString(" ")) }
                    if (rows.isEmpty() && !loading) item { Text(tr("No rooms found", "Nie znaleziono pokoi")) }
                    items(rows, key = { "room:${it.id}" }) { room ->
                        AdminCard(tr("Room ${room.number}", "Pokój ${room.number}"), "${room.type} · ${room.residents.size}/${room.capacity}") {
                            Text(if (room.residents.isEmpty()) tr("Vacant", "Wolny") else room.residents.joinToString(" · "), style = MaterialTheme.typography.bodySmall)
                            AdminActions {
                                TextButton(onClick = { mutationError = null; edit = AdminEdit.Room(room) }, enabled = canWrite) { Text(tr("Edit", "Edytuj")) }
                                val delete = AdminConfirm(tr("Delete room ${room.number}?", "Usunąć pokój ${room.number}?"), tr("Residents assigned to this room will lose their room.", "Przypisani mieszkańcy stracą pokój.")) { deleteRoom(room.id) }
                                TextButton(onClick = { mutationError = null; confirmation = delete }, enabled = canWrite) { Text(tr("Delete", "Usuń"), color = MaterialTheme.colorScheme.error) }
                            }
                        }
                    }
                }
                "machines" -> {
                    val rows = data.machines
                    if (rows.isEmpty() && !loading) item { Text(tr("No machines found", "Nie znaleziono pralek")) }
                    items(rows, key = { "machine:${it.id}" }) { machine ->
                        AdminCard(machine.name, "${machine.number} · ${machine.dormName}") {
                            Text(if (machine.working) tr("Working", "Czynna") else tr("Out of service", "Nieczynna"), style = MaterialTheme.typography.labelSmall, color = if (machine.working) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
                            AdminActions {
                                val next = !machine.working
                                val status = AdminConfirm(tr("Change machine status?", "Zmienić stan pralki?"), if (next) tr("Enable future bookings for this machine.", "Włącz przyszłe rezerwacje tej pralki.") else tr("Disable new bookings. Existing bookings remain.", "Wyłącz nowe rezerwacje. Istniejące pozostaną.")) { machineStatus(machine.id, next) }
                                Switch(checked = machine.working, enabled = canWrite, onCheckedChange = { mutationError = null; confirmation = status })
                                TextButton(onClick = { mutationError = null; edit = AdminEdit.Machine(machine) }, enabled = canWrite) { Text(tr("Edit", "Edytuj")) }
                                val delete = AdminConfirm(tr("Delete ${machine.number}?", "Usunąć ${machine.number}?"), tr("Permanently deletes this machine and its slots, including bookings.", "Trwale usuwa pralkę i jej terminy wraz z rezerwacjami.")) { deleteMachine(machine.id) }
                                TextButton(onClick = { mutationError = null; confirmation = delete }, enabled = canWrite) { Text(tr("Delete", "Usuń"), color = MaterialTheme.colorScheme.error) }
                            }
                        }
                    }
                }
                "users" -> {
                    item { Text(if (p.isRoot) tr("All accounts · search by name, email or role", "Wszystkie konta · szukaj według nazwy, e-maila lub roli") else tr("Residents in your dormitory and accounts without a room", "Mieszkańcy akademika i konta bez pokoju"), style = MaterialTheme.typography.bodySmall) }
                    val rows = data.users.filter { matches(it.name, it.email, it.role, it.room, it.dormName) }
                    if (rows.isEmpty() && !loading) item { Text(tr("No users found", "Nie znaleziono użytkowników")) }
                    items(rows, key = { "user:${it.id}" }) { user ->
                        AdminCard(user.name, user.email) {
                            Text(roleLabel(user.role), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                            Text(if (user.roomId != null) "${user.dormName} · ${tr("Room", "Pokój")} ${user.room}" else tr("No room assigned", "Brak przypisanego pokoju"), style = MaterialTheme.typography.bodySmall)
                            if (user.role == "DORMITORY_ADMIN") Text(tr("Manages: ", "Zarządza: ") + (data.dorms.firstOrNull { it.id == user.managedId }?.name ?: user.managedId?.let { "ID $it" } ?: "—"), style = MaterialTheme.typography.bodySmall)
                            AdminActions {
                                if (p.isRoot || user.role != "ROOT_ADMIN") TextButton(onClick = { mutationError = null; edit = AdminEdit.Assignment(user) }, enabled = canWrite && data.dorms.isNotEmpty()) { Text(tr("Assign room", "Przypisz pokój")) }
                                if (canChangeAdminRole(p.id, p.role, user.id)) TextButton(onClick = { mutationError = null; edit = AdminEdit.Role(user) }, enabled = canWrite) { Text(tr("Change role", "Zmień rolę")) }
                            }
                        }
                    }
                }
                "slots" -> {
                    val rows = if (data.slotDay == day) data.slots.filter { !it.crossesLocalDate } else emptyList()
                    if (data.slotDay == day) item { Text(tr("${rows.count { it.booked }} booked / ${rows.size} slots", "Zajęte: ${rows.count { it.booked }} / ${rows.size} terminów"), style = MaterialTheme.typography.titleMedium) }
                    if (rows.isEmpty() && !loading) item { Text(tr("No slots returned", "Brak terminów")) }
                    items(rows, key = { "slot:${it.id}" }) { slot ->
                        AdminCard("${slot.timeLabel} · ${slot.machineNumber}", slot.machineName) {
                            Text(when { slot.booked -> tr("Booked", "Zajęty"); !slot.working -> tr("Out of service", "Nieczynna"); else -> tr("Free", "Wolny") }, color = if (slot.booked || !slot.working) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
            if (tab == "home") item {
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(tr("Settings", "Ustawienia"), style = MaterialTheme.typography.titleMedium)
                        LanguagePicker(language, vm::setLanguage)
                        OutlinedButton(onClick = { logout = true }, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text(tr("Sign out", "Wyloguj")) }
                    }
                }
            }
            }
        }
    }
    edit?.let { target ->
        key(target) {
            if (target is AdminEdit.Assignment) AssignmentDialog(target.user, p, data.dorms, selected, api, busy, mutationError,
                onExpired = vm::expireAdminSession, onClose = { if (!busy) { edit = null; mutationError = null } },
                onSave = { roomId -> mutate { assignRoom(target.user.id, roomId) } })
            else AdminEditor(target, p, data.dorms, selected, busy, mutationError,
                onClose = { if (!busy) { edit = null; mutationError = null } }, onSave = ::mutate)
        }
    }
    confirmation?.let { c ->
        CompactDialog(onDismissRequest = { if (!busy) { confirmation = null; mutationError = null } },
            title = { Text(c.title) }, text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { Text(c.detail); mutationError?.let { AdminMessage(it, true) } } },
            confirmButton = { TextButton(onClick = { mutate(c.action) }, enabled = canWrite) { Text(tr("Confirm", "Potwierdź"), color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = { confirmation = null; mutationError = null }, enabled = !busy) { Text(tr("Back", "Wstecz")) } })
    }
    if (logout) CompactDialog(onDismissRequest = { logout = false }, title = { Text(tr("Sign out?", "Wylogować?")) },
        text = { Text(tr("Your server data will be preserved.", "Dane na serwerze pozostaną zapisane.")) },
        confirmButton = { TextButton(onClick = { logout = false; vm.logout() }) { Text(tr("Sign out", "Wyloguj")) } },
        dismissButton = { TextButton(onClick = { logout = false }) { Text(tr("Back", "Wstecz")) } })
}

/** Compact pill-style switch; both modes share the Laundry navigation destination. */
@Composable
private fun AdminLaundrySwitch(slots: Boolean, enabled: Boolean, onSelect: (Boolean) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().clip(CircleShape)
            .background(colors.surfaceVariant).selectableGroup().padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        listOf(false to tr("Machines", "Pralki"), true to tr("Slots", "Terminy")).forEach { (value, label) ->
            val selected = slots == value
            Box(
                modifier = Modifier.weight(1f)
                    .clip(CircleShape)
                    .background(if (selected) colors.primary else colors.surfaceVariant)
                    .selectable(
                        selected = selected,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        enabled = enabled,
                        role = Role.Tab,
                        onClick = { if (!selected) onSelect(value) }
                    )
                    .heightIn(min = 40.dp).padding(horizontal = 12.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(label, style = MaterialTheme.typography.labelLarge,
                    color = if (selected) colors.onPrimary else colors.onSurfaceVariant,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium)
            }
        }
    }
}

@Composable
private fun AdminMetric(label: String, value: String, modifier: Modifier) {
    Surface(modifier, shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.surfaceVariant) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun AdminCard(title: String, subtitle: String, content: @Composable ColumnScope.() -> Unit) {
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            content()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminActions(content: @Composable () -> Unit) {
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalArrangement = Arrangement.spacedBy(0.dp)) { content() }
}

@Composable
private fun AdminMessage(message: String, error: Boolean) {
    Surface(shape = MaterialTheme.shapes.small, color = if (error) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer) {
        Text(message, Modifier.fillMaxWidth().padding(12.dp), style = MaterialTheme.typography.bodySmall,
            color = if (error) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdminChoice(label: String, value: String, choices: List<Pair<String, String>>, enabled: Boolean, onSelect: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val active = enabled && choices.isNotEmpty()
    ExposedDropdownMenuBox(expanded = expanded && active, onExpandedChange = { expanded = it && active }, modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(value = choices.firstOrNull { it.first == value }?.second.orEmpty(), onValueChange = {}, readOnly = true,
            enabled = active, singleLine = true, label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded && active) },
            modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled = active).fillMaxWidth(),
            shape = MaterialTheme.shapes.small, colors = residentFieldColors())
        ExposedDropdownMenu(expanded = expanded && active, onDismissRequest = { expanded = false }) {
            choices.forEach { (id, text) -> DropdownMenuItem(text = { Text(text) }, onClick = { onSelect(id); expanded = false }) }
        }
    }
}

@Composable
private fun AdminEditor(edit: AdminEdit, p: ServerProfile, dorms: List<AdminDorm>, selected: Int, busy: Boolean, error: String?,
                        onClose: () -> Unit, onSave: (suspend AdminApi.() -> Unit) -> Unit) {
    val initialName = when (edit) { is AdminEdit.Dorm -> edit.value?.name; is AdminEdit.Machine -> edit.value?.name; else -> null }
    var name by remember { mutableStateOf(initialName.orEmpty()) }
    var number by remember { mutableStateOf(when (edit) { is AdminEdit.Room -> edit.value?.number.orEmpty(); is AdminEdit.Machine -> edit.value?.number.orEmpty(); else -> "" }) }
    var duration by remember { mutableStateOf((if (edit is AdminEdit.Dorm) edit.value?.duration ?: 4 else 4).toString()) }
    var type by remember { mutableStateOf(if (edit is AdminEdit.Room) edit.value?.type ?: "DOUBLE" else "DOUBLE") }
    var role by remember { mutableStateOf(if (edit is AdminEdit.Role) edit.user.role else "USER") }
    var dormId by remember { mutableStateOf(when (edit) { is AdminEdit.Room -> edit.value?.dormId; is AdminEdit.Machine -> edit.value?.dormId; is AdminEdit.Role -> edit.user.managedId; else -> null } ?: selected) }
    val dormChoices = dorms.map { it.id.toString() to it.name }
    val validDorm = dorms.any { it.id == dormId }
    val title = when (edit) { is AdminEdit.Dorm -> tr("Dormitory settings", "Ustawienia akademika"); is AdminEdit.Room -> tr("Room details", "Dane pokoju"); is AdminEdit.Machine -> tr("Machine details", "Dane pralki"); is AdminEdit.Role -> tr("Change role", "Zmień rolę"); else -> "" }
    val valid = when (edit) {
        is AdminEdit.Dorm -> name.isNotBlank() && duration.toIntOrNull() in slotDurationOptions
        is AdminEdit.Room -> number.isNotBlank() && dorms.any { it.id == selected } && (edit.value == null || edit.value.dormId == selected)
        is AdminEdit.Machine -> name.isNotBlank() && number.isNotBlank() && validDorm
        is AdminEdit.Role -> canChangeAdminRole(p.id, p.role, edit.user.id) && (role != "DORMITORY_ADMIN" || validDorm)
        else -> false
    }
    CompactDialog(onDismissRequest = onClose, title = { Text(title) }, text = {
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            when (edit) {
                is AdminEdit.Dorm -> {
                    ResidentField(name, { name = it }, tr("Name", "Nazwa"), !busy)
                    AdminChoice(tr("Slot duration (hours)", "Długość terminu (godziny)"), duration, slotDurationOptions.map { "$it" to "$it h" }, !busy) { duration = it }
                    if (edit.value != null) Text(tr("Duration changes are rejected while future bookings exist.", "Zmiana długości jest niedozwolona przy przyszłych rezerwacjach."), style = MaterialTheme.typography.bodySmall)
                }
                is AdminEdit.Room -> {
                    ResidentField(number, { number = it }, tr("Room number", "Numer pokoju"), !busy)
                    AdminChoice(tr("Room type", "Typ pokoju"), type, listOf("SINGLE" to tr("Single · 1 resident", "Jednoosobowy"), "DOUBLE" to tr("Double · 2 residents", "Dwuosobowy")), !busy) { type = it }
                }
                is AdminEdit.Machine -> {
                    ResidentField(name, { name = it }, tr("Machine name", "Nazwa pralki"), !busy)
                    ResidentField(number, { number = it }, tr("Machine number", "Numer pralki"), !busy)
                    AdminChoice(tr("Dormitory", "Akademik"), dormId.toString(), dormChoices, !busy && p.isRoot) { dormId = it.toInt() }
                }
                is AdminEdit.Role -> {
                    Text(edit.user.email)
                    AdminChoice(tr("Role", "Rola"), role, listOf("USER" to roleLabel("USER"), "DORMITORY_ADMIN" to roleLabel("DORMITORY_ADMIN"), "ROOT_ADMIN" to roleLabel("ROOT_ADMIN")), !busy) { role = it }
                    if (role == "DORMITORY_ADMIN") AdminChoice(tr("Managed dormitory", "Zarządzany akademik"), dormId.toString(), dormChoices, !busy) { dormId = it.toInt() }
                }
                else -> Unit
            }
            error?.let { AdminMessage(it, true) }
        }
    }, confirmButton = { Button(enabled = valid && !busy, onClick = {
        val n = name.trim(); val num = number.trim(); val d = dormId; val t = type; val r = role; val h = duration.toIntOrNull() ?: 4
        onSave {
            when (edit) {
                is AdminEdit.Dorm -> saveDorm(edit.value?.id, n, h)
                is AdminEdit.Room -> saveRoom(edit.value?.id, num, t, selected)
                is AdminEdit.Machine -> saveMachine(edit.value?.id, n, num, d)
                is AdminEdit.Role -> setRole(edit.user.id, r, if (r == "DORMITORY_ADMIN") d else null)
                else -> Unit
            }
        }
    }) { Text(tr("Save", "Zapisz")) } }, dismissButton = { TextButton(onClick = onClose, enabled = !busy) { Text(tr("Cancel", "Anuluj")) } })
}

@Composable
private fun AssignmentDialog(user: AdminUser, p: ServerProfile, dorms: List<AdminDorm>, selected: Int, api: AdminApi,
                             busy: Boolean, error: String?, onExpired: () -> Unit, onClose: () -> Unit, onSave: (Int) -> Unit) {
    val language = LocalLanguage.current
    var dormId by remember { mutableIntStateOf(user.dormId?.takeIf { id -> dorms.any { it.id == id } } ?: selected) }
    var roomId by remember { mutableIntStateOf(0) }
    var search by remember { mutableStateOf("") }
    var rooms by remember { mutableStateOf<List<AdminRoom>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var revision by remember { mutableIntStateOf(0) }
    var loadError by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(dormId, revision) {
        loading = true; loadError = null; roomId = 0; rooms = emptyList()
        try { rooms = api.rooms(dormId) }
        catch (e: CancellationException) { throw e }
        catch (e: Exception) { if (e is ApiException && e.status == 401) onExpired(); loadError = friendlyServerError(e, language) }
        finally { loading = false }
    }
    val filtered = rooms.filter { it.number.contains(search.trim(), true) }
    val available = filtered.filter { it.residents.size < it.capacity || it.id == user.roomId }
    CompactDialog(onDismissRequest = onClose, title = { Text(tr("Assign room", "Przypisz pokój")) }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(user.name, fontWeight = FontWeight.Bold)
            Text(user.email, style = MaterialTheme.typography.bodySmall)
            AdminChoice(tr("Dormitory", "Akademik"), dormId.toString(), dorms.map { it.id.toString() to it.name }, p.isRoot && !busy) { dormId = it.toInt(); search = "" }
            ResidentField(search, { search = it; roomId = 0 }, tr("Search room number", "Szukaj numeru pokoju"), !busy)
            loadError?.let { AdminMessage(it, true); TextButton(onClick = { revision++ }, enabled = !busy) { Text(tr("Retry", "Ponów")) } }
            error?.let { AdminMessage(it, true) }
            if (!loading && available.isEmpty()) Text(tr("No available rooms", "Brak wolnych pokoi"))
            LazyColumn(Modifier.weight(1f, fill = false).fillMaxWidth().heightIn(max = 220.dp)) {
                items(available, key = { it.id }) { room ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = roomId == room.id, onClick = { roomId = room.id }, enabled = !busy && !loading)
                        Text("${room.number} · ${room.residents.size}/${room.capacity}")
                    }
                }
            }
        }
    }, confirmButton = { Button(onClick = { onSave(roomId) }, enabled = !busy && !loading && loadError == null && available.any { it.id == roomId }) { Text(tr("Assign", "Przypisz")) } },
        dismissButton = { TextButton(onClick = onClose, enabled = !busy) { Text(tr("Cancel", "Anuluj")) } })
}
