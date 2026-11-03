package com.example.dorm.ui.nav

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.dorm.data.user.RegStatus
import com.example.dorm.data.user.UserProfile
import com.example.dorm.data.user.UserRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = UserRepository(app)

    val profile: StateFlow<UserProfile?> =
        repo.profile.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun chooseDorm(d: String) = viewModelScope.launch { repo.chooseDorm(d) }
    fun submitRegistration(n: String, r: String) =
        viewModelScope.launch { repo.submitRegistration(n, r) }
    fun setStatus(s: RegStatus) = viewModelScope.launch { repo.setStatus(s) }
    fun resetAll() = viewModelScope.launch { repo.clearAll() }
}