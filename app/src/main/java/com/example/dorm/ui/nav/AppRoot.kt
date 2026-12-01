package com.example.dorm.ui.nav

import androidx.compose.foundation.layout.*
import com.example.dorm.ui.notices.NoticesScreen
import com.example.dorm.ui.notices.NoticeDetailsScreen
import android.net.Uri
import com.example.dorm.data.notice.NoticeState
import com.example.dorm.data.remote.DemoSettings
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import com.example.dorm.ui.common.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.*
import kotlinx.coroutines.launch
import com.example.dorm.data.user.RegStatus
import com.example.dorm.data.user.UserProfile
import com.example.dorm.ui.dorm.DormScreen
import com.example.dorm.ui.laundry.LaundryScreen
import com.example.dorm.ui.guide.GuideScreen
import com.example.dorm.ui.home.HomeScreen
import com.example.dorm.ui.profile.ProfileScreen
import com.example.dorm.ui.signup.SignUpScreen
import com.example.dorm.ui.waiting.WaitingScreen

@Composable
fun AppRoot(vm: AppViewModel = viewModel()) {
    val profile by vm.profile.collectAsStateWithLifecycle()
    val language by vm.language.collectAsStateWithLifecycle()
    val current = profile
    if (current == null) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
    else {
        val start = remember { startRoute(current) }
        CompositionLocalProvider(LocalLanguage provides language) {
            AppNavHost(vm, current, start, language)
        }
    }
}

@Composable
private fun AppNavHost(
    vm: AppViewModel,
    profile: UserProfile,
    start: String,
    language: String
) {
    val nav = rememberNavController()
    val scope = rememberCoroutineScope()
    val completed by vm.completed.collectAsStateWithLifecycle()
    val bookingSnapshot by vm.bookingSnapshot.collectAsStateWithLifecycle()
    val bookings = bookingSnapshot?.bookings
    val notices by vm.notices.collectAsStateWithLifecycle()
    val registrationError by vm.registrationError.collectAsStateWithLifecycle()
    val mode by DemoSettings.mode.collectAsStateWithLifecycle()
    val dorm = profile.dorm.orEmpty()
    val currentNotices = if (notices.dorm == dorm) notices else NoticeState(dorm, loading = true)
    LaunchedEffect(dorm, profile.status, mode) {
        if (profile.status == RegStatus.APPROVED) vm.refreshNotices(dorm)
    }
    val pending = bookingSnapshot?.pending.orEmpty()
    val rejectedCount = bookingSnapshot?.rejectedCount ?: 0
    LaunchedEffect(mode) {
        if (mode == "online" || mode == "empty") vm.syncBookings()
    }
    val bookingError by vm.bookingError.collectAsStateWithLifecycle()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    LaunchedEffect(route) {
        if (route == Routes.NOTICES && profile.status == RegStatus.APPROVED) vm.refreshNotices(dorm)
    }
    val tabs = listOf(
        Triple(Routes.HOME, tr("Home", "Start"), "⌂"),
        Triple(Routes.LAUNDRY, tr("Laundry", "Pralnia"), "▣"),
        Triple(
            Routes.NOTICES,
            tr("Notices", "Ogłoszenia"),
            "!"
        ),
        Triple(Routes.PROFILE, tr("Profile", "Profil"), "●")
    )
    fun clearTo(target: String) {
        nav.navigate(target) {
            popUpTo(nav.graph.id) { inclusive = true }
            launchSingleTop = true
        }
    }
    fun tab(target: String) {
        if (route != target) nav.navigate(target) {
            popUpTo(Routes.HOME) { inclusive = false }
            launchSingleTop = true
        }
    }
    fun back() {
        if (!nav.popBackStack()) clearTo(Routes.HOME)
    }
    Scaffold(
        bottomBar = {
            if (profile.status == RegStatus.APPROVED && route in tabs.map { it.first }) NavigationBar {
                tabs.forEach { (target, label, symbol) ->
                    NavigationBarItem(
                        selected = route == target,
                        onClick = { tab(target) },
                        icon = {
                            if (target == Routes.NOTICES) {
                                val unread = currentNotices.items.count { !it.read }
                                BadgedBox(
                                    badge = {
                                        if (unread > 0) Badge {
                                            Text(if (unread > 99) "99+" else unread.toString())
                                        }
                                    }
                                ) {
                                    NavGlyph(target)
                                }
                            } else NavGlyph(target)
                        },
                        label = { Text(label) }
                    )
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = start,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding),

            enterTransition = {
                fadeIn(animationSpec = tween(280))
            },

            exitTransition = {
                fadeOut(animationSpec = tween(200))
            },

            popEnterTransition = {
                fadeIn(animationSpec = tween(280))
            },

            popExitTransition = {
                fadeOut(animationSpec = tween(200))
            },

            sizeTransform = {
                null
            }
        ) {
            composable(Routes.DORM) {
                DormScreen(
                    onPick = { d ->
                        scope.launch {
                            vm.chooseDorm(d).join()
                            nav.navigate(Routes.SIGNUP)
                        }
                    },
                    language = language,
                    onLanguage = vm::setLanguage
                )
            }
            composable(Routes.SIGNUP) {
                SignUpScreen(
                    dorm = profile.dorm ?: "",
                    onSubmit = { n, r ->
                        scope.launch {
                            vm.submitRegistration(n, r).join()
                            clearTo(Routes.WAITING)
                        }
                    },
                    onBack = {
                        scope.launch {
                            vm.resetAll().join()
                            clearTo(Routes.DORM)
                        }
                    },
                    initialName = profile.name,
                    initialRoom = profile.room
                )
            }
            composable(Routes.WAITING) {
                LaunchedEffect(profile.status) {
                    if (profile.status == RegStatus.APPROVED) clearTo(Routes.HOME)
                }
                LaunchedEffect(profile.status, profile.dorm, profile.room) {
                    if (profile.status == RegStatus.PENDING) vm.pollRegistration()
                }
                WaitingScreen(
                    dorm = profile.dorm ?: "",
                    rejected = profile.status == RegStatus.REJECTED,
                    onEdit = {
                        vm.setStatus(RegStatus.NONE)
                        clearTo(Routes.SIGNUP)
                    },
                    onSimulateApproval = {},
                    networkError = registrationError,
                    onBack = {
                        scope.launch {
                            vm.resetAll().join()
                            clearTo(Routes.DORM)
                        }
                    }
                )
            }
            composable(Routes.HOME) {
                HomeScreen(
                    profile,
                    { tab(Routes.PROFILE) },
                    { tab(Routes.LAUNDRY) },
                    { tab(Routes.NOTICES) },
                    {
                        nav.navigate(Routes.GUIDE) { launchSingleTop = true }
                    },
                    completed,
                    bookings,
                    bookingError,
                    currentNotices,
                    { vm.refreshNotices(dorm) },
                    pending,
                    rejectedCount,
                    { vm.dismissSyncMessage() },
                    onOpenNotice = { id ->
                        tab(Routes.NOTICES)
                        nav.navigate("notice_details/${Uri.encode(id)}") { launchSingleTop = true }
                    }
                )
            }
            composable(Routes.PROFILE) {
                ProfileScreen(
                    profile,
                    {
                        scope.launch {
                            vm.resetAll().join()
                            clearTo(Routes.DORM)
                        }
                    },
                    language,
                    vm::setLanguage,
                    completed,
                    {
                        nav.navigate(Routes.GUIDE) { launchSingleTop = true }
                    }
                )
            }
            composable(Routes.GUIDE) {
                GuideScreen(
                    profile.dorm.orEmpty(),
                    completed,
                    { vm.toggleStep(it) },
                    { tab(Routes.LAUNDRY) },
                    { back() }
                )
            }
            composable(Routes.LAUNDRY) {
                LaundryScreen(
                    profile,
                    bookings,
                    bookingError,
                    vm::reserveBooking,
                    vm::cancelBooking,
                    { back() },
                    vm.slotCache,
                    pending,
                    rejectedCount,
                    { vm.dismissSyncMessage() },
                    { vm.syncBookings() }
                )
            }
            composable(Routes.NOTICES) {
                NoticesScreen(
                    currentNotices,
                    { vm.refreshNotices(dorm) },
                    { id ->
                        nav.navigate("notice_details/${Uri.encode(id)}") { launchSingleTop = true }
                    }
                )
            }
            composable("notice_details/{noticeId}") { detailEntry ->
                val id = detailEntry.arguments?.getString("noticeId").orEmpty()
                val notice = currentNotices.items.firstOrNull { it.id == id }
                LaunchedEffect(dorm, id, notice?.read) {
                    if (notice != null && !notice.read) vm.markNoticeRead(dorm, id)
                }
                NoticeDetailsScreen(
                    notice,
                    currentNotices,
                    { vm.refreshNotices(dorm) },
                    { back() }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ModulePlaceholder(
    title: String,
    description: String,
    onBack: () -> Unit
) {
    Scaffold(topBar = { CompactHeader(title, onBack = onBack) }) { pad ->
        Column(Modifier.padding(pad).padding(20.dp)) {
            Text(description)
        }
    }
}
