package com.example.gopilotv3.ui.screens.dashboard

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.gopilotv3.ui.components.CircularGauge
import com.example.gopilotv3.ui.navigation.Screen

@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel = viewModel(),
    navController: NavController
) {
    val rpm by viewModel.rpm.collectAsState()
    val speed by viewModel.speed.collectAsState()
    val voltage by viewModel.voltage.collectAsState()
    val boost by viewModel.boost.collectAsState()
    val isRealConnection by viewModel.isRealConnection.collectAsState()

    val context = LocalContext.current
    
    // Function to handle safe exit logic
    fun performExit() {
        viewModel.disconnectAndReset()
        // Navigate to Home and clear back stack
        navController.navigate(Screen.Home.route) {
            popUpTo(0) { inclusive = true } 
            launchSingleTop = true
        }
    }

    // Handle System Back Button
    BackHandler {
        performExit()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Row: RPM and Speed
            Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                CircularGauge(
                    value = rpm,
                    min = 0f,
                    max = 8000f,
                    title = "RPM",
                    unit = "rpm",
                    modifier = Modifier.weight(1f),
                    accentColor = Color(0xFF00E5FF) // Cyan/Neon Blue
                )
                CircularGauge(
                    value = speed,
                    min = 0f,
                    max = 240f,
                    title = "SPEED",
                    unit = "km/h",
                    modifier = Modifier.weight(1f),
                    accentColor = Color(0xFF76FF03) // Neon Green
                )
            }

            // Bottom Row: Voltage and Turbo
            Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                CircularGauge(
                    value = voltage,
                    min = 8f,
                    max = 16f,
                    title = "VOLT",
                    unit = "V",
                    modifier = Modifier.weight(1f),
                    accentColor = Color(0xFFFFEA00) // Yellow
                )
                CircularGauge(
                    value = boost,
                    min = 0f,
                    max = 2.0f,
                    title = "BOOST",
                    unit = "bar",
                    modifier = Modifier.weight(1f),
                    accentColor = Color(0xFFFF3D00) // Neon Red
                )
            }

            // Shortcuts Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                FloatingActionButton(
                    onClick = { launchGoogleMaps(context) },
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Icon(Icons.Default.Map, contentDescription = "Maps")
                }

                FloatingActionButton(
                    onClick = { launchSpotify(context) },
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Icon(Icons.Default.MusicNote, contentDescription = "Spotify")
                }
            }
        }

        // --- OVERLAYS ---

        // 1. Data Source Indicator (Top Left)
        Card(
            modifier = Modifier
                .padding(top = 8.dp, start = 8.dp)
                .align(Alignment.TopStart),
            colors = CardDefaults.cardColors(
                containerColor = if (isRealConnection) Color(0xFF00C853) else Color(0xFFFFAB00)
            ),
            shape = RoundedCornerShape(4.dp)
        ) {
            Text(
                text = if (isRealConnection) "SOURCE: LIVE" else "SOURCE: SIMULATION",
                color = Color.Black,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }

        // 2. MANUAL HOME / EXIT BUTTON (Top Right)
        FilledTonalButton(
            onClick = { performExit() },
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 8.dp, end = 8.dp),
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer
            )
        ) {
            Icon(
                imageVector = Icons.Default.ExitToApp,
                contentDescription = "Exit",
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("EXIT", fontWeight = FontWeight.Bold)
        }
    }
}

private fun launchGoogleMaps(context: Context) {
    val gmmIntentUri = Uri.parse("geo:0,0")
    val mapIntent = Intent(Intent.ACTION_VIEW, gmmIntentUri)
    mapIntent.setPackage("com.google.android.apps.maps")
    try {
        context.startActivity(mapIntent)
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(context, "Google Maps not found", Toast.LENGTH_SHORT).show()
    }
}

private fun launchSpotify(context: Context) {
    val intent = Intent(Intent.ACTION_MAIN)
    intent.action = Intent.ACTION_MAIN
    intent.addCategory(Intent.CATEGORY_LAUNCHER)
    intent.setPackage("com.spotify.music")
    try {
        context.startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(context, "Spotify not found", Toast.LENGTH_SHORT).show()
    }
}