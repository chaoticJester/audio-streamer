package com.chaoticjester.audiostreamer

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.SystemClock
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.SocketException
import java.net.SocketTimeoutException

class ReceiverViewModel : ViewModel() {
    private var socket: DatagramSocket? = null
    var packetsPerSec by mutableIntStateOf(0)
        private set

    var running by mutableStateOf(false)
        private set



    init { Log.d("PcSpeaker", "viewmodel created") }

    override fun onCleared() {
        Log.d("PcSpeaker", "cleared")
        socket?.close()
    }

    fun startReceiver() {
        if (running) return
        running = true
        viewModelScope.launch(Dispatchers.IO) {
            val s = DatagramSocket(50505)
            s.soTimeout = 1000
            socket = s
            val buf = ByteArray(2048)
            val packet = DatagramPacket(buf, buf.size)
            var counter = 0
            var lastReport = SystemClock.elapsedRealtime()
            val sampleRate = 48000
            val attribute = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
            val format = AudioFormat.Builder()
                .setSampleRate(sampleRate)
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                .build()
            val track = AudioTrack.Builder()
                .setAudioAttributes(attribute)
                .setAudioFormat(format)
                .setBufferSizeInBytes(AudioTrack.getMinBufferSize(sampleRate, AudioFormat.CHANNEL_OUT_STEREO, AudioFormat.ENCODING_PCM_16BIT) * 2)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()

            track.play()
            try {
                while(true) {
                    try {
                        s.receive(packet)
                    } catch (e: SocketTimeoutException) {
                        packetsPerSec = 0
                        counter = 0
                        lastReport = SystemClock.elapsedRealtime()
                        continue
                    }
                    track.write(buf, 0, packet.length)
                    counter += 1
                    if(SystemClock.elapsedRealtime() - lastReport >= 1000) {
                        Log.d("PcSpeaker", "$counter, ${packet.length}, ${packet.address}")
                        packetsPerSec = counter
                        counter = 0
                        lastReport = SystemClock.elapsedRealtime()
                    }
                }
            } catch (e: SocketException) {
                Log.d("PcSpeaker", "socket closed")
            } finally {
                track.stop()
                track.release()
                s.close()
                packetsPerSec = 0
                running = false
            }

        }
    }

    fun stopReceiver() {
        socket?.close()
        socket = null
    }
}