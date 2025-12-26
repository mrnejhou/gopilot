package com.example.gopilotv3.util

import android.content.Context
import android.os.Environment
import com.example.gopilotv3.ui.components.ConsoleLogger
import java.io.File
import java.io.FileWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class RunLogManager(private val context: Context) {

    fun saveRunLog(runType: String, timeSeconds: Float, extraInfo: String = "") {
        try {
            // Using App External Storage (No Permissions needed for Android 10+)
            // Path: /Android/data/com.example.gopilotv3/files/Documents/RunLogs.txt
            val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS)
            if (dir != null && !dir.exists()) {
                dir.mkdirs()
            }

            val file = File(dir, "RunLogs.txt")
            val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
            
            val logEntry = "[$timestamp] Type: $runType | Time: ${String.format("%.2f", timeSeconds)}s | $extraInfo\n"
            
            FileWriter(file, true).use { writer ->
                writer.append(logEntry)
            }
            
            ConsoleLogger.log("Run saved: $runType in ${String.format("%.2f", timeSeconds)}s")
            
        } catch (e: Exception) {
            ConsoleLogger.log("Failed to save run log: ${e.message}")
        }
    }
}