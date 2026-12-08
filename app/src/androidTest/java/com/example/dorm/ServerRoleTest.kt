package com.example.dorm

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.dorm.data.server.ApiException
import com.example.dorm.data.server.parseProfile
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ServerRoleTest {
    private fun profile(role: String) = JSONObject().put("id", 42).put("email", "test@example.com")
        .put("name", "Test Account").put("role", role).put("room", JSONObject.NULL)
        .put("managedDormitoryId", JSONObject.NULL).put("managedDormitory", JSONObject.NULL)

    @Test fun rootDoesNotRequireRoom() {
        val p = parseProfile(profile("ROOT_ADMIN"))
        assertTrue(p.isAdmin); assertTrue(p.isRoot); assertEquals(0, p.dormId)
        assertNull(p.managedDormitoryId)
    }

    @Test fun dormAdminUsesManagedDormitoryNotResidentRoom() {
        val p = parseProfile(profile("DORMITORY_ADMIN").put("managedDormitoryId", 6)
            .put("managedDormitory", JSONObject().put("id", 6).put("name", "VI DS")))
        assertTrue(p.isAdmin); assertFalse(p.isRoot); assertEquals(6, p.dormId); assertEquals("VI DS", p.dormName)
    }

    @Test fun unassignedAdminCanSignInAndSeeAssignmentError() {
        val p = parseProfile(profile("DORMITORY_ADMIN"))
        assertTrue(p.isAdmin); assertNull(p.managedDormitoryId)
    }

    @Test fun residentKeepsOriginalRoom() {
        val p = parseProfile(profile("USER").put("room", JSONObject().put("number", "603")
            .put("dormitory", JSONObject().put("id", 6).put("name", "VI DS"))))
        assertFalse(p.isAdmin); assertEquals("603", p.room); assertEquals(6, p.dormId)
    }

    @Test fun unassignedResidentIsRejected() {
        try { parseProfile(profile("USER")); fail("Missing room must be rejected") }
        catch (e: ApiException) { assertEquals(403, e.status) }
    }
}
