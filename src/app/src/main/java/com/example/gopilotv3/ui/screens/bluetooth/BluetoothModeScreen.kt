package com.example.gopilotv3.ui.screens.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BluetoothSearching
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.gopilotv3.data.bluetooth.ConnectionState

@SuppressLint("MissingPermission") // Permissions checked in MainActivity/Home
@Composable
fun BluetoothModeScreen(
    onConnect: () -> Unit,
    viewModel: BluetoothViewModel = viewModel()
) {
    val scannedDevices by viewModel.scannedDevices.collectAsState()
    val connectionState by viewModel.connectionState.collectAsState()
    val pairedDevices = remember { viewModel.getPairedDevices() }

    LaunchedEffect(connectionState) {
        if (connectionState == ConnectionState.CONNECTED) {
            onConnect()
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        // Header & Scan Button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Bluetooth Devices",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            IconButton(onClick = { viewModel.startDiscovery() }) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Scan"
                )
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))

        // Device Lists
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Paired Devices Section
            if (pairedDevices.isNotEmpty()) {
                item {
                    Text(
                        text = "Paired Devices",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
                items(pairedDevices) { device ->
                    BluetoothDeviceItem(
                        device = device,
                        connectionState = if (connectionState == ConnectionState.CONNECTING) ConnectionState.DISCONNECTED else ConnectionState.DISCONNECTED, // Simplified for UI
                        onClick = { viewModel.connectToDevice(device) }
                    )
                }
            }

            // Scanned Devices Section
            item {
                Text(
                    text = "Available Devices",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }
            
            if (scannedDevices.isEmpty()) {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        Text("Scanning...", color = Color.Gray)
                    }
                }
            } else {
                items(scannedDevices) { device ->
                    BluetoothDeviceItem(
                        device = device,
                        connectionState = ConnectionState.DISCONNECTED,
                        onClick = { viewModel.connectToDevice(device) }
                    )
                }
            }
        }

        // Connection Status Overlay (if connecting)
        if (connectionState == ConnectionState.CONNECTING || connectionState == ConnectionState.FAILED) {
            Card(
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (connectionState == ConnectionState.FAILED) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer
                )
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (connectionState == ConnectionState.CONNECTING) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.width(16.dp))
                        Text("Connecting to device...")
                    } else {
                        Icon(Icons.Default.Error, contentDescription = "Error")
                        Spacer(modifier = Modifier.width(16.dp))
                        Text("Connection Failed. Try again.")
                    }
                }
            }
        }
    }
}

@SuppressLint("MissingPermission")
@Composable
fun BluetoothDeviceItem(
    device: BluetoothDevice,
    connectionState: ConnectionState,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Bluetooth, contentDescription = null, tint = Color.Gray)
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = device.name ?: "Unknown Device",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = device.address,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.Gray
                )
            }
        }
    }
}