package com.example.dorm.ui.nav

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.dorm.data.RegStatus
import com.example.dorm.data.UserProfile
import com.example.dorm.ui.dorm.DormScreen
import com.example.dorm.ui.guide.GuideScreen
import com.example.dorm.ui.home.HomeScreen
import com.example.dorm.ui.home.ProfileScreen
import com.example.dorm.ui.laundry.LaundryScreen
import com.example.dorm.ui.notices.NoticesScreen
import com.example.dorm.ui.signup.SignUpScreen
import com.example.dorm.ui.waiting.WaitingScreen
import kotlinx.coroutines.delay

private val EMPTY_PROFILE = UserProfile(null, "", "", RegStatus.NONE)

private fun NavHostController.resetTo(route: String) {
    navigate(route) { popUpTo(graph.id) { inclusive = true } }
}

@Composable
fun AppRoot(vm: AppViewModel = viewModel()) {
    val profile by vm.profile.collectAsStateWithLifecycle()
    val current = profile
    if (current == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
    } else {
        val start = remember { startRoute(current) }
        AppNavHost(vm, start)
    }
}

@Composable
private fun profileOf(vm: AppViewModel): UserProfile {
    val p by vm.profile.collectAsStateWithLifecycle()
    return p ?: EMPTY_PROFILE
}

@Composable
private fun AppNavHost(vm: AppViewModel, start: String) {
    val nav = rememberNavController()

    NavHost(navController = nav, startDestination = start) {

        composable(Routes.DORM) {
            DormScreen(onPick = { d ->
                vm.chooseDorm(d)
                nav.navigate(Routes.SIGNUP)
            })
        }

        composable(Routes.SIGNUP) {
            val profile = profileOf(vm)
            var busy by remember { mutableStateOf(false) }
            var error by remember { mutableStateOf<String?>(null) }
            SignUpScreen(
                dorm = profile.dorm ?: "",
                busy = busy,
                error = error,
                onSubmit = { name, room ->
                    busy = true
                    error = null
                    vm.register(name, room) { ok ->
                        busy = false
                        if (ok) {
                            nav.resetTo(Routes.WAITING)
                        } else {
                            error = "No connection. Check your internet and try again."
                        }
                    }
                }
            )
        }

        composable(Routes.WAITING) {
            val profile = profileOf(vm)
            val offline by vm.registrationOffline.collectAsStateWithLifecycle()
            LaunchedEffect(Unit) {
                while (true) {
                    vm.refreshRegistration()
                    delay(4000)
                }
            }
            LaunchedEffect(profile.status) {
                if (profile.status == RegStatus.APPROVED) nav.resetTo(Routes.HOME)
            }
            WaitingScreen(
                dorm = profile.dorm ?: "",
                rejected = profile.status == RegStatus.REJECTED,
                offline = offline,
                onRefresh = { vm.refreshRegistration() },
                onEdit = {
                    vm.editRegistration()
                    nav.resetTo(Routes.SIGNUP)
                }
            )
        }

        composable(Routes.HOME) {
            val profile = profileOf(vm)
            val booking by vm.booking.collectAsStateWithLifecycle()
            val notices by vm.notices.collectAsStateWithLifecycle()
            val guide by vm.guide.collectAsStateWithLifecycle()
            val syncMessage by vm.syncMessage.collectAsStateWithLifecycle()
            val message by vm.message.collectAsStateWithLifecycle()
            LaunchedEffect(Unit) { vm.refreshNotices() }
            HomeScreen(
                profile = profile,
                booking = booking,
                unread = notices.count { !it.read },
                guideDone = guide.count { it },
                guideTotal = guide.size,
                syncMessage = syncMessage,
                message = message,
                onMessageShown = { vm.consumeMessage() },
                onProfile = { nav.navigate(Routes.PROFILE) },
                onLaundry = { nav.navigate(Routes.LAUNDRY) },
                onNotices = { nav.navigate(Routes.NOTICES) },
                onGuide = { nav.navigate(Routes.GUIDE) },
                onCancel = { vm.cancelBooking() },
                onDismissSync = { vm.dismissSyncMessage() }
            )
        }

        composable(Routes.LAUNDRY) {
            val profile = profileOf(vm)
            val booking by vm.booking.collectAsStateWithLifecycle()
            val slots by vm.slots.collectAsStateWithLifecycle()
            val day by vm.dayOffset.collectAsStateWithLifecycle()
            val message by vm.message.collectAsStateWithLifecycle()
            LaunchedEffect(Unit) { vm.loadSlots() }
            LaundryScreen(
                profile = profile,
                booking = booking,
                slots = slots,
                dayOffset = day,
                message = message,
                onSelectDay = { vm.selectDay(it) },
                onBook = { vm.book(it) },
                onMessageShown = { vm.consumeMessage() },
                onBack = { nav.popBackStack() }
            )
        }

        composable(Routes.NOTICES) {
            val notices by vm.notices.collectAsStateWithLifecycle()
            val offline by vm.noticesOffline.collectAsStateWithLifecycle()
            LaunchedEffect(Unit) { vm.refreshNotices() }
            DisposableEffect(Unit) { onDispose { vm.markNoticesRead() } }
            NoticesScreen(notices = notices, offline = offline, onBack = { nav.popBackStack() })
        }

        composable(Routes.GUIDE) {
            val guide by vm.guide.collectAsStateWithLifecycle()
            GuideScreen(checked = guide, onToggle = { vm.toggleGuide(it) }, onBack = { nav.popBackStack() })
        }

        composable(Routes.PROFILE) {
            val profile = profileOf(vm)
            val offline by vm.simulateOffline.collectAsStateWithLifecycle()
            ProfileScreen(
                profile = profile,
                simulateOffline = offline,
                onBack = { nav.popBackStack() },
                onChangeDorm = {
                    vm.resetAll()
                    nav.resetTo(Routes.DORM)
                },
                onToggleOffline = { vm.setSimulateOffline(it) }
            )
        }
    }
}