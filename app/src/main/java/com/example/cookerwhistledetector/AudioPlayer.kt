package com.example.cookerwhistledetector

import android.content.Context
import android.media.MediaPlayer

class AudioPlayer(val context: Context) {
    var player: MediaPlayer? = null

    fun play() {
        MediaPlayer.create(context, R.raw.mixkit_alert_alarm).apply {
            player = this
            start()
        }
        player?.isLooping = true
    }

    fun stop() {
        player?.stop()
        player?.release()
        player = null
    }
}