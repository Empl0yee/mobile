package com.example.dorm.data

enum class RegStatus { NONE, PENDING, APPROVED, REJECTED }

data class UserProfile(
    val dorm: String?,
    val name: String,
    val room: String,
    val status: RegStatus,
    val regId: String = ""
)

data class Booking(
    val dorm: String,
    val date: String,
    val time: String,
    val room: String,
    val synced: Boolean,
    val remoteId: String = ""
)

data class Notice(
    val id: String,
    val title: String,
    val body: String,
    val whenText: String,
    val read: Boolean
)

data class SlotsResult(val taken: Set<String>, val fromCache: Boolean, val hasCache: Boolean = true)
