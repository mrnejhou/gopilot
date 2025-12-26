package com.example.gopilotv3.wear

import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.WearableListenerService

class WearableListenerService : WearableListenerService() {

    override fun onDataChanged(dataEvents: DataEventBuffer) {
        for (event in dataEvents) {
            if (event.type == DataEvent.TYPE_CHANGED) {
                val path = event.dataItem.uri.path
                if (path == "/obd_data") {
                    val dataMap = DataMapItem.fromDataItem(event.dataItem).dataMap
                    
                    val rpm = dataMap.getFloat("rpm", 0f)
                    val speed = dataMap.getFloat("speed", 0f)
                    val temp = dataMap.getInt("temp", 0)
                    val volt = dataMap.getFloat("volt", 0f)

                    // Update the Singleton Data Manager
                    WearDataManager.updateData(rpm, speed, temp, volt)
                }
            }
        }
    }
}