package com.example.gopilotv3.wear

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material.CircularProgressIndicator
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.Text
import com.google.android.gms.wearable.DataClient
import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.Wearable

class MainActivity : ComponentActivity(), DataClient.OnDataChangedListener {

    // UI State variables
    private var isConnected by mutableStateOf(false)
    private var speed by mutableStateOf(0f)
    private var rpm by mutableStateOf(0f)
    private var temp by mutableStateOf(0)
    private var volt by mutableStateOf(0f)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            // Pass the state down to the UI composable
            WearApp(isConnected, speed, rpm, temp, volt)
        }
    }

    override fun onResume() {
        super.onResume()
        // Start listening for data changes
        Wearable.getDataClient(this).addListener(this)
        Log.d("WearApp", "Data listener registered.")
    }

    override fun onPause() {
        super.onPause()
        // Stop listening for data changes to save battery
        Wearable.getDataClient(this).removeListener(this)
        Log.d("WearApp", "Data listener unregistered.")
    }

    override fun onDataChanged(dataEvents: DataEventBuffer) {
        Log.d("WearApp", "onDataChanged triggered!")
        dataEvents.forEach { event ->
            if (event.type == DataEvent.TYPE_CHANGED && event.dataItem.uri.path == "/dashboard_data") {
                val dataMap = DataMapItem.fromDataItem(event.dataItem).dataMap

                // Update UI state with the new data
                speed = dataMap.getFloat("speed", 0f)
                rpm = dataMap.getFloat("rpm", 0f)
                temp = dataMap.getInt("temp", 0)
                volt = dataMap.getFloat("volt", 0f)
                isConnected = true // We received data, so we are connected

                Log.d("WearApp", "WearApp: Data received! Speed: $speed")
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WearApp(
    isConnected: Boolean,
    speed: Float,
    rpm: Float,
    temp: Int,
    volt: Float
) {
    val pagerState = rememberPagerState(pageCount = { 3 })

    MaterialTheme {
        Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
            // Show data pager only if connected, otherwise show "Waiting..."
            if (isConnected) {
                HorizontalPager(state = pagerState) { page ->
                    when (page) {
                        0 -> StatusPage(isConnected = true) // Pass true directly
                        1 -> MainGaugePage(speed, rpm)
                        2 -> DetailsPage(temp, volt)
                    }
                }
            } else {
                // If not connected, show only the status page
                StatusPage(isConnected = false)
            }

            // Show pager indicator only if connected
            if(isConnected) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.Center
                ) {
                    repeat(3) { index ->
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 2.dp)
                                .size(6.dp)
                                .background(
                                    if (pagerState.currentPage == index) Color.White else Color.Gray,
                                    shape = androidx.compose.foundation.shape.CircleShape
                                )
                        )
                    }
                }
            }
        }
    }
}

// StatusPage, MainGaugePage, and DetailsPage composables remain the same as before.

@Composable
fun StatusPage(isConnected: Boolean) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (isConnected) {
            Text("Connected", color = Color.Green, fontWeight = FontWeight.Bold)
            Text("Receiving Data...", color = Color.LightGray, fontSize = 12.sp)
        } else {
            Text("Waiting...", color = Color.Red, fontWeight = FontWeight.Bold)
            CircularProgressIndicator(modifier = Modifier.padding(top = 8.dp))
        }
    }
}

@Composable
fun MainGaugePage(speed: Float, rpm: Float) {
    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
        CircularProgressIndicator(
            progress = (rpm / 8000f).coerceIn(0f, 1f),
            modifier = Modifier.fillMaxSize().padding(4.dp),
            indicatorColor = if(rpm > 6000) Color.Red else Color.Cyan,
            trackColor = Color.DarkGray
        )

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = String.format("%.0f", speed),
                fontSize = 40.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Text("km/h", fontSize = 12.sp, color = Color.Gray)
            Text(
                text = "${rpm.toInt()} RPM",
                fontSize = 14.sp,
                color = if(rpm > 6000) Color.Red else Color.Cyan,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

@Composable
fun DetailsPage(temp: Int, volt: Float) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("TEMP", fontSize = 10.sp, color = Color.Gray)
                Text("$temp°C", fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("VOLT", fontSize = 10.sp, color = Color.Gray)
                Text(String.format("%.1fV", volt), fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}