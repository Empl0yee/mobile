package com.example.dorm

import com.example.dorm.data.RegStatus
import com.example.dorm.data.UserProfile
import com.example.dorm.domain.Validation
import com.example.dorm.ui.nav.Routes
import com.example.dorm.ui.nav.startRoute
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CoreLogicTest {
    @Test fun roomAcceptsDigitsWithOptionalLetter() {
        assertTrue(Validation.validRoom("214"))
        assertTrue(Validation.validRoom("214a"))
    }

    @Test fun roomAndNameRejectBadInput() {
        assertFalse(Validation.validRoom(""))
        assertFalse(Validation.validRoom("2 1#"))
        assertFalse(Validation.validName("A"))
    }

    @Test fun startRouteFollowsRegistrationState() {
        fun p(d: String?, s: RegStatus) = UserProfile(d, "Test", "214", s)
        assertEquals(Routes.DORM, startRoute(p(null, RegStatus.NONE)))
        assertEquals(Routes.SIGNUP, startRoute(p("8", RegStatus.NONE)))
        assertEquals(Routes.WAITING, startRoute(p("8", RegStatus.PENDING)))
        assertEquals(Routes.WAITING, startRoute(p("8", RegStatus.REJECTED)))
        assertEquals(Routes.HOME, startRoute(p("8", RegStatus.APPROVED)))
    }
}
