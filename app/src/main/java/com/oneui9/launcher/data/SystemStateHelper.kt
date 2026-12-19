package com.oneui9.launcher.data

import android.app.Activity
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.location.LocationManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.nfc.NfcAdapter
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.view.WindowManager

data class SystemQuickState(
    val wifiEnabled: Boolean = false,
    val wifiConnected: Boolean = false,
    val bluetoothEnabled: Boolean = false,
    val mobileDataEnabled: Boolean = false,
    val airplaneModeOn: Boolean = false,
    val batterySaverOn: Boolean = false,
    val darkModeOn: Boolean = false,
    val locationEnabled: Boolean = false,
    val nfcEnabled: Boolean = false,
    val nfcSupported: Boolean = false,
    val ringerMode: Int = AudioManager.RINGER_MODE_NORMAL,
    val canWriteSettings: Boolean = false,
    val brightness: Float = 0.5f,
    val volume: Float = 0.5f
)

object SystemStateHelper {

    fun brightnessToSystemInt(fraction: Float): Int {
        return (fraction.coerceIn(0.02f, 1f) * 255f).toInt().coerceIn(5, 255)
    }

    fun systemIntToBrightness(value: Int): Float {
        return (value.coerceIn(1, 255) / 255f).coerceIn(0.02f, 1f)
    }

    fun readSystemState(context: Context): SystemQuickState {
        val cr = context.contentResolver

        val wifiEnabled = runCatching {
            val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            wm?.isWifiEnabled == true
        }.getOrDefault(false)

        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val caps = runCatching { cm?.getNetworkCapabilities(cm.activeNetwork) }.getOrNull()

        val wifiConnected = wifiEnabled && (caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true)

        val bluetoothEnabled = runCatching {
            val bm = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
            bm?.adapter?.isEnabled == true
        }.getOrDefault(false)

        val mobileDataEnabled = runCatching {
            val globalVal = Settings.Global.getInt(cr, "mobile_data", -1)
            when (globalVal) {
                1 -> true
                0 -> false
                else -> caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true
            }
        }.getOrDefault(false)

        val airplaneModeOn = runCatching {
            Settings.Global.getInt(cr, Settings.Global.AIRPLANE_MODE_ON, 0) != 0
        }.getOrDefault(false)

        val batterySaverOn = runCatching {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            pm?.isPowerSaveMode == true
        }.getOrDefault(false)

        val darkModeOn = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES

        val locationEnabled = runCatching {
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                lm?.isLocationEnabled == true
            } else {
                @Suppress("DEPRECATION")
                Settings.Secure.getInt(cr, Settings.Secure.LOCATION_MODE, 0) != 0
            }
        }.getOrDefault(false)

        val nfcAdapter = runCatching { NfcAdapter.getDefaultAdapter(context) }.getOrNull()
        val nfcSupported = nfcAdapter != null
        val nfcEnabled = runCatching { nfcAdapter?.isEnabled == true }.getOrDefault(false)

        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val ringerMode = runCatching { am?.ringerMode ?: AudioManager.RINGER_MODE_NORMAL }
            .getOrDefault(AudioManager.RINGER_MODE_NORMAL)

        val canWrite = runCatching { Settings.System.canWrite(context) }.getOrDefault(false)

        val brightness = runCatching {
            val raw = Settings.System.getInt(cr, Settings.System.SCREEN_BRIGHTNESS, 128)
            systemIntToBrightness(raw)
        }.getOrDefault(0.5f)

        val volume = runCatching {
            val max = (am?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 15).coerceAtLeast(1)
            val cur = am?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: (max / 2)
            (cur.toFloat() / max.toFloat()).coerceIn(0f, 1f)
        }.getOrDefault(0.5f)

        return SystemQuickState(
            wifiEnabled = wifiEnabled,
            wifiConnected = wifiConnected,
            bluetoothEnabled = bluetoothEnabled,
            mobileDataEnabled = mobileDataEnabled,
            airplaneModeOn = airplaneModeOn,
            batterySaverOn = batterySaverOn,
            darkModeOn = darkModeOn,
            locationEnabled = locationEnabled,
            nfcEnabled = nfcEnabled,
            nfcSupported = nfcSupported,
            ringerMode = ringerMode,
            canWriteSettings = canWrite,
            brightness = brightness,
            volume = volume
        )
    }

    fun applySystemBrightness(context: Context, fraction: Float): Boolean {
        if (!Settings.System.canWrite(context)) return false
        return runCatching {
            val cr = context.contentResolver
            Settings.System.putInt(
                cr,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
            )
            val sysVal = brightnessToSystemInt(fraction)
            Settings.System.putInt(cr, Settings.System.SCREEN_BRIGHTNESS, sysVal)
            context.findActivity()?.window?.let { win ->
                val lp = win.attributes
                lp.screenBrightness = fraction.coerceIn(0.02f, 1f)
                win.attributes = lp
            }
            true
        }.getOrDefault(false)
    }

    fun resetWindowBrightnessOverride(context: Context) {
        runCatching {
            context.findActivity()?.window?.let { win ->
                val lp = win.attributes
                lp.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                win.attributes = lp
            }
        }
    }

    fun applyMediaVolume(context: Context, fraction: Float) {
        runCatching {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
            val target = (fraction.coerceIn(0f, 1f) * max).toInt().coerceIn(0, max)
            am.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
        }
    }

    fun toggleRingerMode(context: Context): Int {
        return runCatching {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                ?: return AudioManager.RINGER_MODE_NORMAL
            val next = if (am.ringerMode == AudioManager.RINGER_MODE_NORMAL) {
                AudioManager.RINGER_MODE_VIBRATE
            } else {
                AudioManager.RINGER_MODE_NORMAL
            }
            am.ringerMode = next
            next
        }.getOrDefault(AudioManager.RINGER_MODE_NORMAL)
    }

    fun openConnectivityPanel(context: Context, fallbackAction: String) {
        val launched = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching {
                context.startActivity(
                    Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
                true
            }.getOrDefault(false)
        } else false

        if (!launched) {
            runCatching {
                context.startActivity(Intent(fallbackAction).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        }
    }

    fun isNotificationListenerEnabled(context: Context): Boolean {
        return runCatching {
            val flat = Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners"
            ) ?: return false
            flat.contains(context.packageName)
        }.getOrDefault(false)
    }

    fun isDefaultLauncher(context: Context): Boolean {
        return runCatching {
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            val res = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.resolveActivity(intent, PackageManager.ResolveInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.resolveActivity(intent, 0)
            }
            res?.activityInfo?.packageName == context.packageName
        }.getOrDefault(false)
    }

    private tailrec fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }
}
