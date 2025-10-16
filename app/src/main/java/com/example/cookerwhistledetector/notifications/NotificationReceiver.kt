package com.example.cookerwhistledetector.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.cookerwhistledetector.CookerWhistleDetectorService

class NotificationReceiver : BroadcastReceiver() {
    companion object {
        const val STOP = "STOP"
    }

    override fun onReceive(context: Context?, intent: Intent?) {
        println("NEW_INTENT ${intent?.action}")
        if (intent?.action == STOP) {
            NotificationStateRepository.updateServiceState(CookerWhistleDetectorService.ServiceState.STOP_REQUESTED)
        }
    }
}