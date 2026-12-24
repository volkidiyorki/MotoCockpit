
package com.motocockpit

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {

    private val powerState = mutableStateOf(false)
    private val standbyState = mutableStateOf(false)
    private val countdownState = mutableIntStateOf(120)

    private val handler = Handler(Looper.getMainLooper())
    private var registered = false

    private val standbyRunnable = object : Runnable {
        override fun run() {
            if (powerState.value) return

            if (countdownState.intValue > 1) {
                countdownState.intValue--
                handler.postDelayed(this, 1000)
            } else {
                countdownState.intValue = 0
                enterStandby()
            }
        }
    }

    private val powerReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            updatePowerState()
        }
    }

    private fun updatePowerState() {
        val batteryIntent = registerReceiver(
            null,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        )

        val status = batteryIntent?.getIntExtra(
            BatteryManager.EXTRA_STATUS,
            -1
        ) ?: -1

        val connected =
            status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        powerState.value = connected

        if (connected) {
            handler.removeCallbacks(standbyRunnable)
            countdownState.intValue = 120
            standbyState.value = false
            activateScreen()
        } else {
            if (!standbyState.value) {
                handler.removeCallbacks(standbyRunnable)
                countdownState.intValue = 120
                handler.postDelayed(standbyRunnable, 1000)
            }
        }
    }

    private fun activateScreen() {
        window.addFlags(
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
        )
    }

    private fun enterStandby() {
        standbyState.value = true

        window.clearFlags(
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        activateScreen()

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
        }

        if (android.os.Build.VERSION.SDK_INT >= 33) {
            registerReceiver(
                powerReceiver,
                filter,
                Context.RECEIVER_NOT_EXPORTED
            )
        } else {
            registerReceiver(powerReceiver, filter)
        }

        registered = true

        updatePowerState()

        setContent {
            CockpitScreen(
                powerConnected = powerState.value,
                standby = standbyState.value,
                countdown = countdownState.intValue
            )
        }
    }

    override fun onResume() {
        super.onResume()
        updatePowerState()
    }

    override fun onDestroy() {
        handler.removeCallbacks(standbyRunnable)

        if (registered) {
            unregisterReceiver(powerReceiver)
            registered = false
        }

        super.onDestroy()
    }
}

@Composable
fun CockpitScreen(
    powerConnected: Boolean,
    standby: Boolean,
    countdown: Int
) {
    val green = Color(0xFF55D6A0)
    val orange = Color(0xFFFFAA65)

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = if (standby) Color.Black else Color(0xFF17243D)
    ) {
        if (standby) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "MOTOCOCKPIT\nSTANDBY",
                    color = Color.DarkGray,
                    fontSize = 18.sp
                )
            }
        } else {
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

                Spacer(Modifier.height(35.dp))

                Text(
                    if (powerConnected)
                        "POWER CONNECTED"
                    else
                        "POWER DISCONNECTED",
                    color = if (powerConnected) green else orange,
                    fontSize = 18.sp
                )

                if (!powerConnected) {
                    Spacer(Modifier.height(15.dp))

                    Text(
                        "STANDBY IN",
                        color = orange,
                        fontSize = 14.sp
                    )

                    Text(
                        "${countdown / 60}:${(countdown % 60).toString().padStart(2, '0')}",
                        color = Color.White,
                        fontSize = 38.sp
                    )
                }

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

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("POWER", color = green)
                        Text(
                            if (powerConnected) "ON" else "OFF",
                            color = Color.White
                        )
                    }

                    Column {
                        Text("GPS", color = green)
                        Text("Beklemede", color = Color.White)
                    }

                    Column {
                        Text("SYSTEM", color = green)
                        Text("V0.3", color = Color.White)
                    }
                }

                Spacer(Modifier.height(25.dp))

                Text(
                    "MotoCockpit V0.3",
                    color = Color.LightGray
                )
            }
        }
    }
}
