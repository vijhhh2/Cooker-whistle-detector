package com.example.cookerwhistledetector

import android.Manifest
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.MediaRecorder
import android.util.Log
import androidx.core.app.ActivityCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.yield

class AudioStreamProcessor() {
    // A tag for logging
    private val TAG = "AudioStreamProcessor"

    // Configuration for the audio recorder
    private val AUDIO_SOURCE = MediaRecorder.AudioSource.MIC
    private val SAMPLE_RATE = 44100 // Common sample rate
    private val CHANNEL_CONFIG = AudioFormat.CHANNEL_IN_MONO
    private val AUDIO_FORMAT = AudioFormat.ENCODING_PCM_16BIT


    private var audioRecord: AudioRecord? = null
    private var bufferSize = 0
    private var recordingJob: Job? = null

    init {
        bufferSize = AudioRecord.getMinBufferSize(SAMPLE_RATE, CHANNEL_CONFIG, AUDIO_FORMAT)
    }

    fun start(scope: CoroutineScope, onAudioData: (ShortArray) -> Unit, onError: ((String) -> Unit)?) {
        if (recordingJob?.isActive == true) {
            Log.w(TAG, "Recording is already active.")
            onError?.invoke("Already recording")
            return
        }

        if (bufferSize == AudioRecord.ERROR_BAD_VALUE || bufferSize == AudioRecord.ERROR) {
            Log.w(TAG, "Audio configuration not supported")
            onError?.invoke("Audio configuration not supported")
            return
        }

        try {
            val minBufferSize = bufferSize * 2;

            // Initialize AudioRecord
            audioRecord =
                AudioRecord(AUDIO_SOURCE, SAMPLE_RATE, CHANNEL_CONFIG, AUDIO_FORMAT, minBufferSize);

            // Verify AudioRecord was initialized properly
            if (audioRecord?.state != AudioRecord.STATE_INITIALIZED) {
                Log.w(TAG, "Failed to initialize AudioRecord")
                audioRecord?.release()
                audioRecord = null
                return
            }

            recordingJob = scope.launch(Dispatchers.IO) {
                Log.w(TAG, "Recording started.")
                audioRecord?.startRecording()
                processAudioStream(this, minBufferSize, onAudioData, onError)
            }
        } catch (e: SecurityException) {
            onError?.invoke("Missing Record Audio Permission")
        } catch (e: Exception) {
            onError?.invoke("Failed to start recording: ${e.message}")
        }

    }

    private suspend fun processAudioStream(
        scope: CoroutineScope,
        bufferSize: Int,
        onAudioData: (ShortArray) -> Unit,
        onError: ((String) -> Unit)?
    ) {
        val audioBuffer = ShortArray(bufferSize / 2)
        while (scope.isActive) {
            val readResult = audioRecord?.read(audioBuffer, 0, audioBuffer.size) ?: 0
            try {
                when {
                    readResult == AudioRecord.ERROR_INVALID_OPERATION -> {
                        Log.w(TAG, "Invalid operation")
                        break
                    }

                    readResult == AudioRecord.ERROR_BAD_VALUE -> {
                        Log.w(TAG, "Bad value error")
                        break
                    }

                    readResult > 0 -> {
                        // Successfully read data - process it
                        // Only pass the actual data read (might be less than buffer size)
                        val actualData = if (readResult < audioBuffer.size) {
                            audioBuffer.copyOfRange(0, readResult)
                        } else {
                            audioBuffer
                        }
                        // Send to callback for processing
                        // println(actualData.toString())
                        withContext(Dispatchers.Default) {
                            onAudioData(actualData)
                        }
                    }
                }

                // Small yield to prevent blocking
                yield()
            } catch (e: Exception) {
                onError?.invoke("Error reading audio: ${e.message}")
            }
        }
    }

    fun stop() {
        if (recordingJob?.isActive == false) {
            Log.w(TAG, "Recording is not active or already stopped.")
            return
        }

        recordingJob?.cancel()
        recordingJob = null
        audioRecord?.apply {
            if (recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                stop()
            }
            release()
        }
        audioRecord = null
        Log.d(TAG, "Recording stopped and resources released.")
    }

    fun getSampleRate(): Int {
        return SAMPLE_RATE
    }
}