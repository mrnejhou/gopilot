package com.example.gopilotv3.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.gopilotv3.util.LogManager

// Deprecated: Using LogManager.logs instead
object ConsoleLogger {
    fun log(message: String) {
        LogManager.log(message)
    }
    val logs = LogManager.logs
}

@Composable
fun DeveloperConsoleOverlay(
    isConsoleOpen: Boolean,
    onClose: () -> Unit,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    
    Box(modifier = Modifier.fillMaxSize()) {
        // Main Content
        content()

        // Console Overlay
        AnimatedVisibility(
            visible = isConsoleOpen,
            modifier = Modifier
                .zIndex(200f)
                .align(Alignment.BottomCenter),
            enter = slideInVertically(initialOffsetY = { it }),
            exit = slideOutVertically(targetOffsetY = { it })
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp),
                color = Color.Black.copy(alpha = 0.95f),
                contentColor = Color.Green,
                shadowElevation = 8.dp
            ) {
                Column(modifier = Modifier.padding(8.dp)) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Developer Console",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White
                        )
                        Row {
                            // Share Button
                            IconButton(onClick = { LogManager.shareLogs(context) }) {
                                Icon(Icons.Default.Share, contentDescription = "Share Logs", tint = Color.Yellow)
                            }
                            // Close Button
                            IconButton(onClick = onClose) {
                                Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.Red)
                            }
                        }
                    }
                    HorizontalDivider(color = Color.Gray)
                    
                    // Log List
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        reverseLayout = true
                    ) {
                        items(LogManager.logs) { log ->
                            Text(
                                text = log,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ConsoleButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 40.dp, end = 16.dp)
            .zIndex(100f),
        contentAlignment = Alignment.TopEnd
    ) {
        FloatingActionButton(
            onClick = onClick,
            modifier = modifier.size(48.dp),
            containerColor = MaterialTheme.colorScheme.tertiaryContainer
        ) {
            Icon(Icons.Default.Terminal, contentDescription = "Open Console")
        }
    }
}