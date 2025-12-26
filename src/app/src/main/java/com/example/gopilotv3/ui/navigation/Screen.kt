package com.example.gopilotv3.ui.navigation

sealed class Screen(val route: String) {
    data object Splash : Screen("splash")
    data object Home : Screen("home") // Setup & Mode Selection
    data object BluetoothMode : Screen("bluetooth_mode")
    data object WifiMode : Screen("wifi_mode")
    data object Dashboard : Screen("dashboard")
    data object Stats : Screen("stats")
}