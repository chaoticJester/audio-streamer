package com.chaoticjester.audiostreamer

import android.content.Context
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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import com.chaoticjester.audiostreamer.ui.theme.AudioStreamerTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            AudioStreamerTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    Greeting(
                        name = "PC Speaker",
                        ip = getIp(this.applicationContext),
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }

        lifecycleScope.launch(Dispatchers.IO) {
            val socket = DatagramSocket(50505)
            val buf = ByteArray(2048)
            val packet = DatagramPacket(buf, buf.size)
            var counter = 0
            var lastReport = SystemClock.elapsedRealtime()
            while(true) {
                socket.receive(packet)
                counter += 1
                if(SystemClock.elapsedRealtime() - lastReport >= 1000) {
                    Log.d("PcSpeaker", "$counter, ${packet.length}, ${packet.address}")
                    counter = 0
                    lastReport = SystemClock.elapsedRealtime()
                }
            }
        }
    }
}

@Composable
fun Greeting(name: String, ip: String?, modifier: Modifier = Modifier) {
    val port = 50505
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