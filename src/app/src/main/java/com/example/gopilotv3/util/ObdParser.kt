package com.example.gopilotv3.util

import com.example.gopilotv3.domain.model.ObdData
import java.util.regex.Pattern

object ObdParser {

    // Common ELM327 non-data responses to ignore
    private val busyMessages = setOf(
        "SEARCHING", "UNABLE", "STOPPED", "NO DATA", "CAN ERROR", "BUS INIT", "?"
    )

    /**
     * Checks if the response is a status message instead of data.
     */
    private fun isBusyOrError(rawResponse: String): Boolean {
        return busyMessages.any { rawResponse.contains(it, ignoreCase = true) }
    }

    /**
     * Main parser for PID responses (RPM, Speed, Boost, etc.).
     */
    fun parse(obdData: ObdData, rawResponse: String): ObdData {
        if (isBusyOrError(rawResponse)) {
            return obdData // Return original data, do not attempt to parse
        }

        val cleanResponse = rawResponse.replace(">", "").trim()
        val parts = cleanResponse.split("\\s+".toRegex()) // Robust split by any whitespace

        // Standard PID responses start with "41"
        if (parts.size < 3 || parts[0] != "41") {
            return obdData // Not a valid PID response we can handle here
        }

        return when (parts[1]) {
            "0C" -> { // RPM
                if (parts.size >= 4) obdData.copy(rpm = parseRpm(parts[2], parts[3])) else obdData
            }
            "0D" -> { // Speed
                if (parts.size >= 3) obdData.copy(speed = parseSpeed(parts[2])) else obdData
            }
            "0B" -> { // Manifold Absolute Pressure (for Boost)
                if (parts.size >= 3) obdData.copy(boost = parseBoost(parts[2])) else obdData
            }
            else -> obdData // PID not supported by this parser
        }
    }

    /**
     * Safely parses voltage from various string formats using Regex.
     * Handles formats like "13.1V", ">13.1V", "13.1", "13.1V\r\n".
     */
    fun parseVoltage(rawResponse: String): Float? {
        if (isBusyOrError(rawResponse)) {
            return null
        }
        
        // This Regex finds the first number (integer or decimal) in the string.
        val pattern = Pattern.compile("[0-9]+(\\.[0-9]+)?")
        val matcher = pattern.matcher(rawResponse)

        return if (matcher.find()) {
            matcher.group(0)?.toFloatOrNull()
        } else {
            null
        }
    }

    private fun parseRpm(hexA: String, hexB: String): Float {
        return try {
            val a = hexA.toInt(16)
            val b = hexB.toInt(16)
            ((a * 256) + b) / 4f
        } catch (e: Exception) { 0f }
    }

    private fun parseSpeed(hexA: String): Float {
        return try {
            hexA.toInt(16).toFloat()
        } catch (e: Exception) { 0f }
    }

    private fun parseBoost(hexA: String): Float {
        return try {
            val mapInKpa = hexA.toInt(16)
            val boostInBar = (mapInKpa / 100.0f) - 1.0f
            if (boostInBar < 0) 0f else boostInBar
        } catch (e: Exception) { 0f }
    }
}