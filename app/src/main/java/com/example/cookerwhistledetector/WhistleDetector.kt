package com.example.cookerwhistledetector

import org.jtransforms.fft.DoubleFFT_1D
import kotlin.math.pow
import kotlin.math.sqrt

class WhistleDetector(
    private val sampleRate: Int = 44100
) {
    private val TAG = "WhistleDetector"

    // Whistle characteristics
    private val whistleFreqMin = 4000.0 // Hz - minimum whistle frequency
    private val whistleFreqMax = 10000.0 // Hz - maximum whistle frequency
    private val energyThreshold = 50.0  // Minimum energy level
    private val minWhistleDuration = 2000 // ms - minimum whistle duration
    private val maxWhistleGap = 200 // ms - max gap within same whistle
    private val cooldownPeriod = 12000 // ms - time between separate whistles

    // State tracking
    private var whistleStartTime = 0L
    private var lastWhistleTime = 0L
    private var lastDetectionTime = 0L
    private var isWhistling = false
    private var consecutiveDetections = 0
    private val minConsecutiveDetections = 5 // Require 5 consecutive positive detections

    // FFT Processor
    private var fft: DoubleFFT_1D? = null
    private var fftSize = 0

    /**
     * Analyzes an audio chunk and returns true if a complete whistle is detected
     * @param audioData Raw PCM audio samples (16-bit)
     * @return true if a whistle was just detected and counted
     */
    fun analyzeAudioChunk(audioData: ShortArray): Boolean {
        val currentTime = System.currentTimeMillis()

        // Check if we are in cooldown period
        if (currentTime - lastWhistleTime < cooldownPeriod) {
            return false
        }

        // 1. Calculate energy level (quick check before expensive FFT)
        val energy = calculateEnergy(audioData)
        if (energy < energyThreshold) {
            handleNoDetection(currentTime)
            return false
        }

        // 2. Perform FFT and frequency analysis
        val dominantFreq = getDominantFrequency(audioData)

        // 3. Check if frequency is in whistle range
        val isWhistleFrequency = dominantFreq in whistleFreqMin..whistleFreqMax

        if (isWhistleFrequency) {
            return handleDetection(currentTime)
        } else {
            handleNoDetection(currentTime)
            return false
        }
    }

    /**
     * Calculates the energy (RMS) of the audio signal
     */
    private fun calculateEnergy(audioData: ShortArray): Double {
        var sum = 0.0
        for (sample in audioData) {
            sum += (sample.toDouble() / 32768.0).pow(2) // Normalize to [-1, 1]
        }
        val rms = sqrt(sum / audioData.size)
        return rms * 1000 // Scale for easier threshold
    }

    /**
     * Perform FFT and returns the dominant frequency in Hz
     */
    private fun getDominantFrequency(audioData: ShortArray): Double {
        // Determine FFT size (power of 2)
        val size = nextPowerOfTwo(audioData.size)

        // Initialize FFT if needed of size changed
        if (fft == null || fftSize != size) {
            fftSize = size
            fft = DoubleFFT_1D(size.toLong())
        }

        // Prepare data for FFT (convert to double and apply window)
        val fftData = DoubleArray(size * 2) // Complex format: [real, imag, real, imag, ...]

        // Copy audio data and apply Hamming window
        for (i in audioData.indices) {
            val windowValue = hammingWindow(i, audioData.size)
            fftData[i * 2] = (audioData[i].toDouble() / 32768.0) * windowValue
            fftData[i * 2 + 1] = 0.0 // Imaginary part is 0
        }

        // Zero-pad remaining
        for (i in audioData.size until size) {
            fftData[i * 2] = 0.0
            fftData[i * 2 + 1] = 0.0
        }

        // Perform FFT
        fft?.complexForward(fftData)

        // Calculate magnitudes spectrum
        val magnitudes = DoubleArray(size / 2)
        for (i in 0 until size / 2) {
            val real = fftData[i * 2]
            val img = fftData[i * 2 + 1]
            magnitudes[i] = sqrt(real * real + img * img)
        }

        // Find dominant frequency in whistle range
        return findPeakFrequency(magnitudes)
    }

    /**
     * Finds the frequency with maximum magnitude in the whistle range
     */
    private fun findPeakFrequency(magnitudes: DoubleArray): Double {
        val freqResolution = sampleRate.toDouble() / (magnitudes.size * 2)

        // Convert frequency range to bin indices
        val minBin = (whistleFreqMin / freqResolution).toInt()
        val maxBin = (whistleFreqMax / freqResolution).toInt().coerceAtMost(magnitudes.size - 1)

        // Find peak in whistle frequency range
        var maxMagnitude = 0.0
        var peakBin = 0

        for (i in minBin..maxBin) {
            if (magnitudes[i] > maxMagnitude) {
                maxMagnitude = magnitudes[i]
                peakBin = i
            }
        }

        // Check if peak is significant
        val avgMagnitude = magnitudes.slice(minBin..maxBin).average()
        if (maxMagnitude < avgMagnitude * 2.0) {
            return 0.0 // No significant peak
        }

        // Convert bin to frequency
        return peakBin * freqResolution
    }

    /**
     * Handles when no whistle is detected in current chunk
     */
    private fun handleNoDetection(currentTime: Long) {
        consecutiveDetections = 0
        if (isWhistling) {
            // Check if gap is too long (whistle ended prematurely)
            val timeSinceLastDetection = currentTime - lastDetectionTime
            if (timeSinceLastDetection > maxWhistleGap) {
                // Whistle ended without meeting duration requirement
                resetState()
            }
        }
    }

    /**
     * Handles a positive whistle detection
     */
    private fun handleDetection(currentTime: Long): Boolean {
        consecutiveDetections++

        if (!isWhistling) {
            // Check if we have enough consecutive detections
            if (consecutiveDetections >= minConsecutiveDetections) {
                isWhistling = true
                whistleStartTime = currentTime
            }
        } else {
            // Update last detection time (whistle is continuing)
            lastDetectionTime = currentTime

            // Check if whistle has lasted long enough
            lastDetectionTime = currentTime

            // Check if whistle has lasted long enough
            val whistleDuration = currentTime - whistleStartTime
            if (whistleDuration >= minWhistleDuration) {
                // Valid whistle detected! Count it
                lastWhistleTime = currentTime
                resetState()
                return true // Signal that whistle was counted
            }
        }

        lastDetectionTime = currentTime
        return false
    }

    /**
     * Reset detection stats
     */
    private fun resetState() {
        isWhistling = false
        whistleStartTime = 0
        lastDetectionTime = 0
        consecutiveDetections = 0
    }

    /**
     * Hamming window function to reduce spectral leakage
     */
    private fun hammingWindow(n: Int, size: Int): Double {
        return 0.54 - 0.46 * kotlin.math.cos(2.0 * Math.PI * n / (size - 1))
    }

    /**
     * Finds next power of 2 (required for FFT)
     */
    private fun nextPowerOfTwo(n: Int): Int {
        var power = 1
        while (power < n) {
            power *= 2
        }
        return power
    }

    /**
     * Updates detection parameters dynamically
     */
    fun updateParameters(
        minFreq: Double? = null,
        maxFreq: Double? = null,
        sensitivity: Float? = null // 0.0 to 1.0
    ) {
        minFreq?.let {
            whistleFreqMin.let { /* update if needed */ }
        }
        maxFreq?.let {
            whistleFreqMax.let { /* update if needed */ }
        }
        sensitivity?.let {
            // Adjust energy threshold based on sensitivity
            // Lower sensitivity = higher threshold
            energyThreshold.let { threshold ->
                // energyThreshold = 100.0 * (1.0 - it)
            }
        }
    }

    /**
     * Get current detection state for debugging
     */
    fun getDebugInfo(): String {
        return """
            Whistling: $isWhistling
            Consecutive: $consecutiveDetections
            Duration: ${if (isWhistling) System.currentTimeMillis() - whistleStartTime else 0}ms
            Cooldown remaining: ${
            maxOf(
                0,
                cooldownPeriod - (System.currentTimeMillis() - lastWhistleTime)
            )
        }ms
        """.trimIndent()
    }

}