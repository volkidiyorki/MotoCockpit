package com.motocockpit

import android.content.Intent
import android.os.BatteryManager
import android.os.Bundle
import android.content.Context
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContent { MotoCockpitScreen() }
    }

    override fun onResume() {
        super.onResume()
        // Refresh state whenever the cockpit returns to the foreground.
    }
}

@Composable
fun MotoCockpitScreen() {
    val context = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    var connected by remember { mutableStateOf(PowerState.isConnected(context)) }
    var standby by remember { mutableStateOf(PowerState.isStandby(context)) }
    var locationStatus by remember { mutableStateOf("GPS izinleri sonraki aşamada") }

    LaunchedEffect(Unit) {
        while (true) {
            connected = PowerState.isConnected(context)
            standby = PowerState.isStandby(context)
            tick++
            delay(1000)
        }
    }

    val battery = remember(tick) { batteryPercent(context) }
    val clock = remember(tick) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
    }

    MaterialTheme(colorScheme = darkColorScheme(
        background = Color(0xFF090D12),
        surface = Color(0xFF151D27),
        primary = Color(0xFF63D6A3)
    )) {
        Column(
            modifier = Modifier.fillMaxSize().background(Color(0xFF090D12)).padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("MOTOCOCKPIT", color = Color(0xFF63D6A3), fontSize = 14.sp,
                        fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                    Text("Motorcycle system", color = Color.LightGray, fontSize = 12.sp)
                }
                Text(clock, color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Light)
            }

            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF151D27)),
                shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth().weight(1f)) {
                Column(Modifier.fillMaxSize().padding(18.dp),
                    verticalArrangement = Arrangement.SpaceBetween) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        StatusPill(if (connected) "USB POWER" else "USB DISCONNECTED",
                            if (connected) Color(0xFF63D6A3) else Color(0xFFFFB45C))
                        StatusPill(if (standby) "STANDBY" else "SYSTEM ACTIVE",
                            if (standby) Color(0xFFFFB45C) else Color(0xFF63D6A3))
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()) {
                        Text("--", color = Color.White, fontSize = 76.sp, fontWeight = FontWeight.Light)
                        Text("km/h", color = Color.Gray, fontSize = 18.sp)
                        Spacer(Modifier.height(12.dp))
                        Text("NAVIGATION", color = Color(0xFF63D6A3), fontSize = 12.sp,
                            fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                        Text("Harita modülü sonraki aşamada", color = Color.LightGray, fontSize = 13.sp)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Metric("BATTERY", "$battery%")
                        Metric("GPS", "Beklemede")
                        Metric("PHONE", "Bağlantı yok")
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ActionTile("NAVIGATION", "Harita", Modifier.weight(1f))
                ActionTile("CONNECT", "Telefon", Modifier.weight(1f))
                ActionTile("SETTINGS", "Ayarlar", Modifier.weight(1f))
            }

            Text("V0.1 • Güç algılama prototipi", color = Color.Gray, fontSize = 11.sp)
        }
    }
}

@Composable
private fun StatusPill(text: String, color: Color) {
    Surface(color = color.copy(alpha = 0.14f), shape = RoundedCornerShape(50)) {
        Text(text, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            color = color, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun Metric(label: String, value: String) {
    Column {
        Text(label, color = Color.Gray, fontSize = 10.sp)
        Text(value, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun ActionTile(title: String, subtitle: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier.height(76.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF151D27)),
        shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.Center) {
            Text(title, color = Color(0xFF63D6A3), fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = Color.White, fontSize = 13.sp)
        }
    }
}

private fun batteryPercent(context: Context): Int {
    val intent = context.registerReceiver(null, android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
    val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
    return if (level >= 0 && scale > 0) (level * 100 / scale) else 0
}
