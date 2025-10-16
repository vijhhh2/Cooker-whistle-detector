package com.example.cookerwhistledetector

import android.Manifest
import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.PackageManager
import android.os.IBinder
import androidx.annotation.RequiresPermission
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.cookerwhistledetector.notifications.NotificationReceiver
import com.example.cookerwhistledetector.notifications.NotificationStateRepository

class CookerWhistleDetectorService : Service() {
    companion object {
        const val CHANNEL_ID = "cooker-running"
        const val NOTIFICATION_ID = 1
    }

    override fun onBind(intent: Intent?): IBinder? {
        return null
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        println("INTENT ${intent?.action}")
        when (intent?.action) {
            Actions.START.toString() -> start(intent)
            Actions.UPDATE.toString() -> update(intent)
            Actions.STOP.toString() -> stop()
        }
        return super.onStartCommand(intent, flags, startId)
    }

    private fun stop() {
        println("India")
        stopSelf()
    }

    private fun start(intent: Intent?) {
        val targetCount = intent?.getIntExtra("targetCount", 1) ?: 1
        val notification = createNotification("Cooker whistle count: 0/$targetCount")
        startForeground(NOTIFICATION_ID, notification)
        NotificationStateRepository.updateServiceState(ServiceState.STARTED)
    }

    private fun update(intent: Intent?) {
        val targetCount = intent?.getIntExtra("targetCount", 1) ?: 1
        val currentCount = intent?.getIntExtra("currentCount", 0) ?: 0
        val hasPermission = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPermission) {
            updateNotification("Cooker whistle count: $currentCount/$targetCount")
        }
    }

    private fun createNotification(contextString: String): Notification {
        val pendingIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }.let { notificationIntent ->
            PendingIntent.getActivity(this, 0, notificationIntent, PendingIntent.FLAG_IMMUTABLE)
        }

        val stopServiceIntent = Intent(this, NotificationReceiver::class.java).apply {
            action = NotificationReceiver.STOP
        }

        val stopServicePendingIntent = PendingIntent.getBroadcast(
            this, 1, stopServiceIntent,
            PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Listening for cooker whistle")
            .setContentText(contextString)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentIntent(pendingIntent)
            .setOnlyAlertOnce(true)
            .addAction(0, "Stop Service", stopServicePendingIntent)
            .build()
    }

    @RequiresPermission(Manifest.permission.POST_NOTIFICATIONS)
    private fun updateNotification(contextString: String) {
        val notification = createNotification(contextString)
        val notificationManager = NotificationManagerCompat.from(this)
        notificationManager.notify(NOTIFICATION_ID, notification)
    }

//    override fun onTaskRemoved(rootIntent: Intent?) {
//        super.onTaskRemoved(rootIntent)
//        stopSelf()
//    }


    enum class Actions {
        START,
        STOP,
        UPDATE
    }

    enum class ServiceState {
        STARTED,
        STOP_REQUESTED,
        STOPPED
    }
}