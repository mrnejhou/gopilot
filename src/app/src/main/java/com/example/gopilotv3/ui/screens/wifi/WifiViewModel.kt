package com.example.gopilotv3.ui.screens.wifi

import android.app.Application
import android.content.Context
import android.content.Intent
import android.location.LocationManager
import android.net.wifi.ScanResult
import android.provider.Settings
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.gopilotv3.data.bluetooth.ConnectionState
import com.example.gopilotv3.data.wifi.WifiController
import com.example.gopilotv3.util.LogManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class WifiViewModel(application: Application) : AndroidViewModel(application) {
    
    private val prefs = application.getSharedPreferences("wifi_settings", Context.MODE_PRIVATE)
    private val wifiController = WifiController(application)

    private val _ipAddress = MutableStateFlow(prefs.getString("ip_address", "192.168.0.10") ?: "192.168.0.10")
    val ipAddress: StateFlow<String> = _ipAddress.asStateFlow()

    private val _port = MutableStateFlow(prefs.getString("port", "35000") ?: "35000")
    val port: StateFlow<String> = _port.asStateFlow()

    val connectionState: StateFlow<ConnectionState> = WifiController.connectionState
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ConnectionState.DISCONNECTED)

    val scannedNetworks: StateFlow<List<ScanResult>> = wifiController.scannedNetworks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun updateIpAddress(newIp: String) { _ipAddress.value = newIp }
    fun updatePort(newPort: String) { _port.value = newPort }

    fun startScan() {
        if (checkLocationEnabled()) {
             wifiController.startScan()
        } else {
             Toast.makeText(getApplication(), "Enable Location for Wi-Fi Scanning", Toast.LENGTH_LONG).show()
             val intent = Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
             getApplication<Application>().startActivity(intent)
        }
    }
    
    fun stopScan() {
        wifiController.stopScan()
    }
    
    private fun checkLocationEnabled(): Boolean {
        val locationManager = getApplication<Application>().getSystemService(Context.LOCATION_SERVICE) as LocationManager
        return locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) || locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
    }

    // This function now calls the controller to handle the connection logic
    fun connectToNetwork(scanResult: ScanResult, password: String?) {
        wifiController.connectToNetwork(scanResult, password)
    }

    // Manual socket connection if user enters IP/Port directly
    fun connectSocket() {
        val ip = _ipAddress.value
        val portStr = _port.value
        val portInt = portStr.toIntOrNull()
        if (ip.isNotBlank() && portInt != null) {
            viewModelScope.launch {
                wifiController.connectSocket(ip, portInt)
            }
        }
    }
    
    fun disconnect() {
        wifiController.disconnectSocket()
    }

    override fun onCleared() {
        super.onCleared()
        wifiController.disconnectSocket()
        wifiController.stopScan()
    }
}