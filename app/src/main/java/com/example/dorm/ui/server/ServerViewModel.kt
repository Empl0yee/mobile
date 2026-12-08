package com.example.dorm.ui.server

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.dorm.data.server.*
import com.example.dorm.data.settings.LanguageRepository
import com.example.dorm.ui.guide.GUIDE_STEP_COUNT
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Instant
import java.time.LocalDate

class ServerViewModel(app: Application) : AndroidViewModel(app) {
    private val api = ServerApi()
    private val store = ServerStore(app)
    private val settings = LanguageRepository(app)
    val language = settings.language.stateIn(viewModelScope, SharingStarted.Eagerly, "en")
    fun setLanguage(value: String) { viewModelScope.launch { settings.setLanguage(value) } }

    private val _state = MutableStateFlow(ServerUiState())
    val state = _state.asStateFlow()
    private var token: String? = null
    private val refreshMutex = Mutex()
    private var refreshJob: Job? = null
    private var operation: Job? = null

    init {
        restore()
    }

    fun restore() {
        if (operation?.isActive == true) return
        operation = viewModelScope.launch {
            _state.value = _state.value.copy(busy = true, error = null)
            try {
                token = withContext(Dispatchers.IO) { store.token() }
                val t = token
                if (t != null) enter(t) else _state.value = ServerUiState(booting = false)
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) {
                if (e is ApiException && e.status in listOf(401, 403)) clearSession()
                _state.value = ServerUiState(booting = false, error = errorText(e))
            }
        }
    }

    private suspend fun enter(t: String) {
        val p = api.profile(t)
        val own = withContext(Dispatchers.IO) {
            store.saveToken(t)
            if (p.isAdmin) emptyList() else store.own(p)
        }
        token = t
        _state.value = ServerUiState(booting = false, profile = p, own = own, guide = if (p.isAdmin) emptySet() else store.guide(p))
    }

    internal fun adminClient(): AdminApi? {
        val actor = _state.value.profile ?: return null
        if (!actor.isAdmin) return null
        return token?.let { AdminApi(api, it, actor) }
    }

    internal fun expireAdminSession() {
        if (operation?.isActive == true) return
        refreshJob?.cancel()
        operation = viewModelScope.launch {
            clearSession()
            _state.value = ServerUiState(booting = false, error = message("Your session has expired. Sign in again.", "Sesja wygasła. Zaloguj się ponownie."))
        }
    }

    private fun message(en: String, pl: String) = if (language.value == "pl") pl else en
    private fun errorText(e: Exception, signIn: Boolean = false) = friendlyServerError(e, language.value, signIn)

    fun consumeFeedback(error: String?, message: String?) {
        val current = _state.value
        if (current.error == error && current.message == message) {
            _state.value = current.copy(error = null, message = null)
        }
    }

    fun openLaundry() {
        val today = LocalDate.now(dormZone)
        val day = _state.value.day
        refresh(if (isBookableDate(day, today)) day else today)
    }

    fun loadDorms() {
        if (_state.value.busy || operation?.isActive == true) return
        operation = viewModelScope.launch {
            _state.value = _state.value.copy(busy = true, error = null)
            try { _state.value = _state.value.copy(dorms = api.dormitories()) }
            catch (e: CancellationException) { throw e }
            catch (e: Exception) { _state.value = _state.value.copy(error = errorText(e)) }
            finally { _state.value = _state.value.copy(busy = false) }
        }
    }

    fun authenticate(email: String, password: String, name: String? = null, dormId: Int? = null, room: String? = null) {
        if (operation?.isActive == true) return
        operation = viewModelScope.launch {
            _state.value = _state.value.copy(busy = true, error = null)
            try {
                val t = if (name == null) api.login(email, password)
                else api.register(email, password, name, requireNotNull(dormId), requireNotNull(room))
                enter(t)
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { _state.value = _state.value.copy(error = errorText(e, signIn = name == null)) }
            finally { _state.value = _state.value.copy(busy = false) }
        }
    }

    private suspend fun clearSession() {
        token = null
        withContext(Dispatchers.IO) { store.clearToken() }
    }

    fun logout() {
        if (_state.value.busy) return
        refreshJob?.cancel()
        operation = viewModelScope.launch {
            clearSession()
            _state.value = ServerUiState(booting = false)
        }
    }

    fun toggleGuide(id: Int) {
        val p = _state.value.profile ?: return
        if (id !in 1..GUIDE_STEP_COUNT) return
        val old = _state.value.guide
        val updated = if (id in old) old - id else old + id
        store.saveGuide(p, updated)
        _state.value = _state.value.copy(guide = updated)
    }

    fun refresh(day: LocalDate = _state.value.day) {
        val p = _state.value.profile ?: return
        if (p.isAdmin || _state.value.busy || !isBookableDate(day, LocalDate.now(dormZone))) return
        refreshJob?.cancel()
        _state.value = _state.value.copy(day = day, slots = emptyList(), loading = true, stale = true, slotError = null, updated = null)
        refreshJob = viewModelScope.launch {
            refreshMutex.withLock {
                try {
                    val cached = withContext(Dispatchers.IO) { store.cache(p, day) }
                    if (_state.value.profile != p || _state.value.day != day) return@withLock
                    _state.value = _state.value.copy(slots = cached?.first.orEmpty(), updated = cached?.second,
                        loading = true, stale = true, slotError = null)
                    val machines = api.machines(p.dormId)
                    val slots = api.slots(p.dormId, day)
                    val old = _state.value.own
                    val own = old.filter { slot -> slot.date != day || slots.any { it.id == slot.id && it.booked } }
                    if (_state.value.profile != p || _state.value.day != day) return@withLock
                    _state.value = _state.value.copy(own = own)
                    withContext(Dispatchers.IO) { store.saveCache(p, day, slots); store.saveOwn(p, own) }
                    if (_state.value.profile == p && _state.value.day == day) _state.value = _state.value.copy(
                        machines = machines, slots = slots, updated = System.currentTimeMillis(), loading = false, stale = false)
                } catch (e: CancellationException) { throw e }
                catch (e: Exception) {
                    if (_state.value.profile == p && _state.value.day == day) _state.value = _state.value.copy(loading = false, stale = true, slotError = errorText(e))
                }
            }
        }
    }

    fun book(slots: List<ServerSlot>) = change(slots, false)
    fun cancel(slots: List<ServerSlot>) = change(slots, true)

    private fun change(requested: List<ServerSlot>, cancel: Boolean) {
        val s = _state.value
        val p = s.profile ?: return
        val t = token ?: return
        if (p.isAdmin || s.busy || s.loading || operation?.isActive == true) return
        val slots = requested.distinctBy { it.id }.sortedBy { it.startsAt }
        if (slots.isEmpty()) return
        if (cancel && slots.any { candidate -> s.own.none { it.id == candidate.id } || candidate.startsAt <= Instant.now() }) return
        if (!cancel) {
            val checked = mutableListOf<ServerSlot>()
            for (slot in slots) {
                if (!canSelectSlot(slot, s.own, checked, Instant.now())) {
                    _state.value = s.copy(error = message("Check your weekly limit and selected times.", "Sprawdź limit tygodniowy i wybrane terminy."), message = null)
                    return
                }
                checked.add(slot)
            }
            if (s.stale || slots.size > SERVER_WEEK_LIMIT) return
        }
        refreshJob?.cancel()
        _state.value = s.copy(busy = true, error = null, message = null)
        operation = viewModelScope.launch {
            var completed = 0
            var sendingMutation = false
            var failure: String? = null
            try {
                if (!cancel) {
                    val live = slots.map { it.date }.distinct().flatMap { api.slots(p.dormId, it) }.associateBy { it.id }
                    if (slots.any { old -> live[old.id]?.let { it.booked || !it.working || it.startsAt != old.startsAt || it.endsAt != old.endsAt || it.machineId != old.machineId } != false }) {
                        throw ApiException(409, "Slot is already booked or no longer available")
                    }
                }
                for (slot in slots) {
                    if (slot.startsAt <= Instant.now()) throw ApiException(400, "Slot is in the past")
                    sendingMutation = true
                    val next = if (cancel) {
                        api.cancel(slot.id, t)
                        _state.value.own.filterNot { it.id == slot.id }
                    } else {
                        val confirmed = api.book(slot.id, t, p.id)
                        (_state.value.own + confirmed).distinctBy { it.id }
                    }
                    _state.value = _state.value.copy(own = next)
                    completed++
                    withContext(Dispatchers.IO) { store.saveOwn(p, next) }
                    sendingMutation = false
                }
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) {
                if (e is ApiException && e.status == 401) {
                    clearSession()
                    _state.value = ServerUiState(booting = false, error = message("Your session has expired. Sign in again.", "Sesja wygasła. Zaloguj się ponownie."))
                    return@launch
                }
                failure = if (sendingMutation && (e !is ApiException || e.status >= 500))
                    message("The last change could not be confirmed. Check availability before trying again.", "Nie udało się potwierdzić ostatniej zmiany. Sprawdź dostępność przed ponowną próbą.")
                else errorText(e)
            } finally {
                _state.value = _state.value.copy(busy = false)
            }
            val feedback = if (failure == null) {
                if (cancel) message("Reservation cancelled.", "Anulowano rezerwację.")
                else message("Reservation confirmed.", "Potwierdzono rezerwację.")
            } else if (completed > 0) {
                message("$completed of ${slots.size} slots changed. ", "Zmieniono $completed z ${slots.size} terminów. ") + failure
            } else failure
            _state.value = _state.value.copy(error = if (failure != null) feedback else null, message = if (failure == null) feedback else null)
            openLaundry()
        }
    }

}

data class ServerUiState(
    val booting: Boolean = true,
    val profile: ServerProfile? = null,
    val dorms: List<ServerDorm> = emptyList(),
    val machines: List<ServerMachine> = emptyList(),
    val own: List<ServerSlot> = emptyList(),
    val guide: Set<Int> = emptySet(),
    val day: LocalDate = LocalDate.now(dormZone),
    val slots: List<ServerSlot> = emptyList(),
    val loading: Boolean = false,
    val stale: Boolean = true,
    val updated: Long? = null,
    val busy: Boolean = false,
    val error: String? = null,
    val slotError: String? = null,
    val message: String? = null
)
