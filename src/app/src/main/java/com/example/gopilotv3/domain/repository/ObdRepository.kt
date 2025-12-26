package com.example.gopilotv3.domain.repository

import com.example.gopilotv3.data.bluetooth.ConnectionState
import com.example.gopilotv3.domain.model.ObdData
import kotlinx.coroutines.flow.StateFlow

interface ObdRepository {
    val connectionState: StateFlow<ConnectionState>
    val liveData: StateFlow<ObdData>
    val isRealConnection: StateFlow<Boolean> // New property to track data source
    
    // Commands to control data flow
    fun startDataStream() // For simulation or manual start
    fun stopDataStream()
    
    // For manual disconnects
    fun disconnect()
}