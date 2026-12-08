package com.example.dorm

import com.example.dorm.data.server.canChangeAdminRole
import org.junit.Assert.*
import org.junit.Test

class AdminPermissionsTest {
    @Test fun residentCannotChangeAnyRole() { assertFalse(canChangeAdminRole(1, "USER", 2)) }
    @Test fun dormAdminCannotChangeAnyRole() { assertFalse(canChangeAdminRole(1, "DORMITORY_ADMIN", 2)) }
    @Test fun rootCannotChangeOwnRole() { assertFalse(canChangeAdminRole(1, "ROOT_ADMIN", 1)) }
    @Test fun rootCanChangeOtherUsersRoles() { assertTrue(canChangeAdminRole(1, "ROOT_ADMIN", 2)) }
    @Test fun unknownRoleCannotChangeRoles() { assertFalse(canChangeAdminRole(1, "UNKNOWN", 2)) }
}
