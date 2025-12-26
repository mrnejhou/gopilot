package com.example.gopilotv3.ui.screens.stats

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.gopilotv3.domain.repository.ObdRepository
import com.example.gopilotv3.util.RunLogManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class TimerState {
    READY, RUNNING, FINISHED
}

data class PerformanceRun(
    val currentTime: Float = 0f,
    val bestTime: Float = 0f,
    val lastTime: Float = 0f,
    val state: TimerState = TimerState.READY
)

class StatsViewModel(
    application: Application,
    private val repository: ObdRepository
) : AndroidViewModel(application) {

    private val runLogManager = RunLogManager(application)

    // State Holders for different metrics
    private val _zeroToHundred = MutableStateFlow(PerformanceRun())
    val zeroToHundred: StateFlow<PerformanceRun> = _zeroToHundred.asStateFlow()

    private val _quarterMile = MutableStateFlow(PerformanceRun())
    val quarterMile: StateFlow<PerformanceRun> = _quarterMile.asStateFlow()
    
    // Internal tracking variables
    private var lastSpeed = 0f
    private var lastTimestamp = 0L
    private var quarterMileDistance = 0.0 // in meters

    init {
        viewModelScope.launch {
            repository.liveData.collect { data ->
                val currentSpeed = data.speed
                val currentTimestamp = data.timestamp
                
                processZeroToHundred(currentSpeed, currentTimestamp)
                processQuarterMile(currentSpeed, currentTimestamp)

                // Update state for next iteration
                lastSpeed = currentSpeed
                lastTimestamp = currentTimestamp
            }
        }
    }

    private fun processZeroToHundred(speed: Float, timestamp: Long) {
        val currentState = _zeroToHundred.value
        
        when (currentState.state) {
            TimerState.READY -> {
                // Trigger: Speed goes from 0 to >0
                if (lastSpeed == 0f && speed > 0f) {
                    _zeroToHundred.value = currentState.copy(
                        state = TimerState.RUNNING,
                        currentTime = 0f
                    )
                }
            }
            TimerState.RUNNING -> {
                // Update time
                val deltaTime = (timestamp - lastTimestamp) / 1000f // ms to seconds
                val newTime = currentState.currentTime + deltaTime
                
                if (speed >= 100f) {
                    // Finished!
                    val best = if (currentState.bestTime == 0f || newTime < currentState.bestTime) newTime else currentState.bestTime
                    _zeroToHundred.value = currentState.copy(
                        state = TimerState.FINISHED,
                        currentTime = newTime,
                        lastTime = newTime,
                        bestTime = best
                    )
                    runLogManager.saveRunLog("0-100 km/h", newTime)
                } else {
                    // Still running
                    _zeroToHundred.value = currentState.copy(currentTime = newTime)
                }
                
                // Abort if stopped before 100
                if (speed == 0f) {
                     _zeroToHundred.value = currentState.copy(state = TimerState.READY, currentTime = 0f)
                }
            }
            TimerState.FINISHED -> {
                // Auto Reset Logic: Only reset to READY if vehicle stops completely
                if (speed == 0f) {
                    _zeroToHundred.value = currentState.copy(state = TimerState.READY, currentTime = 0f)
                }
            }
        }
    }

    private fun processQuarterMile(speed: Float, timestamp: Long) {
         val currentState = _quarterMile.value
        
        when (currentState.state) {
            TimerState.READY -> {
                if (lastSpeed == 0f && speed > 0f) {
                    quarterMileDistance = 0.0
                    _quarterMile.value = currentState.copy(
                        state = TimerState.RUNNING,
                        currentTime = 0f
                    )
                }
            }
            TimerState.RUNNING -> {
                val deltaTime = (timestamp - lastTimestamp) / 1000f
                val newTime = currentState.currentTime + deltaTime
                
                // Distance Integration: Distance = Speed (m/s) * Time
                // Speed is km/h -> m/s: speed / 3.6
                val speedMs = speed / 3.6
                val distDelta = speedMs * deltaTime
                quarterMileDistance += distDelta
                
                if (quarterMileDistance >= 402.336) { // 400m / 1/4 mile
                    val best = if (currentState.bestTime == 0f || newTime < currentState.bestTime) newTime else currentState.bestTime
                    _quarterMile.value = currentState.copy(
                        state = TimerState.FINISHED,
                        currentTime = newTime,
                        lastTime = newTime,
                        bestTime = best
                    )
                    runLogManager.saveRunLog("0-400m", newTime, "Trap Speed: ${String.format("%.1f", speed)} km/h")
                } else {
                    _quarterMile.value = currentState.copy(currentTime = newTime)
                }

                if (speed == 0f) {
                     _quarterMile.value = currentState.copy(state = TimerState.READY, currentTime = 0f)
                     quarterMileDistance = 0.0
                }
            }
            TimerState.FINISHED -> {
                if (speed == 0f) {
                    _quarterMile.value = currentState.copy(state = TimerState.READY, currentTime = 0f)
                    quarterMileDistance = 0.0
                }
            }
        }
    }
}

class StatsViewModelFactory(
    private val application: Application,
    private val repository: ObdRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(StatsViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return StatsViewModel(application, repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}