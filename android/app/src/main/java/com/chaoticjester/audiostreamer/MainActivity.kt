package com.chaoticjester.audiostreamer

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import com.chaoticjester.audiostreamer.ui.theme.AudioStreamerTheme
import java.net.Inet4Address

class MainActivity : ComponentActivity() {
    private val vm: ReceiverViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Log.d("PcSpeaker", "$vm on create")
        enableEdgeToEdge()

        setContent {
            AudioStreamerTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    Greeting(
                        name = "PC Speaker",
                        ip = getIp(this.applicationContext),
                        packetsPerSec = vm.packetsPerSec,
                        running = vm.running,
                        onStart = {
                            Log.d("PcSpeaker" , "start streaming!")
                            vm.startReceiver()
                            ContextCompat.startForegroundService(this, Intent(this, PlayBackService::class.java))
                        },
                        onStop = {
                            Log.d("PcSpeaker", "stop streaming!")
                            vm.stopReceiver()
                            stopService(Intent(this, PlayBackService::class.java))
                        },
                        modifier = Modifier.padding(innerPadding),
                    )
                }
            }

        }

    }


}

@Composable
fun Greeting(name: String, ip: String?, packetsPerSec: Int, running: Boolean, onStart: () -> Unit, onStop: () -> Unit, modifier: Modifier = Modifier) {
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
        Text(
            text = "Packets/s: $packetsPerSec"
        )
        Text(
            text = if (running) "Running" else "Stopped"
        )
        Button(onClick = {
            if (running) {
                onStop()
            } else {
                onStart()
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
