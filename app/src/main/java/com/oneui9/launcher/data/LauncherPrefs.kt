package com.oneui9.launcher.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

enum class IconStyle { THEME_MONET, GLASS_3D, CLASSIC, DARK }
enum class IconShape { SQUIRCLE, CIRCLE, ROUNDED, TEARDROP }

class LauncherPrefs(context: Context) {
    private val prefs = context.getSharedPreferences("oneui9_launcher_prefs", Context.MODE_PRIVATE)

    var iconStyle by mutableStateOf(
        IconStyle.entries.getOrElse(prefs.getInt("iconStyle", 0)) { IconStyle.THEME_MONET }
    )
    var iconShape by mutableStateOf(
        IconShape.entries.getOrElse(prefs.getInt("iconShape", 0)) { IconShape.SQUIRCLE }
    )
    var gridCols by mutableIntStateOf(prefs.getInt("gridCols", 4))
    var iconSizeDp by mutableIntStateOf(prefs.getInt("iconSizeDp", 54))
    var showLabels by mutableStateOf(prefs.getBoolean("showLabels", true))
    var showNowBrief by mutableStateOf(prefs.getBoolean("showNowBrief", true))
    var showNowBar by mutableStateOf(prefs.getBoolean("showNowBar", true))
    var splitShade by mutableStateOf(prefs.getBoolean("splitShade", true))

    var edgeEnabled by mutableStateOf(prefs.getBoolean("edgeEnabled", true))
    var edgeRightSide by mutableStateOf(prefs.getBoolean("edgeRightSide", true))
    var edgePanelBgAlpha by mutableFloatStateOf(prefs.getFloat("edgePanelBgAlpha", 0f))
    var edgeHandleAlpha by mutableFloatStateOf(prefs.getFloat("edgeHandleAlpha", 0.55f))
    var edgeHandlePosPercent by mutableIntStateOf(prefs.getInt("edgeHandlePosPercent", 35))

    fun save() {
        prefs.edit()
            .putInt("iconStyle", iconStyle.ordinal)
            .putInt("iconShape", iconShape.ordinal)
            .putInt("gridCols", gridCols)
            .putInt("iconSizeDp", iconSizeDp)
            .putBoolean("showLabels", showLabels)
            .putBoolean("showNowBrief", showNowBrief)
            .putBoolean("showNowBar", showNowBar)
            .putBoolean("splitShade", splitShade)
            .putBoolean("edgeEnabled", edgeEnabled)
            .putBoolean("edgeRightSide", edgeRightSide)
            .putFloat("edgePanelBgAlpha", edgePanelBgAlpha)
            .putFloat("edgeHandleAlpha", edgeHandleAlpha)
            .putInt("edgeHandlePosPercent", edgeHandlePosPercent)
            .apply()
    }
}
