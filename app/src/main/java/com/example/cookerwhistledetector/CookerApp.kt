package com.example.cookerwhistledetector

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context

class CookerApp : Application() {
    override fun onCreate() {
        super.onCreate()
        val channel = NotificationChannel(
            "cooker-running",
            "Cooker whistle detector channel",
            NotificationManager.IMPORTANCE_HIGH
        )

        val notificationManager =
            getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.createNotificationChannel(channel)
    }
}