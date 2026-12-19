package com.oneui9.launcher

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.remember
import com.oneui9.launcher.data.AppRepository
import com.oneui9.launcher.data.LauncherPrefs
import com.oneui9.launcher.service.EdgePanelService
import com.oneui9.launcher.ui.screens.HomeScreen
import com.oneui9.launcher.ui.theme.OneUi9Theme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val prefs = LauncherPrefs(this)
        startOrRestartEdgeService(prefs)

        setContent {
            OneUi9Theme {
                val installedApps = remember { AppRepository.loadInstalledApps(this) }
                HomeScreen(
                    apps = installedApps,
                    prefs = prefs,
                    onRestartEdgeService = { startOrRestartEdgeService(prefs) }
                )
            }
        }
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
