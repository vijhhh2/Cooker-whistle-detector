package com.example.cookerwhistledetector

import android.media.AudioFormat
import android.media.AudioRecord
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Instrumented test, which will execute on an Android device.
 *
 * See [testing documentation](http://d.android.com/tools/testing).
 */
@RunWith(AndroidJUnit4::class)
class ExampleInstrumentedTest {
    @Test
    fun useAppContext() {
        // Context of the app under test.
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        val whistleDetector = WhistleDetector()
        val bufferSize = AudioRecord.getMinBufferSize(
            44100, AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ) * 2
        val rawAudio = appContext.resources.openRawResource(R.raw.pressure_cooker_whitles_1_45)
        rawAudio.use { inputStream ->
            val audioBuffer = ByteArray(bufferSize / 2)
            var bytesRead: Int
            while (inputStream.read(audioBuffer).also { bytesRead = it } != -1) {
                val actualData = if (bytesRead < audioBuffer.size) {
                    audioBuffer.copyOfRange(0, bytesRead)
                } else {
                    audioBuffer
                }
                val shortData = convertByteArrayToShort(actualData)
                val whistleDetected = whistleDetector.analyzeAudioChunk(shortData)
                println("Read $bytesRead bytes. Is whistle $whistleDetected")
            }
        }
        assertEquals("com.example.cookerwhistledetector", appContext.packageName)
    }

    fun convertByteArrayToShort(byteArray: ByteArray): ShortArray {
        // Ensure the byte array has an even number of elements for pairing
        if (byteArray.size % 2 != 0) {
            throw IllegalArgumentException("ByteArray size must be even to convert to ShortArray.")
        }

        val shortArray = ShortArray(byteArray.size / 2)
        for (i in shortArray.indices) {
            val byte1 = byteArray[i * 2].toUByte().toInt() // Least significant
            val byte2 = byteArray[i * 2 + 1].toUByte().toInt() // Most significant
            // Combine bytes into a short, assuming little-endian order (byte2 << 8 | byte1)
            shortArray[i] = ((byte2 shl 8) or byte1).toShort()
        }

        return shortArray
    }
}