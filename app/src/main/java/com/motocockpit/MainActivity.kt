
package com.motocockpit

import android.Manifest
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.BatteryManager
import android.os.Bundle
import android.os.Looper
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import kotlinx.coroutines.delay
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.Style
import org.maplibre.android.camera.CameraUpdateFactory
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val MAP_STYLE =
    "https://demotiles.maplibre.org/style.json"

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        MapLibre.getInstance(applicationContext)

        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        @Suppress("DEPRECATION")
        window.addFlags(
            WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
            WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
        )

        setContent {
            MotoCockpitScreen()
        }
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

    val admin = remember {
        ComponentName(context, MotoAdminReceiver::class.java)
    }

    val dpm = remember {
        context.getSystemService(Context.DEVICE_POLICY_SERVICE)
                as DevicePolicyManager
    }

    val locationManager = remember {
        context.getSystemService(Context.LOCATION_SERVICE)
                as LocationManager
    }

    var connected by remember {
        mutableStateOf(isExternalPowerConnected(context))
    }

    var adminActive by remember {
        mutableStateOf(dpm.isAdminActive(admin))
    }

    var countdown by remember {
        mutableIntStateOf(45)
    }

    var tick by remember {
        mutableIntStateOf(0)
    }

    var locationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    var currentLocation by remember {
        mutableStateOf<Location?>(null)
    }

    val permissionLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        ) { permissions ->

            locationPermission =
                permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        }

    // POWER MANAGEMENT: EXISTING 45 SECOND SYSTEM
    LaunchedEffect(Unit) {

        if (!isExternalPowerConnected(context) &&
            PowerState.disconnectedAt(context) == 0L
        ) {
            PowerState.setConnected(context, false)
        }

        while (true) {

            val actual = isExternalPowerConnected(context)

            if (actual != connected) {
                connected = actual
                PowerState.setConnected(context, actual)
            }

            adminActive = dpm.isAdminActive(admin)

            val disconnectedAt =
                PowerState.disconnectedAt(context)

            if (!actual && disconnectedAt > 0L) {

                val elapsed =
                    ((System.currentTimeMillis() - disconnectedAt) / 1000L).toInt()

                countdown = (45 - elapsed).coerceAtLeast(0)

                if (countdown == 0 &&
                    adminActive &&
                    !PowerState.isStandby(context)
                ) {
                    PowerState.setStandby(context)
                    dpm.lockNow()
                }

            } else {

                countdown = 45

                if (actual) {
                    PowerState.clearStandby(context)
                }
            }

            tick++
            delay(1000)
        }
    }

    // GPS LOCATION
    DisposableEffect(locationPermission) {

        if (locationPermission) {

            val listener = object : LocationListener {

                override fun onLocationChanged(location: Location) {
                    currentLocation = location
                }
            }

            try {
                @Suppress("MissingPermission")
                locationManager.requestLocationUpdates(
                    LocationManager.GPS_PROVIDER,
                    1000L,
                    1f,
                    listener,
                    Looper.getMainLooper()
                )

                @Suppress("MissingPermission")
                currentLocation =
                    locationManager.getLastKnownLocation(
                        LocationManager.GPS_PROVIDER
                    )

            } catch (_: Exception) {
            }

            onDispose {
                locationManager.removeUpdates(listener)
            }

        } else {
            onDispose { }
        }
    }

    val battery = remember(tick) {
        batteryPercent(context)
    }

    val clock = remember(tick) {
        SimpleDateFormat("HH:mm", Locale.getDefault())
            .format(Date())
    }

    val speed = currentLocation?.let {
        (it.speed * 3.6f).toInt()
    } ?: 0

    MaterialTheme(
        colorScheme = darkColorScheme(
            background = Color(0xFF090D12),
            surface = Color(0xFF151D27),
            primary = Color(0xFF63D6A3)
        )
    ) {

        if (!connected && countdown == 0) {

            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "MOTOCOCKPIT STANDBY",
                    color = Color.DarkGray,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }

        } else {

            Column(
                Modifier
                    .fillMaxSize()
                    .background(Color(0xFF090D12))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {

                // TOP BAR
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    Column {
                        Text(
                            "MOTOCOCKPIT",
                            color = Color(0xFF63D6A3),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            if (connected) "POWER CONNECTED"
                            else "POWER DISCONNECTED",
                            color = if (connected) Color(0xFF63D6A3)
                            else Color(0xFFFFB45C),
                            fontSize = 10.sp
                        )
                    }

                    Text(
                        clock,
                        color = Color.White,
                        fontSize = 28.sp
                    )
                }

                // MAP AREA
                Box(
                    Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {

                    MapPanel(
                        location = currentLocation
                    )

                    // GPS INFORMATION
                    Surface(
                        Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp),
                        color = Color(0xDD090D12),
                        shape = RoundedCornerShape(10.dp)
                    ) {

                        Column(
                            Modifier.padding(9.dp)
                        ) {

                            Text(
                                if (currentLocation != null) "GPS ACTIVE"
                                else "GPS SEARCHING",
                                color = Color(0xFF63D6A3),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )

                            currentLocation?.let {

                                Text(
                                    String.format(
                                        Locale.US,
                                        "%.5f, %.5f",
                                        it.latitude,
                                        it.longitude
                                    ),
                                    color = Color.White,
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }

                    // SPEED
                    Surface(
                        Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp),
                        color = Color(0xDD090D12),
                        shape = RoundedCornerShape(10.dp)
                    ) {

                        Column(
                            Modifier.padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {

                            Text(
                                "$speed",
                                color = Color.White,
                                fontSize = 30.sp,
                                fontWeight = FontWeight.Light
                            )

                            Text(
                                "km/h",
                                color = Color.Gray,
                                fontSize = 11.sp
                            )
                        }
                    }
                }

                // BOTTOM STATUS
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    BottomInfo("BATTERY", "$battery%")

                    BottomInfo(
                        "GPS",
                        if (currentLocation != null) "ACTIVE" else "WAITING"
                    )

                    BottomInfo(
                        "USB",
                        if (connected) "CONNECTED" else "${countdown}s"
                    )

                    BottomInfo(
                        "ADMIN",
                        if (adminActive) "ON" else "OFF"
                    )
                }

                if (!locationPermission) {

                    Button(
                        onClick = {
                            permissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("GPS LOCATION PERMISSION")
                    }
                }

                if (!adminActive) {

                    Button(
                        onClick = {

                            val intent =
                                Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
                                    .apply {
                                        putExtra(
                                            DevicePolicyManager.EXTRA_DEVICE_ADMIN,
                                            admin
                                        )
                                        putExtra(
                                            DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                                            "USB gücü kesildiğinde ekranı kilitlemek için."
                                        )
                                    }

                            context.startActivity(intent)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("ENABLE SCREEN LOCK")
                    }
                }

                Text(
                    "MOTOCOCKPIT V0.4 • MAP + GPS",
                    color = Color.Gray,
                    fontSize = 10.sp
                )
            }
        }
    }
}

@Composable
private fun MapPanel(location: Location?) {

    val context = LocalContext.current

    var mapLibreMap by remember {
        mutableStateOf<MapLibreMap?>(null)
    }

    val mapView = remember {
        MapView(context).apply {
            onCreate(Bundle())
        }
    }

    AndroidView(
        factory = { mapView },
        modifier = Modifier.fillMaxSize()
    )

    DisposableEffect(mapView) {

        mapView.onStart()
        mapView.onResume()

        mapView.getMapAsync { map ->

            mapLibreMap = map

            map.setStyle(
                Style.Builder().fromUri(MAP_STYLE)
            ) {

                map.uiSettings.isCompassEnabled = true
                map.uiSettings.isZoomControlsEnabled = false

                map.cameraPosition = CameraPosition.Builder()
                    .target(
                        LatLng(39.0, 35.0)
                    )
                    .zoom(5.0)
                    .build()
            }
        }

        onDispose {
            mapView.onPause()
            mapView.onStop()
            mapView.onDestroy()
        }
    }

    LaunchedEffect(location?.latitude, location?.longitude) {

        if (location != null) {

            mapLibreMap?.animateCamera(
                CameraUpdateFactory.newLatLngZoom(
                    LatLng(
                        location.latitude,
                        location.longitude
                    ),
                    15.0
                )
            )
        }
    }
}

@Composable
private fun BottomInfo(label: String, value: String) {

    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        Text(
            label,
            color = Color.Gray,
            fontSize = 9.sp
        )

        Text(
            value,
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

private fun batteryPercent(context: Context): Int {

    val i = context.registerReceiver(
        null,
        IntentFilter(Intent.ACTION_BATTERY_CHANGED)
    )

    val level = i?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
    val scale = i?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1

    return if (level >= 0 && scale > 0) {
        level * 100 / scale
    } else {
        0
    }
}

private fun isExternalPowerConnected(context: Context): Boolean {

    val i = context.registerReceiver(
        null,
        IntentFilter(Intent.ACTION_BATTERY_CHANGED)
    )

    val plugged = i?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0

    val status = i?.getIntExtra(
        BatteryManager.EXTRA_STATUS,
        -1
    ) ?: -1

    return plugged != 0 ||
        status == BatteryManager.BATTERY_STATUS_CHARGING ||
        status == BatteryManager.BATTERY_STATUS_FULL
}
