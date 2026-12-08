package com.example.dorm

import com.example.dorm.data.server.ApiException
import com.example.dorm.data.server.friendlyServerError
import org.junit.Assert.*
import org.junit.Test

class ServerMessagesTest {
    @Test fun technicalConflictIsNotExposed() {
        val error = ApiException(409, "Laundry machine is not working")
        assertEquals("This washing machine is out of service.", friendlyServerError(error, "en"))
        assertEquals("Ta pralka jest nieczynna.", friendlyServerError(error, "pl"))
    }
    @Test fun unknownErrorDoesNotExposeRawServerMessage() {
        val error = ApiException(500, "private backend exception")
        val text = friendlyServerError(error, "en")
        assertFalse(text.contains("500"))
        assertFalse(text.contains("private backend exception"))
    }
    @Test fun loginAndExpiredSessionAreDifferent() {
        val error = ApiException(401, "Unauthorized")
        assertEquals("Check your email and password.", friendlyServerError(error, "en", signIn = true))
        assertEquals("Your session has expired. Sign in again.", friendlyServerError(error, "en"))
    }
}
