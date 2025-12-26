package com.example.gopilotv3.wear

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object WearDataManager {
    private val _rpm = MutableStateFlow(0f)
    val rpm: StateFlow<Float> = _rpm.asStateFlow()

    private val _speed = MutableStateFlow(0f)
    val speed: StateFlow<Float> = _speed.asStateFlow()

    private val _temp = MutableStateFlow(0)
    val temp: StateFlow<Int> = _temp.asStateFlow()

    private val _volt = MutableStateFlow(0f)
    val volt: StateFlow<Float> = _volt.asStateFlow()

    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    fun updateData(rpm: Float, speed: Float, temp: Int, volt: Float) {
        _rpm.value = rpm
        _speed.value = speed
        _temp.value = temp
        _volt.value = volt
        _isConnected.value = true
    }
}