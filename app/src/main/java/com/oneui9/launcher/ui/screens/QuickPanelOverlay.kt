package com.oneui9.launcher.ui.screens

import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import com.oneui9.launcher.service.OneUiNotificationListener

@Composable
fun QuickPanelOverlay(
    showQuickPanel: Boolean,
    onSwitchTab: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val context = LocalContext.current
    val primary = MaterialTheme.colorScheme.primary
    val notifications by OneUiNotificationListener.notifications.collectAsState()
    var torchOn by remember { mutableStateOf(false) }
    var brightness by remember { mutableFloatStateOf(0.82f) }
    var volume by remember { mutableFloatStateOf(0.65f) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xE60B0F19))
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
                        color = if (!showQuickPanel) primary else Color.White.copy(alpha = 0.1f),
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
                        color = if (showQuickPanel) primary else Color.White.copy(alpha = 0.1f),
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
                // 2x1 Connectivity Pills
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickPillButton(
                        title = "Wi-Fi",
                        subtitle = "Подключено",
                        icon = Icons.Rounded.Wifi,
                        active = true,
                        accent = primary,
                        modifier = Modifier.weight(1f)
                    ) {
                        context.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                    QuickPillButton(
                        title = "Bluetooth",
                        subtitle = "Устройства",
                        icon = Icons.Rounded.Bluetooth,
                        active = true,
                        accent = primary,
                        modifier = Modifier.weight(1f)
                    ) {
                        context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // 4x2 Quick Toggles Grid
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
                            try {
                                val cm = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
                                val id = cm.cameraIdList.firstOrNull()
                                if (id != null) {
                                    torchOn = !torchOn
                                    cm.setTorchMode(id, torchOn)
                                }
                            } catch (_: Exception) {}
                        }
                        QuickCircleToggle("Звук", Icons.Rounded.VolumeUp, true, primary) {
                            context.startActivity(Intent(Settings.ACTION_SOUND_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        }
                        QuickCircleToggle("Интернет", Icons.Rounded.SwapVert, true, primary) {
                            context.startActivity(Intent(Settings.ACTION_WIRELESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        }
                        QuickCircleToggle("Авиа", Icons.Rounded.AirplanemodeActive, false, primary) {
                            context.startActivity(Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        QuickCircleToggle("Экономия", Icons.Rounded.BatteryChargingFull, false, primary) {
                            context.startActivity(Intent(Intent.ACTION_POWER_USAGE_SUMMARY).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        }
                        QuickCircleToggle("Тёмная", Icons.Rounded.DarkMode, true, primary) {
                            context.startActivity(Intent(Settings.ACTION_DISPLAY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        }
                        QuickCircleToggle("Геолокация", Icons.Rounded.LocationOn, true, primary) {
                            context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        }
                        QuickCircleToggle("NFC", Icons.Rounded.Nfc, false, primary) {
                            context.startActivity(Intent(Settings.ACTION_NFC_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // One UI 8.5 Thick Capsule Sliders
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(26.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OneUiCapsuleSlider(
                        value = brightness,
                        icon = Icons.Rounded.WbSunny,
                        label = "${(brightness * 100).toInt()}%",
                        accent = primary
                    ) { v ->
                        brightness = v
                        if (Settings.System.canWrite(context)) {
                            Settings.System.putInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, (v * 255).toInt())
                        }
                    }
                    OneUiCapsuleSlider(
                        value = volume,
                        icon = Icons.Rounded.VolumeUp,
                        label = "${(volume * 100).toInt()}%",
                        accent = primary
                    ) { v ->
                        volume = v
                        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
                        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                        am.setStreamVolume(AudioManager.STREAM_MUSIC, (v * max).toInt(), 0)
                    }
                }
            } else {
                if (notifications.isEmpty()) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Rounded.NotificationsNone, contentDescription = null, tint = Color.White.copy(alpha = 0.5f), modifier = Modifier.size(44.dp))
                            Spacer(modifier = Modifier.height(10.dp))
                            Text("Нет новых уведомлений", color = Color.White.copy(alpha = 0.8f), fontSize = 15.sp, fontWeight = FontWeight.Medium)
                            Text("Выдайте доступ к уведомлениям в настройках", color = Color.White.copy(alpha = 0.5f), fontSize = 12.sp)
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
                detectHorizontalDragGestures { change, _ ->
                    val fraction = (change.position.x / size.width).coerceIn(0.05f, 1f)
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
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(68.dp).clickable { onClick() }) {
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
