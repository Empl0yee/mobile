package com.example.dorm.data

import com.example.dorm.data.remote.DormRemote
import com.example.dorm.data.remote.FakeDormRemote
import com.example.dorm.data.remote.HttpDormRemote

object Config {
    const val USE_FAKE_SERVER = true

    const val BASE_URL = " "

    fun remote(): DormRemote = if (USE_FAKE_SERVER) FakeDormRemote else HttpDormRemote(BASE_URL)
}
