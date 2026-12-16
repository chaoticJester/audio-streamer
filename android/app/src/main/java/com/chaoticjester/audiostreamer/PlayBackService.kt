package com.chaoticjester.audiostreamer

import android.app.Service
import android.content.Intent
import android.os.IBinder
import android.util.Log

class PlayBackService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null
    override fun onCreate() {
        super.onCreate()
        Log.d("PcSpeaker", "PlayBackService is created.")
    }
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.d("PcSpeaker", "PlayBackService is started.")
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        Log.d("PcSpeaker", "PlayBackService is destroyed.")
    }
}