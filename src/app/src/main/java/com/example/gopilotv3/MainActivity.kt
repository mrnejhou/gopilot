package com.example.gopilotv3

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.gopilotv3.data.bluetooth.BluetoothController
import com.example.gopilotv3.data.repository.ObdRepositoryImpl
import com.example.gopilotv3.data.wifi.WifiController
import com.example.gopilotv3.domain.repository.ObdRepository
import com.example.gopilotv3.ui.components.ConsoleButton
import com.example.gopilotv3.ui.components.DeveloperConsoleOverlay
import com.example.gopilotv3.ui.navigation.Screen
import com.example.gopilotv3.ui.screens.bluetooth.BluetoothModeScreen
import com.example.gopilotv3.ui.screens.dashboard.DashboardPager
import com.example.gopilotv3.ui.screens.home.HomeScreen
import com.example.gopilotv3.ui.screens.splash.SplashScreen
import com.example.gopilotv3.ui.screens.wifi.WifiModeScreen
import com.example.gopilotv3.ui.theme.GoPilotV3Theme
import com.example.gopilotv3.util.LogManager

class MainActivity : ComponentActivity() {
    
    private lateinit var obdRepository: ObdRepository
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Initialize Logger
        LogManager.init(this)
        
        val bluetoothController = BluetoothController(this)
        val wifiController = WifiController(this)
        obdRepository = ObdRepositoryImpl(this, bluetoothController, wifiController)
        
        enableEdgeToEdge()
        setContent {
            GoPilotV3Theme {
                val navController = rememberNavController()
                var isConsoleOpen by remember { mutableStateOf(false) }

                DeveloperConsoleOverlay(
                    isConsoleOpen = isConsoleOpen,
                    onClose = { isConsoleOpen = false }
                ) {
                    Scaffold(
                        modifier = Modifier.fillMaxSize(),
                        floatingActionButton = {
                            if (!isConsoleOpen) { 
                                ConsoleButton(onClick = { isConsoleOpen = true })
                            }
                        }
                    ) { innerPadding ->
                        Box(modifier = Modifier.padding(innerPadding)) {
                            NavHost(
                                navController = navController,
                                startDestination = Screen.Splash.route
                            ) {
                                composable(Screen.Splash.route) {
                                    SplashScreen(
                                        onNavigateToHome = {
                                            navController.navigate(Screen.Home.route) {
                                                popUpTo(Screen.Splash.route) { inclusive = true }
                                            }
                                        }
                                    )
                                }
                                composable(Screen.Home.route) {
                                    HomeScreen(
                                        onNavigateToBluetooth = { navController.navigate(Screen.BluetoothMode.route) },
                                        onNavigateToWifi = { navController.navigate(Screen.WifiMode.route) },
                                        onNavigateToSimulation = { 
                                            obdRepository.startDataStream()
                                            navController.navigate(Screen.Dashboard.route) 
                                        }
                                    )
                                }
                                composable(Screen.BluetoothMode.route) {
                                    BluetoothModeScreen(onConnect = {
                                        navController.navigate(Screen.Dashboard.route)
                                    })
                                }
                                composable(Screen.WifiMode.route) {
                                    WifiModeScreen(onConnect = {
                                        navController.navigate(Screen.Dashboard.route)
                                    })
                                }
                                composable(Screen.Dashboard.route) {
                                    DashboardPager(
                                        obdRepository = obdRepository,
                                        navController = navController
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}