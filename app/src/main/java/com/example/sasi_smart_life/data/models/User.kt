package com.example.sasi_smart_life.data.models

data class User(
    val name: String = "",
    val email: String = "",
    val tuyaHomeId: Long = 0L,
    val role: String = "standard"
)