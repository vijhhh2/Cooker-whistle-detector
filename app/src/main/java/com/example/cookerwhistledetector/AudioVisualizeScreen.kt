package com.example.cookerwhistledetector

import android.content.Context
import androidx.annotation.RawRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.example.cookerwhistledetector.ui.theme.components.WaveFormChart
import java.nio.ByteBuffer
import java.nio.ByteOrder

@Composable
fun AudioVisualizeScreen(navController: NavHostController, context: Context) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxSize()
    ) {
        val audioData = readAudioFile(context, R.raw.pressure_cooker_whitles_1_45)
//        if (audioData == null || audioData.isEmpty()) {
//            return
//        }
        val parsedData = audioData?.let {
            parseWavData(it)
        }
        val downSampled = parsedData?.let {
            downSampleAudio(it, 500)
        }
        println("Parsed size ${parsedData?.size} \nDownsampled Size ${downSampled?.size}")
        Text("Hello AudioVisualize Screen")
        Box(modifier = Modifier
            .fillMaxSize()
            .padding(16.dp), contentAlignment = Alignment.Center) {
            WaveFormChart(
                amplitudes = downSampled ?: emptyList(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp)
            )
        }
    }
}

fun readAudioFile(context: Context, @RawRes resId: Int): ByteArray? {
    val inputStream = context.resources.openRawResource(R.raw.pressure_cooker_whitles_1_45)
    return try {
        inputStream.use { inputStream ->
            inputStream.readBytes()
        }
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }
}

fun parseWavData(wavData: ByteArray): List<Float> {
    val headerSize = 44;
    val header = wavData.slice(0..43)
    val fmt = String(header.slice(0..3).toByteArray(), Charsets.UTF_8)
    val size = ByteBuffer.wrap(header.slice(4..7).toByteArray())
        .also { it.order(ByteOrder.LITTLE_ENDIAN) }.int - 8
    val fileType = String(header.slice(8..11).toByteArray(), Charsets.UTF_8)
    val fileTypeFmt = String(header.slice(12..15).toByteArray(), Charsets.UTF_8)
    val formatSubchunk = ByteBuffer.wrap(header.slice(16..19).toByteArray())
        .also { it.order(ByteOrder.LITTLE_ENDIAN) }.int
    val audioFormat = ByteBuffer.wrap(header.slice(20..21).toByteArray())
        .also { it.order(ByteOrder.LITTLE_ENDIAN) }.short.toUShort()
    val channels = ByteBuffer.wrap(header.slice(22..23).toByteArray())
        .also { it.order(ByteOrder.LITTLE_ENDIAN) }.short.toUShort()
    val sampleRate = ByteBuffer.wrap(header.slice(24..27).toByteArray())
        .also { it.order(ByteOrder.LITTLE_ENDIAN) }.int
    val byteRate = ByteBuffer.wrap(header.slice(28..31).toByteArray())
        .also { it.order(ByteOrder.LITTLE_ENDIAN) }.int
    val blockAlign = ByteBuffer.wrap(header.slice(32..33).toByteArray())
        .also { it.order(ByteOrder.LITTLE_ENDIAN) }.short.toUShort()
    val bitsPerSample = ByteBuffer.wrap(header.slice(34..35).toByteArray())
        .also { it.order(ByteOrder.LITTLE_ENDIAN) }.short.toUShort()
    val data = String(header.slice(36..39).toByteArray(), Charsets.UTF_8)
    val audioDataSize = ByteBuffer.wrap(header.slice(40..43).toByteArray())
        .also { it.order(ByteOrder.LITTLE_ENDIAN) }.short.toUShort()
    println(
        """Format $fmt 
Size $size 
File type $fileType 
Fmt $fileTypeFmt 
Fmt Subchunk $formatSubchunk 
Audio Format $audioFormat 
Channels $channels 
Sample Rate $sampleRate
Byte Rate $byteRate
Block Align $blockAlign
Bits Per Sample $bitsPerSample
Data $data
Audio Data Size $audioDataSize"""
    )

    if (wavData.size <= headerSize) {
        return emptyList()
    }

    val amplitudes = mutableListOf<Float>()

    val byteBuffer = ByteBuffer.wrap(wavData, headerSize, wavData.size - headerSize).order(
        ByteOrder.LITTLE_ENDIAN
    )

    while (byteBuffer.hasRemaining()) {
        try {
            val shortSample = byteBuffer.short
            val floatSample = shortSample / 32767.0f
            amplitudes.add(floatSample)
        } catch (e: java.nio.BufferUnderflowException) {
            break
        }
    }
    return amplitudes
}

fun downSampleAudio(fullAmplitudes: List<Float>, targetSize: Int): List<Float> {
    if (fullAmplitudes.size < targetSize) return fullAmplitudes

    val downSampledAmplitudes = mutableListOf<Float>()
    val bucketSize = fullAmplitudes.size / targetSize

    for (i in 0 until targetSize) {
        val bucketStart = i * bucketSize
        val bucketEnd = bucketStart + bucketSize
        val bucket = fullAmplitudes.subList(bucketStart, bucketEnd)
        val peak = bucket.maxByOrNull { kotlin.math.abs(it) } ?: 0.0f
        downSampledAmplitudes.add(peak)
    }
    return downSampledAmplitudes
}
