package com.oneui9.launcher

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.oneui9.launcher.data.AppRepository
import com.oneui9.launcher.data.InstalledApp
import com.oneui9.launcher.data.LauncherPrefs
import com.oneui9.launcher.service.EdgePanelService
import com.oneui9.launcher.ui.screens.HomeScreen
import com.oneui9.launcher.ui.theme.OneUi9Theme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestMaxRefreshRate()

        val prefs = LauncherPrefs(this)
        startOrRestartEdgeService(prefs)

        setContent {
            OneUi9Theme {
                var installedApps by remember { mutableStateOf<List<InstalledApp>>(emptyList()) }
                LaunchedEffect(Unit) {
                    installedApps = AppRepository.loadInstalledAppsAsync(this@MainActivity)
                }
                HomeScreen(
                    apps = installedApps,
                    prefs = prefs,
                    onRestartEdgeService = { startOrRestartEdgeService(prefs) }
                )
            }
        }
    }

    private fun requestMaxRefreshRate() {
        try {
            val disp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) display else @Suppress("DEPRECATION") windowManager.defaultDisplay
            val highestMode = disp?.supportedModes?.maxByOrNull { it.refreshRate } ?: return
            val lp = window.attributes
            lp.preferredDisplayModeId = highestMode.modeId
            window.attributes = lp
        } catch (_: Exception) {}
    }

    private fun startOrRestartEdgeService(prefs: LauncherPrefs) {
        val serviceIntent = Intent(this, EdgePanelService::class.java)
        if (prefs.edgeEnabled && Settings.canDrawOverlays(this)) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(serviceIntent)
            } else {
                startService(serviceIntent)
            }
        } else {
            stopService(serviceIntent)
        }
    }
}
