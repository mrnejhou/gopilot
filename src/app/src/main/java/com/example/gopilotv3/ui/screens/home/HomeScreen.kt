package com.example.gopilotv3.ui.screens.home

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.gopilotv3.util.LogManager

@Composable
fun HomeScreen(
    onNavigateToBluetooth: () -> Unit,
    onNavigateToWifi: () -> Unit,
    onNavigateToSimulation: () -> Unit
) {
    val context = LocalContext.current
    
    // Permission Handling
    val permissions = mutableListOf<String>()
    
    // Always request Location permissions for BT Scanning/WiFi
    permissions.add(Manifest.permission.ACCESS_FINE_LOCATION)
    permissions.add(Manifest.permission.ACCESS_COARSE_LOCATION)

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        permissions.add(Manifest.permission.BLUETOOTH_SCAN)
        permissions.add(Manifest.permission.BLUETOOTH_CONNECT)
    } else {
        permissions.add(Manifest.permission.BLUETOOTH)
        permissions.add(Manifest.permission.BLUETOOTH_ADMIN)
    }
    
    // Wi-Fi related permissions (optional but good to have upfront for scanning)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        // android.permission.NEARBY_WIFI_DEVICES could be relevant for newer Android versions
    }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        perms.forEach { (permission, isGranted) ->
            LogManager.log("Permission $permission: ${if(isGranted) "GRANTED" else "DENIED"}")
        }
    }

    LaunchedEffect(Unit) {
        LogManager.log("Checking and requesting permissions...")
        launcher.launch(permissions.toTypedArray())
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Select Connection Mode",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(bottom = 32.dp)
        )

        ConnectionModeButton(
            text = "Bluetooth Mode",
            icon = Icons.Default.Bluetooth,
            onClick = {
                LogManager.log("Bluetooth Mode Selected")
                onNavigateToBluetooth()
            }
        )
        
        Spacer(modifier = Modifier.height(16.dp))

        ConnectionModeButton(
            text = "Wi-Fi Mode",
            icon = Icons.Default.Wifi,
            onClick = {
                LogManager.log("Wi-Fi Mode Selected")
                onNavigateToWifi()
            }
        )
        
        Spacer(modifier = Modifier.height(32.dp))
        
        // Simulation / Demo Mode Button
        OutlinedButton(
            onClick = {
                LogManager.log("Simulation Mode Activated")
                onNavigateToSimulation()
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = MaterialTheme.colorScheme.tertiary
            )
        ) {
            Icon(Icons.Default.BugReport, contentDescription = null)
            Spacer(modifier = Modifier.width(16.dp))
            Text("Simulation / Demo Mode")
        }
    }
}

@Composable
fun ConnectionModeButton(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(80.dp),
        shape = MaterialTheme.shapes.medium
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(32.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(text = text, style = MaterialTheme.typography.titleLarge)
    }
}