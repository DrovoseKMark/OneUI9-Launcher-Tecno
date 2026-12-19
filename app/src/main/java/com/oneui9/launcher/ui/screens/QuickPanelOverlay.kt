package com.oneui9.launcher.ui.screens

import android.bluetooth.BluetoothAdapter
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.database.ContentObserver
import android.hardware.camera2.CameraManager
import android.location.LocationManager
import android.media.AudioManager
import android.net.Uri
import android.net.wifi.WifiManager
import android.nfc.NfcAdapter
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.oneui9.launcher.data.SystemQuickState
import com.oneui9.launcher.data.SystemStateHelper
import com.oneui9.launcher.service.OneUiNotificationListener
import kotlinx.coroutines.delay

@Composable
fun QuickPanelOverlay(
    showQuickPanel: Boolean,
    onSwitchTab: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val primary = MaterialTheme.colorScheme.primary
    val notifications by OneUiNotificationListener.notifications.collectAsState()

    var sysState by remember { mutableStateOf(SystemStateHelper.readSystemState(context)) }
    var torchOn by remember { mutableStateOf(false) }

    fun refreshState() {
        sysState = SystemStateHelper.readSystemState(context)
    }

    // Periodic lightweight sync while panel is open (catches HiOS vendor toggles like mobile_data)
    LaunchedEffect(Unit) {
        while (true) {
            refreshState()
            delay(1500L)
        }
    }

    // Refresh immediately when returning from Android Settings / Panels
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshState()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            SystemStateHelper.resetWindowBrightnessOverride(context)
        }
    }

    // Real-time system broadcasts + TorchCallback + Brightness ContentObserver
    DisposableEffect(context) {
        val filter = IntentFilter().apply {
            addAction(WifiManager.WIFI_STATE_CHANGED_ACTION)
            @Suppress("DEPRECATION")
            addAction(WifiManager.NETWORK_STATE_CHANGED_ACTION)
            addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
            addAction(Intent.ACTION_AIRPLANE_MODE_CHANGED)
            addAction(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
            addAction(LocationManager.MODE_CHANGED_ACTION)
            addAction(NfcAdapter.ACTION_ADAPTER_STATE_CHANGED)
            addAction(AudioManager.RINGER_MODE_CHANGED_ACTION)
            addAction("android.media.VOLUME_CHANGED_ACTION")
        }

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                refreshState()
            }
        }
        runCatching {
            ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_EXPORTED)
        }

        val handler = Handler(Looper.getMainLooper())
        val brightnessObserver = object : ContentObserver(handler) {
            override fun onChange(selfChange: Boolean) {
                refreshState()
            }
        }
        runCatching {
            context.contentResolver.registerContentObserver(
                Settings.System.getUriFor(Settings.System.SCREEN_BRIGHTNESS),
                false,
                brightnessObserver
            )
        }

        val camManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
        val torchCallback = object : CameraManager.TorchCallback() {
            override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
                torchOn = enabled
            }
        }
        runCatching {
            camManager?.registerTorchCallback(torchCallback, handler)
        }

        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
            runCatching { context.contentResolver.unregisterContentObserver(brightnessObserver) }
            runCatching { camManager?.unregisterTorchCallback(torchCallback) }
        }
    }

    val ringerLabel = when (sysState.ringerMode) {
        AudioManager.RINGER_MODE_VIBRATE -> "Вибро"
        AudioManager.RINGER_MODE_SILENT -> "Без звука"
        else -> "Звук"
    }
    val ringerIcon = when (sysState.ringerMode) {
        AudioManager.RINGER_MODE_VIBRATE -> Icons.Rounded.Vibration
        AudioManager.RINGER_MODE_SILENT -> Icons.Rounded.VolumeOff
        else -> Icons.Rounded.VolumeUp
    }
    val ringerActive = sysState.ringerMode != AudioManager.RINGER_MODE_SILENT

    val wifiSubtitle = when {
        sysState.wifiConnected -> "Подключено"
        sysState.wifiEnabled -> "Вкл."
        else -> "Выкл."
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xF5080C15))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(18.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        color = if (!showQuickPanel) primary else Color.White.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.clickable { onSwitchTab(false) }
                    ) {
                        Text(
                            "Уведомления (${notifications.size})",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                    Surface(
                        color = if (showQuickPanel) primary else Color.White.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.clickable { onSwitchTab(true) }
                    ) {
                        Text(
                            "Панель 8.5",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Rounded.Settings, contentDescription = "Настройки", tint = Color.White)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Закрыть", tint = Color.White)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (showQuickPanel) {
                // 2x1 Connectivity Pills (Live Synced)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickPillButton(
                        title = "Wi-Fi",
                        subtitle = wifiSubtitle,
                        icon = Icons.Rounded.Wifi,
                        active = sysState.wifiEnabled,
                        accent = primary,
                        modifier = Modifier.weight(1f)
                    ) {
                        SystemStateHelper.openConnectivityPanel(context, Settings.ACTION_WIFI_SETTINGS)
                    }
                    QuickPillButton(
                        title = "Bluetooth",
                        subtitle = if (sysState.bluetoothEnabled) "Вкл." else "Выкл.",
                        icon = Icons.Rounded.Bluetooth,
                        active = sysState.bluetoothEnabled,
                        accent = primary,
                        modifier = Modifier.weight(1f)
                    ) {
                        runCatching {
                            context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // 4x2 Quick Toggles Grid (100% Real System States)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(26.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        QuickCircleToggle("Фонарь", Icons.Rounded.FlashlightOn, torchOn, primary) {
                            runCatching {
                                val cm = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
                                val id = cm.cameraIdList.firstOrNull()
                                if (id != null) {
                                    val next = !torchOn
                                    cm.setTorchMode(id, next)
                                    torchOn = next
                                }
                            }
                        }
                        QuickCircleToggle(ringerLabel, ringerIcon, ringerActive, primary) {
                            val next = SystemStateHelper.toggleRingerMode(context)
                            sysState = sysState.copy(ringerMode = next)
                        }
                        QuickCircleToggle("Интернет", Icons.Rounded.SwapVert, sysState.mobileDataEnabled, primary) {
                            SystemStateHelper.openConnectivityPanel(context, Settings.ACTION_DATA_ROAMING_SETTINGS)
                        }
                        QuickCircleToggle("Авиа", Icons.Rounded.AirplanemodeActive, sysState.airplaneModeOn, primary) {
                            runCatching {
                                context.startActivity(Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                            }
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        QuickCircleToggle("Экономия", Icons.Rounded.BatteryChargingFull, sysState.batterySaverOn, primary) {
                            runCatching {
                                context.startActivity(Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                            }.onFailure {
                                runCatching {
                                    context.startActivity(Intent(Settings.ACTION_POWER_USAGE_SUMMARY).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                }
                            }
                        }
                        QuickCircleToggle("Тёмная", Icons.Rounded.DarkMode, sysState.darkModeOn, primary) {
                            runCatching {
                                context.startActivity(Intent(Settings.ACTION_DISPLAY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                            }
                        }
                        QuickCircleToggle("Геолокация", Icons.Rounded.LocationOn, sysState.locationEnabled, primary) {
                            runCatching {
                                context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                            }
                        }
                        QuickCircleToggle("NFC", Icons.Rounded.Nfc, sysState.nfcEnabled, primary) {
                            runCatching {
                                context.startActivity(Intent(Settings.ACTION_NFC_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // One UI 8.5 Thick Capsule Sliders (Real Brightness + Real Volume)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(26.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (sysState.canWriteSettings) {
                        OneUiCapsuleSlider(
                            value = sysState.brightness,
                            icon = Icons.Rounded.WbSunny,
                            label = "${(sysState.brightness * 100).toInt()}%",
                            accent = primary
                        ) { v ->
                            sysState = sysState.copy(brightness = v)
                            SystemStateHelper.applySystemBrightness(context, v)
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color(0x33F59E0B))
                                .border(1.dp, Color(0x88F59E0B), RoundedCornerShape(50))
                                .clickable {
                                    runCatching {
                                        val intent = Intent(
                                            Settings.ACTION_MANAGE_WRITE_SETTINGS,
                                            Uri.parse("package:${context.packageName}")
                                        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        context.startActivity(intent)
                                    }
                                }
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.WbSunny, contentDescription = null, tint = Color(0xFFFBBF24), modifier = Modifier.size(18.dp))
                                Text(
                                    "Яркость: нажми, чтобы выдать доступ",
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = Color.White)
                        }
                    }

                    OneUiCapsuleSlider(
                        value = sysState.volume,
                        icon = Icons.Rounded.VolumeUp,
                        label = "${(sysState.volume * 100).toInt()}%",
                        accent = primary
                    ) { v ->
                        sysState = sysState.copy(volume = v)
                        SystemStateHelper.applyMediaVolume(context, v)
                    }
                }
            } else {
                val notifGranted = remember(sysState) { SystemStateHelper.isNotificationListenerEnabled(context) }
                if (notifications.isEmpty()) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(horizontal = 24.dp)
                        ) {
                            Icon(Icons.Rounded.NotificationsNone, contentDescription = null, tint = Color.White.copy(alpha = 0.55f), modifier = Modifier.size(44.dp))
                            Text(
                                if (notifGranted) "Нет новых уведомлений" else "Доступ к уведомлениям не выдан",
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (!notifGranted) {
                                Text(
                                    "На Android 13–15 сначала открой «О приложении» → нажми ⋮ сверху → «Разрешить настройки с ограниченным доступом»",
                                    color = Color.White.copy(alpha = 0.72f),
                                    fontSize = 12.sp
                                )
                                Button(onClick = onOpenSettings) {
                                    Text("Открыть инструкцию и доступы")
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(notifications, key = { it.key }) { notif ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(Color.White.copy(alpha = 0.09f))
                                    .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(22.dp))
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(notif.appName, color = primary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    Text(notif.title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                    if (notif.text.isNotBlank()) {
                                        Text(notif.text, color = Color.White.copy(alpha = 0.78f), fontSize = 12.sp, maxLines = 2)
                                    }
                                }
                                IconButton(onClick = { OneUiNotificationListener.instance?.dismissNotification(notif.key) }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Убрать", tint = Color.White.copy(alpha = 0.65f))
                                }
                            }
                        }
                    }
                    Button(
                        onClick = { OneUiNotificationListener.instance?.dismissAll() },
                        modifier = Modifier.align(Alignment.End).padding(top = 10.dp)
                    ) {
                        Text("Очистить всё")
                    }
                }
            }
        }
    }
}

@Composable
private fun OneUiCapsuleSlider(
    value: Float,
    icon: ImageVector,
    label: String,
    accent: Color,
    onValueChange: (Float) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.14f))
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val fraction = (offset.x / size.width).coerceIn(0.02f, 1f)
                    onValueChange(fraction)
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    val fraction = (change.position.x / size.width).coerceIn(0.02f, 1f)
                    onValueChange(fraction)
                }
            }
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(value.coerceIn(0.12f, 1f))
                .clip(RoundedCornerShape(50))
                .background(accent)
        )
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
            Text(label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun QuickPillButton(
    title: String,
    subtitle: String,
    icon: ImageVector,
    active: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .background(if (active) accent else Color.White.copy(alpha = 0.1f))
            .clickable { onClick() }
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(38.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.22f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = title, tint = Color.White, modifier = Modifier.size(19.dp))
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column {
            Text(title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            Text(subtitle, color = Color.White.copy(alpha = 0.82f), fontSize = 10.sp)
        }
    }
}

@Composable
private fun QuickCircleToggle(
    label: String,
    icon: ImageVector,
    active: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(68.dp).clickable { onClick() }
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(if (active) accent else Color.White.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(21.dp))
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(label, color = Color.White.copy(alpha = 0.88f), fontSize = 11.sp, maxLines = 1)
    }
}
