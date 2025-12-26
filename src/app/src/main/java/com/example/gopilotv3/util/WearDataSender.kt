package com.example.gopilotv3.util

import android.content.Context
import com.example.gopilotv3.domain.model.ObdData
import com.google.android.gms.wearable.PutDataMapRequest
import com.google.android.gms.wearable.Wearable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class WearDataSender(private val context: Context) {

    private val dataClient by lazy { Wearable.getDataClient(context) }
    private var throttleJob: Job? = null
    private var latestData: ObdData? = null
    private val scope = CoroutineScope(Dispatchers.IO)

    fun startSending() {
        if (throttleJob?.isActive == true) return

        throttleJob = scope.launch {
            while (isActive) {
                latestData?.let { data ->
                    sendDataToWear(data)
                }
                // To preserve battery, send data max 5 times a second
                delay(200)
            }
        }
    }

    fun stopSending() {
        throttleJob?.cancel()
        throttleJob = null
    }

    fun updateData(data: ObdData) {
        latestData = data
    }

    private suspend fun sendDataToWear(data: ObdData) {
        try {
            val putDataMapReq = PutDataMapRequest.create("/dashboard_data")

            // CRITICAL: Add a timestamp to force update even if values are the same
            putDataMapReq.dataMap.putLong("TIMESTAMP", System.currentTimeMillis())

            // Add data
            putDataMapReq.dataMap.putFloat("rpm", data.rpm)
            putDataMapReq.dataMap.putFloat("speed", data.speed)
            putDataMapReq.dataMap.putInt("temp", data.coolantTemp)
            putDataMapReq.dataMap.putFloat("volt", data.voltage)

            val putDataReq = putDataMapReq.asPutDataRequest().setUrgent()
            
            LogManager.log("WearSender: Sending data RPM: ${data.rpm.toInt()}, Speed: ${data.speed.toInt()}")

            dataClient.putDataItem(putDataReq).await()
            
        } catch (e: Exception) {
            LogManager.log("WearSender: Failed to send data. Error: ${e.message}")
        }
    }
}