package com.example.gopilotv3.ui.screens.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun StatsScreen(
    viewModel: StatsViewModel
) {
    val zeroToHundred by viewModel.zeroToHundred.collectAsState()
    val quarterMile by viewModel.quarterMile.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .background(MaterialTheme.colorScheme.background),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 0-100 km/h Card
        PerformanceCard(
            title = "0 - 100 km/h",
            data = zeroToHundred,
            modifier = Modifier.weight(1f).fillMaxWidth()
        )

        // 0-400 m Card
        PerformanceCard(
            title = "0 - 400 m (Drag)",
            data = quarterMile,
            modifier = Modifier.weight(1f).fillMaxWidth()
        )
    }
}

@Composable
fun PerformanceCard(
    title: String,
    data: PerformanceRun,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // Main Timer
            Text(
                text = String.format("%.2f s", data.currentTime),
                fontSize = 48.sp,
                fontWeight = FontWeight.Bold,
                color = if (data.state == TimerState.RUNNING) Color.Red else MaterialTheme.colorScheme.primary
            )

            // Status Badge
            Text(
                text = when (data.state) {
                    TimerState.READY -> "READY"
                    TimerState.RUNNING -> "RUNNING..."
                    TimerState.FINISHED -> "FINISHED"
                },
                color = when (data.state) {
                    TimerState.READY -> Color.Green
                    TimerState.RUNNING -> Color.Yellow
                    TimerState.FINISHED -> Color.Cyan
                },
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 8.dp)
            )
            
            Spacer(modifier = Modifier.height(16.dp))

            // Stats Footer
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Last", style = MaterialTheme.typography.bodySmall)
                    Text(String.format("%.2f", data.lastTime), style = MaterialTheme.typography.titleMedium)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Best", style = MaterialTheme.typography.bodySmall)
                    Text(String.format("%.2f", data.bestTime), style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}