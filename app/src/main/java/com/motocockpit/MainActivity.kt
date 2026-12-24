package com.motocockpit

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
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
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        @Suppress("DEPRECATION")
        window.addFlags(WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED)
        setContent { MotoCockpitScreen() }
    }

    override fun onResume() {
        super.onResume()
        if (isExternalPowerConnected(this)) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            PowerState.setConnected(this, true)
        }
    }
}

@Composable
fun MotoCockpitScreen() {
    val context = LocalContext.current
    val admin = remember { ComponentName(context, MotoAdminReceiver::class.java) }
    val dpm = remember { context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager }
    var tick by remember { mutableIntStateOf(0) }
    var connected by remember { mutableStateOf(isExternalPowerConnected(context)) }
    var adminActive by remember { mutableStateOf(dpm.isAdminActive(admin)) }
    var countdown by remember { mutableIntStateOf(45) }

    LaunchedEffect(Unit) {
        if (!isExternalPowerConnected(context) && PowerState.disconnectedAt(context) == 0L) {
            PowerState.setConnected(context, false)
        }
        while (true) {
            val actual = isExternalPowerConnected(context)
            if (actual != connected) {
                connected = actual
                PowerState.setConnected(context, actual)
            }
            adminActive = dpm.isAdminActive(admin)
            val disconnectedAt = PowerState.disconnectedAt(context)
            if (!actual && disconnectedAt > 0L) {
                val elapsed = ((System.currentTimeMillis() - disconnectedAt) / 1000L).toInt()
                countdown = (45 - elapsed).coerceAtLeast(0)
                if (countdown == 0 && adminActive && !PowerState.isStandby(context)) {
                    PowerState.setStandby(context)
                    dpm.lockNow()
                }
            } else {
                countdown = 45
                if (actual) PowerState.clearStandby(context)
            }
            tick++
            delay(1000)
        }
    }

    val battery = remember(tick) { batteryPercent(context) }
    val clock = remember(tick) { SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()) }

    MaterialTheme(colorScheme = darkColorScheme(
        background = Color(0xFF090D12), surface = Color(0xFF151D27), primary = Color(0xFF63D6A3)
    )) {
        if (!connected && countdown == 0) {
            Box(Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
                Text("MOTOCOCKPIT\nSTANDBY", color = Color.DarkGray, fontSize = 18.sp,
                    fontWeight = FontWeight.Bold, lineHeight = 28.sp)
            }
        } else {
            Column(Modifier.fillMaxSize().background(Color(0xFF090D12)).padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)) {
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
                    Column(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.SpaceBetween) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            StatusPill(if (connected) "USB CONNECTED" else "USB DISCONNECTED",
                                if (connected) Color(0xFF63D6A3) else Color(0xFFFFB45C))
                            StatusPill(if (connected) "SYSTEM ACTIVE" else "SLEEP IN ${countdown}s",
                                if (connected) Color(0xFF63D6A3) else Color(0xFFFFB45C))
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                            Text("--", color = Color.White, fontSize = 76.sp, fontWeight = FontWeight.Light)
                            Text("km/h", color = Color.Gray, fontSize = 18.sp)
                            Spacer(Modifier.height(12.dp))
                            Text("NAVIGATION", color = Color(0xFF63D6A3), fontSize = 12.sp,
                                fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                            Text("GPS / Harita modülü sonraki geliştirme", color = Color.LightGray, fontSize = 13.sp)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Metric("BATTERY", "$battery%")
                            Metric("GPS", "Hazırlanıyor")
                            Metric("DEVICE ADMIN", if (adminActive) "AÇIK" else "KAPALI")
                        }
                    }
                }
                if (!adminActive) {
                    Button(onClick = {
                        val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
                            putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, admin)
                            putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                                "USB gücü 45 saniye kesildiğinde MotoCockpit ekranı kilitleyebilmek için bu izne ihtiyaç duyar.")
                        }
                        context.startActivity(intent)
                    }, modifier = Modifier.fillMaxWidth()) { Text("EKRAN KİLİDİ İZNİNİ ETKİNLEŞTİR") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ActionTile("NAVIGATION", "Harita", Modifier.weight(1f))
                    ActionTile("CONNECT", "Telefon", Modifier.weight(1f))
                    ActionTile("SETTINGS", "Ayarlar", Modifier.weight(1f))
                }
                Text("V0.3 • 45 saniye güç yönetimi testi", color = Color.Gray, fontSize = 11.sp)
            }
        }
    }
}

@Composable private fun StatusPill(text: String, color: Color) {
    Surface(color = color.copy(alpha = 0.14f), shape = RoundedCornerShape(50)) {
        Text(text, Modifier.padding(horizontal = 12.dp, vertical = 8.dp), color = color,
            fontSize = 10.sp, fontWeight = FontWeight.Bold)
    }
}
@Composable private fun Metric(label: String, value: String) {
    Column { Text(label, color = Color.Gray, fontSize = 10.sp); Text(value, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }
}
@Composable private fun ActionTile(title: String, subtitle: String, modifier: Modifier = Modifier) {
    Card(modifier.height(76.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFF151D27)), shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.Center) {
            Text(title, color = Color(0xFF63D6A3), fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = Color.White, fontSize = 13.sp)
        }
    }
}
private fun batteryPercent(context: Context): Int {
    val i = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    val level = i?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
    val scale = i?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
    return if (level >= 0 && scale > 0) level * 100 / scale else 0
}
private fun isExternalPowerConnected(context: Context): Boolean {
    val i = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    val plugged = i?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
    val status = i?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
    return plugged != 0 || status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
}
