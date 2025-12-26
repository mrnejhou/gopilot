package com.example.gopilotv3.domain.model

data class ObdData(
    val rpm: Float = 0f,
    val speed: Float = 0f,
    val coolantTemp: Int = 0,
    val voltage: Float = 0f,
    val boost: Float = 0f,
    val timestamp: Long = System.currentTimeMillis()
)