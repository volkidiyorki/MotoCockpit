
package com.motocockpit

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {

    private val powerState = mutableStateOf(false)

    private val powerReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            updatePowerState()
        }
    }

    private fun updatePowerState() {
        val batteryManager = getSystemService(BATTERY_SERVICE) as BatteryManager
        val status = batteryManager.getIntProperty(
            BatteryManager.BATTERY_PROPERTY_STATUS
        )

        powerState.value =
            status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        updatePowerState()

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
            addAction(Intent.ACTION_BATTERY_CHANGED)
        }

        registerReceiver(powerReceiver, filter)

        setContent {
            CockpitScreen(powerState.value)
        }
    }

    override fun onResume() {
        super.onResume()
        updatePowerState()
    }

    override fun onDestroy() {
        unregisterReceiver(powerReceiver)
        super.onDestroy()
    }
}

@Composable
fun CockpitScreen(powerConnected: Boolean) {

    val background = Color(0xFF17243D)
    val green = Color(0xFF55D6A0)
    val orange = Color(0xFFFFAA65)

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            Text(
                "MOTOCOCKPIT",
                color = green,
                fontSize = 24.sp
            )

            Text(
                "Motorcycle system",
                color = Color.White
            )

            Spacer(Modifier.height(45.dp))

            Text(
                if (powerConnected) "POWER CONNECTED"
                else "POWER DISCONNECTED",
                color = if (powerConnected) green else orange,
                fontSize = 18.sp
            )

            Spacer(Modifier.weight(1f))

            Text(
                "--",
                color = Color.White,
                fontSize = 64.sp
            )

            Text(
                "km/h",
                color = Color.White,
                fontSize = 20.sp
            )

            Spacer(Modifier.height(35.dp))

            Text(
                "NAVIGATION",
                color = green,
                fontSize = 18.sp
            )

            Text(
                "Harita modülü sonraki aşamada",
                color = Color.White
            )

            Spacer(Modifier.weight(1f))

            val batteryManager = androidx.compose.ui.platform.LocalContext.current
                .getSystemService(Context.BATTERY_SERVICE) as BatteryManager

            val battery = batteryManager.getIntProperty(
                BatteryManager.BATTERY_PROPERTY_CAPACITY
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("BATTERY", color = green)
                    Text("$battery%", color = Color.White)
                }

                Column {
                    Text("GPS", color = green)
                    Text("Beklemede", color = Color.White)
                }

                Column {
                    Text("PHONE", color = green)
                    Text("Bağlantı yok", color = Color.White)
                }
            }

            Spacer(Modifier.height(30.dp))

            Text(
                "V0.2 - Power detection",
                color = Color.LightGray
            )
        }
    }
}
