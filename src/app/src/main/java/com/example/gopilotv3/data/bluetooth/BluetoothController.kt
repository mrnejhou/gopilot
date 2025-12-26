package com.example.gopilotv3.data.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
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
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID

// CRITICAL FIX: Re-adding the missing enum class definition
enum class ConnectionState {
    DISCONNECTED, CONNECTING, RETRYING, CONNECTED, FAILED
}

class BluetoothController(private val context: Context) {

    private val bluetoothManager: BluetoothManager? = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val adapter: BluetoothAdapter? = bluetoothManager?.adapter

    companion object {
        private val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

        // Shared state variables to solve Instance Mismatch
        private val _connectionState = MutableStateFlow(ConnectionState.DISCONNECTED)
        val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

        private val _scannedDevices = MutableStateFlow<List<BluetoothDevice>>(emptyList())
        val scannedDevices: StateFlow<List<BluetoothDevice>> = _scannedDevices.asStateFlow()
        
        private val _liveData = MutableStateFlow(ObdData())
        val liveData: StateFlow<ObdData> = _liveData.asStateFlow()

        private var dataStreamJob: Job? = null
        private var connectThread: ConnectThread? = null
    }

    private var isReceiverRegistered = false

    private val discoveryReceiver = object : BroadcastReceiver() {
        @SuppressLint("MissingPermission")
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == BluetoothDevice.ACTION_FOUND) {
                val device: BluetoothDevice? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                }
                device?.let {
                    _scannedDevices.update { devices -> if (devices.any { d -> d.address == it.address }) devices else devices + it }
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun startDiscovery() {
        if (!isReceiverRegistered) {
            context.registerReceiver(discoveryReceiver, IntentFilter(BluetoothDevice.ACTION_FOUND))
            isReceiverRegistered = true
        }
        _scannedDevices.value = emptyList()
        adapter?.startDiscovery()
    }

    @SuppressLint("MissingPermission")
    fun stopDiscovery() {
        adapter?.cancelDiscovery()
        if (isReceiverRegistered) {
            try { context.unregisterReceiver(discoveryReceiver) } catch (e: Exception) { /* Ignore */ }
            isReceiverRegistered = false
        }
    }
    
    @SuppressLint("MissingPermission")
    fun getPairedDevices(): List<BluetoothDevice> {
        return adapter?.bondedDevices?.toList() ?: emptyList()
    }

    @SuppressLint("MissingPermission")
    fun connect(device: BluetoothDevice) {
        stopDiscovery()
        disconnect()
        _connectionState.value = ConnectionState.CONNECTING
        connectThread = ConnectThread(device)
        connectThread?.start()
    }

    fun disconnect() {
        connectThread?.cancel()
        connectThread = null
        dataStreamJob?.cancel()
        dataStreamJob = null
        _connectionState.value = ConnectionState.DISCONNECTED
    }

    fun release() {
        disconnect()
        stopDiscovery()
    }

    private class ConnectThread(private val device: BluetoothDevice) : Thread() {
        private var socket: BluetoothSocket? = null

        @SuppressLint("MissingPermission")
        override fun run() {
            try {
                socket = getConnectedSocket()
                socket?.let {
                    _connectionState.value = ConnectionState.CONNECTED
                    startDataStream(it.inputStream, it.outputStream)
                }
            } catch (e: Exception) {
                LogManager.log("BT Controller: Final connection failed - ${e.message}")
                _connectionState.value = ConnectionState.FAILED
                cancel()
            }
        }

        @SuppressLint("MissingPermission")
        private fun getConnectedSocket(): BluetoothSocket? {
            try { device.createRfcommSocketToServiceRecord(SPP_UUID).apply { connect(); return this } } catch (e: IOException) { /* continue */ }
            try { device.createInsecureRfcommSocketToServiceRecord(SPP_UUID).apply { connect(); return this } } catch (e: IOException) { /* continue */ }
            try { val method = device.javaClass.getMethod("createRfcommSocket", Int::class.javaPrimitiveType); (method.invoke(device, 1) as BluetoothSocket).apply { connect(); return this } } catch (e: Exception) { /* continue */ }
            throw IOException("All Bluetooth connection strategies failed.")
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

                        sendCommand(outputStream, "0B", true, inputStream)?.let { _liveData.value = ObdParser.parse(_liveData.value, it) } // For Boost
                        delay(50)

                        sendCommand(outputStream, "ATRV", true, inputStream)?.let { ObdParser.parseVoltage(it)?.let { v -> _liveData.value = _liveData.value.copy(voltage = v) } }
                        delay(2000)

                    } catch (e: IOException) {
                        delay(1000)
                    }
                }
            }
        }

        private suspend fun initializeElm(inputStream: InputStream, outputStream: OutputStream): Boolean {
            try {
                sendCommand(outputStream, "ATZ"); delay(1500)
                sendCommand(outputStream, "ATE0"); delay(500)
                sendCommand(outputStream, "ATSP0"); delay(1000)
                val response = sendCommand(outputStream, "0100", true, inputStream)
                return response != null && !response.contains("NO DATA")
            } catch (e: Exception) { return false }
        }

        private fun sendCommand(os: OutputStream, cmd: String, readResponse: Boolean = false, inputStream: InputStream? = null): String? {
            return try {
                if (socket?.isConnected != true) throw IOException("Socket closed")
                os.write((cmd + "\r").toByteArray()); os.flush()
                if (readResponse && inputStream != null) readResponse(inputStream) else ""
            } catch (e: IOException) { throw e }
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

        fun cancel() {
            try { socket?.close() } catch (e: IOException) { /* ignore */ }
        }
    }
}