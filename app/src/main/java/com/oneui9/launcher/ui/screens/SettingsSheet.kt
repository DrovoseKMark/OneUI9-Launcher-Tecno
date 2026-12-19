package com.oneui9.launcher.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.oneui9.launcher.data.IconShape
import com.oneui9.launcher.data.IconStyle
import com.oneui9.launcher.data.LauncherPrefs
import com.oneui9.launcher.data.SystemStateHelper

@Composable
fun SettingsSheet(
    prefs: LauncherPrefs,
    onRestartEdgeService: () -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var isHome by remember { mutableStateOf(SystemStateHelper.isDefaultLauncher(context)) }
    var canWrite by remember { mutableStateOf(Settings.System.canWrite(context)) }
    var canOverlay by remember { mutableStateOf(Settings.canDrawOverlays(context)) }
    var hasNotif by remember { mutableStateOf(SystemStateHelper.isNotificationListenerEnabled(context)) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isHome = SystemStateHelper.isDefaultLauncher(context)
                canWrite = Settings.System.canWrite(context)
                canOverlay = Settings.canDrawOverlays(context)
                hasNotif = SystemStateHelper.isNotificationListenerEnabled(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xF50A0E18))
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Настройки One UI 9", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            TextButton(onClick = onClose) { Text("Готово") }
        }

        Text("Стиль иконок", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(
                IconStyle.GLASS_3D to "3D Glass",
                IconStyle.THEME_MONET to "Цвет темы",
                IconStyle.CLASSIC to "Классика",
                IconStyle.DARK to "Тёмные"
            ).forEach { (style, label) ->
                FilterChip(
                    selected = prefs.iconStyle == style,
                    onClick = { prefs.iconStyle = style; prefs.save() },
                    label = { Text(label, fontSize = 11.sp) }
                )
            }
        }

        Text("Форма иконок", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(
                IconShape.SQUIRCLE to "Squircle",
                IconShape.CIRCLE to "Круг",
                IconShape.ROUNDED to "Квадрат",
                IconShape.TEARDROP to "Капля"
            ).forEach { (shape, label) ->
                FilterChip(
                    selected = prefs.iconShape == shape,
                    onClick = { prefs.iconShape = shape; prefs.save() },
                    label = { Text(label, fontSize = 11.sp) }
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Color.White.copy(alpha = 0.07f))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Боковое меню Edge", color = Color.White, fontWeight = FontWeight.SemiBold)
                Switch(
                    checked = prefs.edgeEnabled,
                    onCheckedChange = { prefs.edgeEnabled = it; prefs.save(); onRestartEdgeService() }
                )
            }
            Text("Непрозрачность фона Edge: ${(prefs.edgePanelBgAlpha * 100).toInt()}% (0% = полностью прозрачное)", color = Color.White.copy(alpha = 0.75f), fontSize = 12.sp)
            Slider(
                value = prefs.edgePanelBgAlpha,
                onValueChange = { prefs.edgePanelBgAlpha = it; prefs.save() },
                onValueChangeFinished = onRestartEdgeService,
                valueRange = 0f..0.9f
            )
            Text("Видимость маркера: ${(prefs.edgeHandleAlpha * 100).toInt()}%", color = Color.White.copy(alpha = 0.75f), fontSize = 12.sp)
            Slider(
                value = prefs.edgeHandleAlpha,
                onValueChange = { prefs.edgeHandleAlpha = it; prefs.save() },
                onValueChangeFinished = onRestartEdgeService,
                valueRange = 0.05f..1f
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Color.White.copy(alpha = 0.07f))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Разрешения для Tecno (HiOS 14.5)", color = Color.White, fontWeight = FontWeight.SemiBold)

            PermissionActionButton(
                title = "1. Лаунчер по умолчанию",
                granted = isHome
            ) {
                runCatching {
                    context.startActivity(Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }
            }

            PermissionActionButton(
                title = "2. Изменение настроек (реальная яркость)",
                granted = canWrite
            ) {
                runCatching {
                    val intent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:${context.packageName}"))
                    context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }
            }

            PermissionActionButton(
                title = "3. Поверх всех окон (Edge-панель)",
                granted = canOverlay
            ) {
                runCatching {
                    val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}"))
                    context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }
            }

            OutlinedButton(
                onClick = {
                    runCatching {
                        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
                        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("4. Снять блок Android 13+ (О приложении → ⋮)", fontSize = 12.sp)
            }
            Text(
                "Если доступ к уведомлениям заблокирован: нажми кнопку 4 выше → три точки (⋮) в правом верхнем углу → «Разрешить настройки с ограниченным доступом» → затем шаг 5.",
                color = Color(0xFFFBBF24),
                fontSize = 11.sp,
                lineHeight = 15.sp
            )

            PermissionActionButton(
                title = "5. Доступ к уведомлениям (шторка)",
                granted = hasNotif
            ) {
                runCatching {
                    context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }
            }
        }
    }
}

@Composable
private fun PermissionActionButton(
    title: String,
    granted: Boolean,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (granted) Color(0xFF166534) else MaterialTheme.colorScheme.primary
        )
    ) {
        Text(
            text = if (granted) "✓ $title" else title,
            fontSize = 12.sp
        )
    }
}
