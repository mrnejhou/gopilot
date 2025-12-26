package com.example.gopilotv3.data.repository

import android.content.Context
import com.example.gopilotv3.data.bluetooth.BluetoothController
import com.example.gopilotv3.data.bluetooth.ConnectionState
import com.example.gopilotv3.data.wifi.WifiController
import com.example.gopilotv3.domain.model.ObdData
import com.example.gopilotv3.domain.repository.ObdRepository
import com.example.gopilotv3.util.LogManager
import com.example.gopilotv3.util.WearDataSender
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class ObdRepositoryImpl(
    private val context: Context,
    private val bluetoothController: BluetoothController,
    private val wifiController: WifiController
) : ObdRepository {

    private val scope = CoroutineScope(Dispatchers.IO)
    private val wearDataSender = WearDataSender(context)

    // CRITICAL: Merge connection states from both controllers
    override val connectionState: StateFlow<ConnectionState> = combine(
        BluetoothController.connectionState,
        WifiController.connectionState
    ) { btState, wifiState ->
        when {
            btState == ConnectionState.CONNECTED || wifiState == ConnectionState.CONNECTED -> ConnectionState.CONNECTED
            btState == ConnectionState.CONNECTING || wifiState == ConnectionState.CONNECTING -> ConnectionState.CONNECTING
            else -> ConnectionState.DISCONNECTED
        }
    }.stateIn(scope, SharingStarted.Eagerly, ConnectionState.DISCONNECTED)

    // CRITICAL: Merge live data from both controllers
    override val liveData: StateFlow<ObdData> = combine(
        BluetoothController.connectionState,
        WifiController.connectionState,
        BluetoothController.liveData,
        WifiController.liveData
    ) { btState, wifiState, btData, wifiData ->
        if (btState == ConnectionState.CONNECTED) {
            btData
        } else if (wifiState == ConnectionState.CONNECTED) {
            wifiData
        } else {
            ObdData() // Default empty data if no connection
        }
    }.stateIn(scope, SharingStarted.Eagerly, ObdData())

    override val isRealConnection: StateFlow<Boolean> = connectionState.map {
        it == ConnectionState.CONNECTED
    }.stateIn(scope, SharingStarted.Eagerly, false)

    init {
        scope.launch {
            liveData.collect {
                wearDataSender.updateData(it)
            }
        }
    }

    override fun startDataStream() {
        if (connectionState.value != ConnectionState.CONNECTED) {
            LogManager.log("Repository: SIMULATION MODE started.")
            // TODO: Implement simulation logic if needed
        }
        wearDataSender.startSending()
    }

    override fun stopDataStream() {
        wearDataSender.stopSending()
    }

    override fun disconnect() {
        bluetoothController.disconnect()
        wifiController.disconnectSocket()
    }
}