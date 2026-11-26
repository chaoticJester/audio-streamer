package com.chaoticjester.audiostreamer

import android.content.Context
import android.net.ConnectivityManager
import android.os.Bundle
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
import com.chaoticjester.audiostreamer.ui.theme.AudioStreamerTheme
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