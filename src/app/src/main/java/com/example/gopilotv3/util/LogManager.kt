package com.example.gopilotv3.util

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.mutableStateListOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileWriter
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object LogManager {
    // UI State for the Developer Console
    val logs = mutableStateListOf<String>()
    
    private var logFile: File? = null
    private val scope = CoroutineScope(Dispatchers.IO)

    fun init(context: Context) {
        try {
            // Stores logs in app-specific external storage (No permissions needed)
            val dir = context.getExternalFilesDir(android.os.Environment.DIRECTORY_DOCUMENTS)
            if (dir != null && !dir.exists()) {
                dir.mkdirs()
            }
            logFile = File(dir, "app_debug_log.txt")
            
            log("=== APP SESSION START: ${SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())} ===")
            
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun log(message: String) {
        val timestamp = SimpleDateFormat("HH:mm:ss.SSS", Locale.US).format(Date())
        val formattedMsg = "[$timestamp] $message"

        // 1. Add to In-Memory List (for UI)
        CoroutineScope(Dispatchers.Main).launch {
            logs.add(0, formattedMsg)
            if (logs.size > 200) logs.removeLast()
        }

        // 2. Write to File - IO Thread
        scope.launch {
            try {
                logFile?.let { file ->
                    // Use append=true to keep history
                    val writer = FileWriter(file, true)
                    writer.append(formattedMsg).append("\n")
                    writer.flush() // Critical: Flush immediately to disk
                    writer.close()
                }
            } catch (e: IOException) {
                e.printStackTrace()
            }
        }
    }
    
    fun getLogContent(): String {
        return try {
            logFile?.readText() ?: "Log file not created."
        } catch (e: Exception) {
            "Error reading log file: ${e.message}"
        }
    }
    
    fun shareLogs(context: Context) {
        scope.launch {
            val content = getLogContent()
            with(Dispatchers.Main) {
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, "GoPilot V3 Debug Logs")
                    putExtra(Intent.EXTRA_TEXT, content)
                }
                val chooser = Intent.createChooser(intent, "Share Logs via")
                chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(chooser)
            }
        }
    }
}