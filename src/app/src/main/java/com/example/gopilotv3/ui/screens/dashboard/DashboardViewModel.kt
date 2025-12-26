package com.example.gopilotv3.ui.screens.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.gopilotv3.domain.repository.ObdRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class DashboardViewModel(
    private val repository: ObdRepository
) : ViewModel() {

    // SharingStarted.Eagerly ensures the flow is active immediately, solving the UI label issue
    val isRealConnection: StateFlow<Boolean> = repository.isRealConnection
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val rpm: StateFlow<Float> = repository.liveData
        .map { it.rpm }
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0f)

    val speed: StateFlow<Float> = repository.liveData
        .map { it.speed }
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0f)

    val voltage: StateFlow<Float> = repository.liveData
        .map { it.voltage }
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0f)

    val boost: StateFlow<Float> = repository.liveData
        .map { it.boost }
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0f)

    // Function to handle clean exit from the dashboard
    fun disconnectAndReset() {
        repository.disconnect()
        // repository.stopDataStream() is usually called within disconnect or onCleared
    }

    override fun onCleared() {
        super.onCleared()
        repository.stopDataStream()
    }
}

class DashboardViewModelFactory(private val repository: ObdRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(DashboardViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return DashboardViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}