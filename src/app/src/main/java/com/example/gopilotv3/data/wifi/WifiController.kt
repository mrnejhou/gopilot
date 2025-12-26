package com.example.gopilotv3.data.wifi

import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.wifi.ScanResult
import android.net.wifi.WifiConfiguration
import android.net.wifi.WifiManager
import android.net.wifi.WifiNetworkSpecifier
import android.os.Build
import androidx.annotation.RequiresApi
import com.example.gopilotv3.data.bluetooth.ConnectionState
import com.example.gopilotv3.domain.model.ObdData
import com.example.gopilotv3.util.LogManager
import com.example.gopilotv3.util.ObdParser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.net.InetSocketAddress
import java.net.Socket

class WifiController(private val context: Context) {

    private val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
    private val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    companion object {
        private val _connectionState = MutableStateFlow(ConnectionState.DISCONNECTED)
        val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

        private val _liveData = MutableStateFlow(ObdData())
        val liveData: StateFlow<ObdData> = _liveData.asStateFlow()

        private var socket: Socket? = null
        private var dataStreamJob: Job? = null
    }

    private val _scannedNetworks = MutableStateFlow<List<ScanResult>>(emptyList())
    val scannedNetworks: StateFlow<List<ScanResult>> = _scannedNetworks.asStateFlow()
    private var isReceiverRegistered = false

    private val wifiScanReceiver = object : BroadcastReceiver() {
        @SuppressLint("MissingPermission")
        override fun onReceive(context: Context, intent: Intent) {
            val success = intent.getBooleanExtra(WifiManager.EXTRA_RESULTS_UPDATED, false)
            if (success) _scannedNetworks.value = wifiManager.scanResults
        }
    }

    @SuppressLint("MissingPermission")
    fun startScan() {
        if (!isReceiverRegistered) {
            context.registerReceiver(wifiScanReceiver, IntentFilter(WifiManager.SCAN_RESULTS_AVAILABLE_ACTION))
            isReceiverRegistered = true
        }
        wifiManager.startScan()
    }

    fun stopScan() {
        if (isReceiverRegistered) {
            try { context.unregisterReceiver(wifiScanReceiver) } catch (e: Exception) { /* Ignore */ }
            isReceiverRegistered = false
        }
    }

    fun connectToNetwork(scanResult: ScanResult, password: String?) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            connectWithSpecifier(scanResult, password)
        } else {
            connectWithWifiConfiguration(scanResult, password)
        }
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun connectWithSpecifier(scanResult: ScanResult, password: String?) {
        val specifier = WifiNetworkSpecifier.Builder()
            .setSsid(scanResult.SSID)
            .apply { if (!password.isNullOrEmpty()) setWpa2Passphrase(password) }
            .build()

        val request = NetworkRequest.Builder()
            .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
            .setNetworkSpecifier(specifier)
            .build()

        val networkCallback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                super.onAvailable(network)
                connectivityManager.bindProcessToNetwork(network)
                LogManager.log("WiFi connected via NetworkSpecifier. Starting socket connection...")
                CoroutineScope(Dispatchers.IO).launch { connectSocket("192.168.0.10") }
            }
        }
        connectivityManager.requestNetwork(request, networkCallback)
    }

    @SuppressLint("MissingPermission")
    @Suppress("DEPRECATION")
    private fun connectWithWifiConfiguration(scanResult: ScanResult, password: String?) {
        val wifiConfig = WifiConfiguration()
        wifiConfig.SSID = "\"${scanResult.SSID}\"".toString()

        if (!password.isNullOrEmpty()) {
            wifiConfig.preSharedKey = "\"$password\"".toString()
        }

        val netId = wifiManager.addNetwork(wifiConfig)
        wifiManager.disconnect()
        wifiManager.enableNetwork(netId, true)
        if(wifiManager.reconnect()){
             LogManager.log("WiFi connected via WifiConfiguration. Starting socket connection...")
             CoroutineScope(Dispatchers.IO).launch { connectSocket("192.168.0.10") }
        }
    }

    suspend fun connectSocket(ip: String, port: Int? = null) {
        disconnectSocket()
        _connectionState.value = ConnectionState.CONNECTING
        
        val commonPorts = port?.let { listOf(it) } ?: listOf(35000, 19000, 18000, 23, 2000)
        var connectionSuccessful = false

        withContext(Dispatchers.IO) {
            for (p in commonPorts) {
                LogManager.log("Trying connection to $ip:$p...")
                try {
                    val newSocket = Socket()
                    newSocket.connect(InetSocketAddress(ip, p), 2000) // 2-second timeout
                    if (newSocket.isConnected) {
                        socket = newSocket
                        _connectionState.value = ConnectionState.CONNECTED
                        LogManager.log("Successfully connected to $ip:$p. Starting data stream.")
                        startDataStream(newSocket.inputStream, newSocket.outputStream)
                        connectionSuccessful = true
                        break // Exit loop on success
                    }
                } catch (e: Exception) {
                    LogManager.log("Port $p failed: ${e.message}")
                }
            }

            if (!connectionSuccessful) {
                LogManager.log("All common ports failed for IP $ip")
                _connectionState.value = ConnectionState.FAILED
            }
        }
    }

    fun disconnectSocket() {
        dataStreamJob?.cancel()
        dataStreamJob = null
        try { socket?.close() } catch (e: IOException) { /* ignore */ }
        socket = null
        if (_connectionState.value != ConnectionState.DISCONNECTED) {
             _connectionState.value = ConnectionState.DISCONNECTED
        }
    }

     private fun startDataStream(inputStream: InputStream, outputStream: OutputStream) {
         dataStreamJob = CoroutineScope(Dispatchers.IO).launch {
             val initialized = initializeElm(inputStream, outputStream)
             if (!initialized) {
                 _connectionState.value = ConnectionState.FAILED
                 return@launch
             }
             while (isActive) {
                 try {
                     sendCommand(outputStream, "010C", true, inputStream)?.let { _liveData.value = ObdParser.parse(_liveData.value, it) }
                     delay(50)
                     sendCommand(outputStream, "010D", true, inputStream)?.let { _liveData.value = ObdParser.parse(_liveData.value, it) }
                     delay(50)
                     sendCommand(outputStream, "ATRV", true, inputStream)?.let { ObdParser.parseVoltage(it)?.let { v -> _liveData.value = _liveData.value.copy(voltage = v) } }
                     delay(2000)
                 } catch (e: IOException) {
                     _connectionState.value = ConnectionState.FAILED
                     break
                 }
             }
         }
     }

    private suspend fun initializeElm(inputStream: InputStream, outputStream: OutputStream): Boolean {
        return try {
            sendCommand(outputStream, "ATZ"); delay(1500)
            sendCommand(outputStream, "ATE0"); delay(500)
            sendCommand(outputStream, "ATSP0"); delay(1000)
            val response = sendCommand(outputStream, "0100", true, inputStream)
            response != null && !response.contains("NO DATA")
        } catch (e: Exception) { false }
    }

    private fun sendCommand(os: OutputStream, cmd: String, readResponse: Boolean = false, inputStream: InputStream? = null): String? {
        if (socket?.isConnected != true) throw IOException("Socket is not connected")
        os.write((cmd + "\r").toByteArray()); os.flush()
        return if (readResponse && inputStream != null) readResponse(inputStream) else ""
    }

    private fun readResponse(inputStream: InputStream, timeout: Long = 5000): String {
        val buffer = ByteArray(1024)
        val sb = StringBuilder()
        val endTime = System.currentTimeMillis() + timeout
        while (System.currentTimeMillis() < endTime) {
            if (inputStream.available() > 0) {
                val bytesRead = inputStream.read(buffer)
                sb.append(String(buffer, 0, bytesRead))
                if (sb.contains(">")) break
            }
            Thread.sleep(20)
        }
        if (sb.isEmpty()) throw IOException("Read timeout")
        return sb.toString().trim()
    }
}