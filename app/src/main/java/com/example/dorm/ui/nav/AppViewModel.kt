package com.example.dorm.ui.nav

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.dorm.data.Booking
import com.example.dorm.data.DormRepository
import com.example.dorm.data.Notice
import com.example.dorm.data.RegStatus
import com.example.dorm.data.UserProfile
import com.example.dorm.data.remote.DemoSettings
import com.example.dorm.domain.BookingRules
import com.example.dorm.domain.GuideContent
import com.example.dorm.work.SyncScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val ctx: Context = app.applicationContext
    private val repo = DormRepository(ctx)

    val profile: StateFlow<UserProfile?> = repo.profile.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val booking: StateFlow<Booking?> = repo.booking.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val notices: StateFlow<List<Notice>> = repo.notices.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val guide: StateFlow<List<Boolean>> =
        repo.guide.stateIn(viewModelScope, SharingStarted.Eagerly, List(GuideContent.STEPS.size) { false })
    val notif: StateFlow<String> = repo.notif.stateIn(viewModelScope, SharingStarted.Eagerly, "ask")
    val syncMessage: StateFlow<String?> = repo.syncMessage.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val simulateOffline: StateFlow<Boolean> = DemoSettings.offline

    data class SlotsUi(
        val loading: Boolean = true,
        val taken: Set<String> = emptySet(),
        val fromCache: Boolean = false,
        val noData: Boolean = false
    )

    private val _slots = MutableStateFlow(SlotsUi())
    val slots = _slots.asStateFlow()
    private val _dayOffset = MutableStateFlow(0)
    val dayOffset = _dayOffset.asStateFlow()
    private val _message = MutableStateFlow<String?>(null)
    val message = _message.asStateFlow()
    private val _noticesOffline = MutableStateFlow(false)
    val noticesOffline = _noticesOffline.asStateFlow()
    private val _registrationOffline = MutableStateFlow(false)
    val registrationOffline = _registrationOffline.asStateFlow()

    init {
        viewModelScope.launch {
            repo.clearIfPast()
            repo.syncPending()
        }
        viewModelScope.launch {
            DemoSettings.offline.drop(1).collect { off ->
                if (!off) {
                    repo.syncPending()
                    loadSlots()
                }
            }
        }
    }

    private fun dateOf(offset: Int): LocalDate = LocalDate.now().plusDays(offset.toLong())

    fun chooseDorm(d: String) { viewModelScope.launch { repo.chooseDorm(d) } }

    fun register(name: String, room: String, onDone: (Boolean) -> Unit) {
        viewModelScope.launch { onDone(repo.register(name, room)) }
    }

    fun refreshRegistration() {
        viewModelScope.launch { _registrationOffline.value = !repo.refreshRegistration() }
    }

    fun editRegistration() { viewModelScope.launch { repo.setStatus(RegStatus.NONE) } }

    fun selectDay(offset: Int) {
        _dayOffset.value = offset
        loadSlots()
    }

    fun loadSlots() {
        val dorm = profile.value?.dorm ?: return
        val date = dateOf(_dayOffset.value).toString()
        viewModelScope.launch {
            _slots.value = _slots.value.copy(loading = true)
            val r = repo.loadSlots(dorm, date)
            if (date == dateOf(_dayOffset.value).toString()) { // ignore late answers for another day
                _slots.value = SlotsUi(false, r.taken, r.fromCache, noData = r.fromCache && !r.hasCache)
            }
        }
    }

    fun book(time: String) {
        val p = profile.value ?: return
        val dorm = p.dorm ?: return
        val date = dateOf(_dayOffset.value).toString()
        viewModelScope.launch {
            when (repo.book(dorm, date, time, p.room)) {
                DormRepository.BookResult.Booked -> {
                    _message.value = "Booked ${BookingRules.range(time)}."
                    afterBooked()
                }
                DormRepository.BookResult.BookedOffline -> {
                    _message.value = "No connection. Saved on your phone, it will be confirmed when you are online."
                    SyncScheduler.enqueue(ctx)
                    afterBooked()
                }
                DormRepository.BookResult.RoomAlreadyBooked -> {
                    _message.value = "Your room already has a booking. Cancel it first."
                }
                DormRepository.BookResult.SlotTaken -> {
                    _message.value = "That slot was just taken. Please choose another."
                    loadSlots()
                }
            }
        }
    }

    private suspend fun afterBooked() {
        loadSlots()
    }

    fun cancelBooking() {
        viewModelScope.launch {
            if (repo.cancel()) {
                _message.value = "Booking cancelled."
                loadSlots()
            } else {
                _message.value = "You need a connection to cancel a confirmed booking."
            }
        }
    }

    fun dismissSyncMessage() { viewModelScope.launch { repo.dismissSyncMessage() } }

    fun refreshNotices() {
        val dorm = profile.value?.dorm ?: return
        viewModelScope.launch { _noticesOffline.value = !repo.refreshNotices(dorm) }
    }

    fun markNoticesRead() { viewModelScope.launch { repo.markNoticesRead() } }
    fun toggleGuide(i: Int) { viewModelScope.launch { repo.toggleGuide(i) } }

    fun setSimulateOffline(v: Boolean) { DemoSettings.offline.value = v }
    fun consumeMessage() { _message.value = null }

    fun resetAll() {
        viewModelScope.launch {
            repo.resetAll()
        }
    }
}
