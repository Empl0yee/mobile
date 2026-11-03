package com.example.dorm.ui.nav

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.dorm.data.user.RegStatus
import com.example.dorm.data.user.UserProfile
import com.example.dorm.ui.dorm.DormScreen
import com.example.dorm.ui.home.HomeScreen
import com.example.dorm.ui.home.ProfileScreen
import com.example.dorm.ui.signup.SignUpScreen
import com.example.dorm.ui.waiting.WaitingScreen

@Composable
fun AppRoot(vm: AppViewModel = viewModel()) {
    val profile by vm.profile.collectAsStateWithLifecycle()
    val current = profile
    if (current == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
    } else {
        val start = remember { startRoute(current) } // decided once, at launch
        AppNavHost(vm, current, start)
    }
}

@Composable
private fun AppNavHost(vm: AppViewModel, profile: UserProfile, start: String) {
    val nav = androidx.navigation.compose.rememberNavController()
    NavHost(navController = nav, startDestination = start) {

        composable(Routes.DORM) {
            DormScreen(onPick = { d ->
                vm.chooseDorm(d)
                nav.navigate(Routes.SIGNUP)
            })
        }

        composable(Routes.SIGNUP) {
            SignUpScreen(dorm = profile.dorm ?: "", onSubmit = { name, room ->
                vm.submitRegistration(name, room)
                nav.navigate(Routes.WAITING) { popUpTo(nav.graph.id) { inclusive = true } }
            })
        }

        composable(Routes.WAITING) {
            LaunchedEffect(profile.status) {
                if (profile.status == RegStatus.APPROVED) {
                    nav.navigate(Routes.HOME) { popUpTo(nav.graph.id) { inclusive = true } }
                }
            }
            WaitingScreen(
                dorm = profile.dorm ?: "",
                rejected = profile.status == RegStatus.REJECTED,
                onEdit = {
                    vm.setStatus(RegStatus.NONE)
                    nav.navigate(Routes.SIGNUP) { popUpTo(nav.graph.id) { inclusive = true } }
                },
                // DEBUG ONLY until Person B's server exists
                onSimulateApproval = { vm.setStatus(RegStatus.APPROVED) }
            )
        }

        composable(Routes.HOME) {
            HomeScreen(
                profile = profile,
                onProfile = { nav.navigate(Routes.PROFILE) },
                onLaundry = { /* Frontend 2: nav.navigate(Routes.LAUNDRY) */ },
                onNotices = { /* Frontend 2 */ },
                onGuide = { /* Frontend 2 */ }
            )
        }

        composable(Routes.PROFILE) {
            ProfileScreen(
                profile = profile,
                onBack = { nav.popBackStack() },
                onChangeDorm = {
                    vm.resetAll()
                    nav.navigate(Routes.DORM) { popUpTo(nav.graph.id) { inclusive = true } }
                }
            )
        }
    }
}