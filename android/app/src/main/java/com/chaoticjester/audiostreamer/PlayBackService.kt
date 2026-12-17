package com.chaoticjester.audiostreamer

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat

class PlayBackService : Service() {
    private val CHANNEL_ID = "playback"

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Playback",
                NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)

        }
        Log.d("PcSpeaker", "PlayBackService is created.")
    }
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("AudioStreamer")
            .setContentText("Playing audio from PC")
            .setSmallIcon(android.R.drawable.ic_media_play)   // ไอคอนเล็ก (บังคับต้องมี)
            .setOngoing(true)                                  // ปัดทิ้งไม่ได้
            .build()
        ServiceCompat.startForeground(this, 1, notification,
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        Receiver.startReceiver()
        Log.d("PcSpeaker", "PlayBackService is started.")
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        Receiver.stopReceiver()
        Log.d("PcSpeaker", "PlayBackService is destroyed.")
    }
}