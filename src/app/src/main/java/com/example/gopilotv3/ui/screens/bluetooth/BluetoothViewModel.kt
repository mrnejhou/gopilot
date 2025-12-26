package com.example.gopilotv3.ui.screens.bluetooth

import android.app.Application
import android.bluetooth.BluetoothDevice
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.gopilotv3.data.bluetooth.BluetoothController
import com.example.gopilotv3.data.bluetooth.ConnectionState
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class BluetoothViewModel(application: Application) : AndroidViewModel(application) {

    // This instance is still needed for context-dependent operations like startDiscovery()
    private val bluetoothController = BluetoothController(application)

    // CRITICAL FIX: Accessing shared state via the Class Name (Companion Object)
    val scannedDevices: StateFlow<List<BluetoothDevice>> = BluetoothController.scannedDevices
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // CRITICAL FIX: Accessing shared state via the Class Name (Companion Object)
    val connectionState: StateFlow<ConnectionState> = BluetoothController.connectionState
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ConnectionState.DISCONNECTED)

    fun getPairedDevices(): List<BluetoothDevice> {
        return bluetoothController.getPairedDevices()
    }

    fun startDiscovery() {
        bluetoothController.startDiscovery()
    }

    fun stopDiscovery() {
        bluetoothController.stopDiscovery()
    }

    fun connectToDevice(device: BluetoothDevice) {
        bluetoothController.connect(device)
    }
    
    override fun onCleared() {
        super.onCleared()
        bluetoothController.release()
    }
}