package com.example.cookerwhistledetector.ui.theme.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap

@Composable
fun WaveFormChart(
    amplitudes: List<Float>,
    modifier: Modifier = Modifier
) {
    Canvas(modifier  = modifier) {
        val canvasWidth = size.width
        val canvasHeight = size.height
        val centerY  = canvasHeight / 2

        val spacing = canvasWidth / amplitudes.size
        amplitudes.forEachIndexed { index, amplitude ->
            val x = index * spacing
            val lineHeight = amplitude * centerY
            drawLine(
                color = Color(0xFF6C63FF),
                start = Offset(x = x, y = centerY - lineHeight),
                end = Offset(x = x, y = centerY + lineHeight),
                strokeWidth = 4.0f,
                cap = StrokeCap.Round
            )
        }
    }
}