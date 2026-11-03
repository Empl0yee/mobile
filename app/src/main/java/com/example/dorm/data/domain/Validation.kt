package com.example.dorm.data.domain

object Validation {
    private val roomRegex = Regex("^[0-9]{1,4}[A-Za-z]?$")
    fun validName(name: String) = name.trim().length in 2..40
    fun validRoom(room: String) = roomRegex.matches(room.trim())
}