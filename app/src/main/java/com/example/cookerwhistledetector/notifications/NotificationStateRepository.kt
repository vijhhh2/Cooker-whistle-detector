package com.example.cookerwhistledetector.notifications

import com.example.cookerwhistledetector.CookerWhistleDetectorService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow



object NotificationStateRepository {
    private val _serviceState = MutableStateFlow(CookerWhistleDetectorService.ServiceState.STOPPED)
    val serviceState = _serviceState.asStateFlow()

    fun updateServiceState(serviceState: CookerWhistleDetectorService.ServiceState) {
        _serviceState.value = serviceState
    }
}