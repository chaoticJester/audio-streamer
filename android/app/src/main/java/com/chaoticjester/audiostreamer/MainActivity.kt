package com.chaoticjester.audiostreamer

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.net.ConnectivityManager
import android.os.Bundle
import android.os.SystemClock
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import com.chaoticjester.audiostreamer.ui.theme.AudioStreamerTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import java.net.SocketException

class MainActivity : ComponentActivity() {
    private var socket: DatagramSocket? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            AudioStreamerTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    Greeting(
                        name = "PC Speaker",
                        ip = getIp(this.applicationContext),
                        onStart = {
                            Log.d("PcSpeaker" , "start streaming!")
                            startReceiver()
                        },
                        onStop = {
                            Log.d("PcSpeaker", "stop streaming!")
                            stopReceiver()
                        },
                        modifier = Modifier.padding(innerPadding),
                    )
                }
            }

        }

    }

    private fun startReceiver() {
        lifecycleScope.launch(Dispatchers.IO) {
            val s = DatagramSocket(50505)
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
                    s.receive(packet)
                    track.write(buf, 0, packet.length)
                    counter += 1
                    if(SystemClock.elapsedRealtime() - lastReport >= 1000) {
                        Log.d("PcSpeaker", "$counter, ${packet.length}, ${packet.address}")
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
            }

        }
    }

    private fun stopReceiver() {
        socket?.close()
        socket = null
    }
}

@Composable
fun Greeting(name: String, ip: String?, onStart: () -> Unit, onStop: () -> Unit, modifier: Modifier = Modifier) {
    val port = 50505
    var running by remember { mutableStateOf(false) }

    Column (modifier = modifier) {
        Text(
            text = name
        )
        Text(
            text = "Listening on port $port"
        )
        Text(
            text = "Phone Ip: $ip"
        )
        Text(
            text = if (running) "Running" else "Stopped"
        )
        Button(onClick = {
            running = !running
            if (running) {
                onStart()
            } else {
                onStop()
            }
        }) {
            Text(
                text = if (running) "Stop" else "Start"
            )
        }
    }
}

fun getIp(context: Context) : String {
    val cm = context.getSystemService(ConnectivityManager::class.java)
    val linkProp = cm?.getLinkProperties(cm.activeNetwork)
    val linkAddresses = linkProp?.linkAddresses
    val ipv4 = linkAddresses?.firstOrNull { it.address is Inet4Address }
    val result = ipv4?.address?.hostAddress ?: "No Wi-Fi"
    return result
}
