package com.example.gopilotv3.ui.screens.wifi

import android.net.wifi.ScanResult
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.gopilotv3.data.bluetooth.ConnectionState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WifiModeScreen(
    onConnect: () -> Unit,
    viewModel: WifiViewModel = viewModel()
) {
    val ipAddress by viewModel.ipAddress.collectAsState()
    val port by viewModel.port.collectAsState()
    val connectionState by viewModel.connectionState.collectAsState()
    val scannedNetworks by viewModel.scannedNetworks.collectAsState()
    
    // CRITICAL FIX: Store the whole ScanResult object, not just the SSID string
    var showPasswordDialog by remember { mutableStateOf<ScanResult?>(null) }
    var passwordInput by remember { mutableStateOf("") }

    LaunchedEffect(connectionState) {
        if (connectionState == ConnectionState.CONNECTED) {
            onConnect()
        }
    }

    // CRITICAL FIX: The function now accepts a ScanResult object
    fun initiateWifiConnection(scanResult: ScanResult, password: String?) {
        viewModel.connectToNetwork(scanResult, password)
        showPasswordDialog = null
        passwordInput = ""
    }

    if (showPasswordDialog != null) {
        AlertDialog(
            onDismissRequest = { showPasswordDialog = null },
            title = { Text("Connect to ${showPasswordDialog?.SSID}") },
            text = {
                Column {
                    Text("Enter password for this network:")
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = passwordInput,
                        onValueChange = { passwordInput = it },
                        label = { Text("Password") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { showPasswordDialog?.let { initiateWifiConnection(it, passwordInput) } }
                ) {
                    Text("Connect")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPasswordDialog = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // --- Network Scan Section ---
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Wi-Fi Networks",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            IconButton(onClick = { viewModel.startScan() }) {
                Icon(Icons.Default.Refresh, contentDescription = "Scan")
            }
        }
        
        Spacer(modifier = Modifier.height(8.dp))

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f), // Takes up half the screen vertically
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (scannedNetworks.isEmpty()) {
                    item {
                        Text(
                            "No networks found or scanning...",
                            color = Color.Gray,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                } else {
                    items(scannedNetworks) { result ->
                        WifiNetworkItem(result) {
                            val isSecure = result.capabilities.contains("WPA") || result.capabilities.contains("WEP")
                            if (isSecure) {
                                // Store the whole ScanResult object when password is needed
                                showPasswordDialog = result
                            } else {
                                // Pass the whole object for unsecured networks too
                                initiateWifiConnection(result, null)
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // --- Socket Connection Section ---
        Text(
            text = "OBD Socket Configuration",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        
        Spacer(modifier = Modifier.height(16.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = ipAddress,
                onValueChange = { viewModel.updateIpAddress(it) },
                label = { Text("IP Address") },
                singleLine = true,
                modifier = Modifier.weight(0.7f),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )

            OutlinedTextField(
                value = port,
                onValueChange = { viewModel.updatePort(it) },
                label = { Text("Port") },
                singleLine = true,
                modifier = Modifier.weight(0.3f),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = { viewModel.connectSocket() },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            enabled = connectionState != ConnectionState.CONNECTING
        ) {
            if (connectionState == ConnectionState.CONNECTING) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    color = MaterialTheme.colorScheme.onPrimary
                )
                Spacer(modifier = Modifier.width(16.dp))
                Text("Connecting to Socket...")
            } else {
                Text("Connect to OBD", style = MaterialTheme.typography.titleMedium)
            }
        }

        if (connectionState == ConnectionState.FAILED) {
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Connection Failed. Check IP/Port and try again.",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
    }
}

@Composable
fun WifiNetworkItem(
    result: ScanResult,
    onClick: () -> Unit
) {
    val ssid = if (result.SSID.isNullOrBlank()) "Hidden Network" else result.SSID
    val isSecure = result.capabilities.contains("WPA") || result.capabilities.contains("WEP")
    
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Wifi, contentDescription = null, tint = Color.Gray)
            Spacer(modifier = Modifier.width(16.dp))
            Text(
                text = ssid,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (isSecure) {
                Spacer(modifier = Modifier.width(8.dp))
                Icon(Icons.Default.Lock, contentDescription = "Secured", modifier = Modifier.size(16.dp), tint = Color.Gray)
            }
        }
    }
}