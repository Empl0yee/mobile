package com.example.dorm.ui.nav

import com.example.dorm.data.RegStatus
import com.example.dorm.data.UserProfile

object Routes {
    const val DORM = "dorm"
    const val SIGNUP = "signup"
    const val WAITING = "waiting"
    const val HOME = "home"
    const val PROFILE = "profile"
    const val LAUNDRY = "laundry"
    const val NOTICES = "notices"
    const val GUIDE = "guide"
}

fun startRoute(p: UserProfile): String = when {
    p.dorm == null -> Routes.DORM
    p.status == RegStatus.APPROVED -> Routes.HOME
    p.status == RegStatus.PENDING || p.status == RegStatus.REJECTED -> Routes.WAITING
    else -> Routes.SIGNUP
}
