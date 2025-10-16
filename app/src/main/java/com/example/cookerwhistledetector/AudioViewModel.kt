package com.example.cookerwhistledetector

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.cookerwhistledetector.notifications.NotificationStateRepository
import com.example.cookerwhistledetector.ui.theme.components.SelectOption
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch


class AudioViewModel(application: Application) : AndroidViewModel(application) {
    private val audioProcessor = AudioStreamProcessor()
    private val whistleDetector = WhistleDetector(audioProcessor.getSampleRate())
    val audioPlayer = AudioPlayer(application.applicationContext)

    private val _whistleCount = MutableStateFlow(0)
    val whistleCount = _whistleCount.asStateFlow()

    private val _targetCount = MutableStateFlow(SelectOption<String>(label = "3", value = "3"))
    val targetCount = _targetCount.asStateFlow()

    private val _isListening = MutableStateFlow(false)
    val isListening = _isListening.asStateFlow()

    private val _debugInfo = MutableStateFlow("")
    val debugInfo = _debugInfo.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage = _errorMessage.asStateFlow()

    // Expose the recording state as a StateFlow
    private val _isRecording = MutableStateFlow(false)
    val isRecording = _isRecording.asStateFlow()

    val serviceState = NotificationStateRepository.serviceState

    init {
        println("View model started")
    }


    fun processAudioChunk(audioData: ShortArray) {
        val whistleDetected = whistleDetector.analyzeAudioChunk(audioData)

        if (whistleDetected) {
            viewModelScope.launch {
                _whistleCount.update { it + 1 }
                // Optional: Trigger haptic sound
                // playDetectionFeedback()
            }
        }

        // Update debug info (optional, for testing)
        _debugInfo.value = whistleDetector.getDebugInfo()
    }

    fun startListening() {
        audioProcessor.start(
            scope = viewModelScope,
            onAudioData = { audioData ->
                // Process audio chunk
                processAudioChunk(audioData)
            },
            onError = { error ->
                // Handle error
                _errorMessage.value = error
                _isListening.value = false
            }
        )
        _isListening.update { true }
        _isRecording.update { true }
    }

    fun stopListening() {
        audioProcessor.stop()
        _isRecording.update { false }
        _isListening.value = false
    }

    fun reset() {
        _whistleCount.update { 0 }
    }

    fun updateTargetCount(targetCount: SelectOption<String>) {
        _targetCount.value = targetCount
    }

    fun increaseCount() {
        _whistleCount.value = _whistleCount.value + 1
    }

    // Ensure resources are released when the ViewModel is cleared
    override fun onCleared() {
        super.onCleared()
        println("View model destroyed")
        audioProcessor.stop()
    }
}