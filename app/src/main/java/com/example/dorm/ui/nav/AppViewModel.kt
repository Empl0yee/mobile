package com.example.dorm.ui.nav

import android.app.Application
import com.example.dorm.work.SyncScheduler
import com.example.dorm.data.notice.*
import com.example.dorm.data.remote.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.IOException
import com.example.dorm.data.booking.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.delay
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.dorm.data.guide.GuideRepository
import com.example.dorm.data.user.RegStatus
import com.example.dorm.data.user.UserProfile
import com.example.dorm.data.user.UserRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = UserRepository(app)
    private val remote = NetworkConfig.remote
    private val noticeRepo = NoticeRepository(app, remote)
    private val noticeMutex = Mutex()
    private val _notices = MutableStateFlow(NoticeState())
    val notices = _notices.asStateFlow()
    private var noticeJob: Job? = null

    fun refreshNotices(dorm: String) {
        noticeJob?.cancel()
        noticeJob = viewModelScope.launch {
            noticeMutex.withLock {
                _notices.value = if (_notices.value.dorm == dorm) _notices.value.copy(loading = true, error = false) else NoticeState(dorm, loading = true)
                try {
                    _notices.value = noticeRepo.cached(dorm).copy(loading = true)
                    _notices.value = noticeRepo.refresh(dorm)
                } catch (e: CancellationException) {
                    throw e
                }
                catch (_: Exception) {
                    _notices.value = _notices.value.copy(loading = false, error = true)
                }
            }
        }
    }

    fun markNoticeRead(dorm: String, id: String) = viewModelScope.launch {
        noticeMutex.withLock {
            try {
                val updated = noticeRepo.markRead(dorm, id)
                if (_notices.value.dorm == dorm) _notices.value = updated.copy(error = _notices.value.error)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
            }
        }
    }
    private val _registrationError = MutableStateFlow(false)
    val registrationError = _registrationError.asStateFlow()

    suspend fun pollRegistration() {
        _registrationError.value = false
        delay(8000)
        while (true) {
            val p = repo.profile.first()
            if (p.status != RegStatus.PENDING) return
            try {
                val status = remote.registrationStatus(p.room)
                val current = repo.profile.first()
                if (current == p) repo.setStatus(status)
                _registrationError.value = false
                if (status != RegStatus.PENDING) return
                delay(4000)
            } catch (e: CancellationException) {
                throw e
            }
            catch (_: Exception) {
                _registrationError.value = true
                delay(4000)
            }
        }
    }
    private val laundry = BookingRepository(app)
    val slotCache = SlotCache(app)

    fun dismissSyncMessage() = viewModelScope.launch { laundry.dismissSyncMessage() }

    fun syncBookings() = viewModelScope.launch {
        try {
            if (!laundry.syncPending()) SyncScheduler.enqueue(getApplication<Application>())
        }
        catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            SyncScheduler.enqueue(getApplication<Application>())
        }
    }
    private val _bookingError = MutableStateFlow(false)
    val bookingError = _bookingError.asStateFlow()
    private val _bookingSnapshot = MutableStateFlow<BookingSnapshot?>(null)
    val bookingSnapshot = _bookingSnapshot.asStateFlow()
    init {
        viewModelScope.launch {
            laundry.pending.collect {
                if (it.isNotEmpty()) SyncScheduler.enqueue(getApplication<Application>())
            }
        }
        viewModelScope.launch {
            laundry.snapshots.retryWhen { cause, _ ->
                if (cause is CancellationException) throw cause
                _bookingError.value = true
                delay(1500)
                true
            }.collect {
                _bookingSnapshot.value = it
                _bookingError.value = false
            }
        }
    }

    suspend fun reserveBooking(candidate: List<Booking>): BookingResult = changeBooking(candidate, false)

    suspend fun cancelBooking(candidate: List<Booking>): BookingResult = changeBooking(candidate, true)

    private suspend fun changeBooking(candidate: List<Booking>, cancel: Boolean): BookingResult {
        val user = profile.value ?: return BookingResult.INVALID
        if (user.status != RegStatus.APPROVED || user.dorm == null) return BookingResult.INVALID
        return try {
            val result = if (cancel) laundry.cancel(user.dorm, user.room, candidate)
            else laundry.reserve(user.dorm, user.room, candidate)
            if (result == BookingResult.OK || result == BookingResult.PENDING_SYNC) {
                if (result == BookingResult.PENDING_SYNC) SyncScheduler.enqueue(getApplication<Application>())
                // Wait for the committed DataStore snapshot before enabling another action.
                withTimeoutOrNull(2000L) {
                    bookingSnapshot.first { snapshot ->
                        snapshot != null && candidate.all { b ->
                            if (cancel) b !in snapshot.bookings else b in snapshot.bookings
                        } && (result != BookingResult.OK || cancel || candidate.none { it.key in snapshot.pending })
                    }
                }
            }
            result
        } catch (e: CancellationException) {
            throw e
        }
        catch (_: IOException) {
            BookingResult.NETWORK_ERROR
        }
        catch (_: Exception) {
            BookingResult.STORAGE_ERROR
        }
    }
    private val guide = GuideRepository(app)
    private val settings = com.example.dorm.data.settings.LanguageRepository(app)
    val language = settings.language.stateIn(viewModelScope, SharingStarted.Eagerly, "en")

    fun setLanguage(value: String) {
        viewModelScope.launch { settings.setLanguage(value) }
    }
    val profile: StateFlow<UserProfile?> = repo.profile.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val completed = guide.completed.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        emptySet()
    )

    fun chooseDorm(d: String) = viewModelScope.launch {
        guide.reset()
        repo.chooseDorm(d)
    }

    fun submitRegistration(n: String, r: String) = viewModelScope.launch { repo.submitRegistration(n, r) }

    fun setStatus(s: RegStatus) = viewModelScope.launch { repo.setStatus(s) }

    fun toggleStep(id: Int) = viewModelScope.launch { guide.toggle(id) }

    fun resetAll() = viewModelScope.launch {
        DemoSettings.mode.value = "online"
        guide.reset()
        repo.clearAll()
    }
}
