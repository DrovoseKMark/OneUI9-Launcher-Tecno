package com.oneui9.launcher.data

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Immutable
data class InstalledApp(
    val label: String,
    val packageName: String,
    val iconBitmap: ImageBitmap,
    val monochromeBitmap: ImageBitmap?,
    val rawBitmap: Bitmap
)

object AppRepository {
    @Volatile
    private var cachedApps: List<InstalledApp>? = null

    suspend fun loadInstalledAppsAsync(context: Context, forceRefresh: Boolean = false): List<InstalledApp> {
        if (!forceRefresh) {
            cachedApps?.let { return it }
        }
        return withContext(Dispatchers.IO) {
            val loaded = loadInstalledAppsSync(context)
            cachedApps = loaded
            loaded
        }
    }

    fun loadInstalledAppsSync(context: Context): List<InstalledApp> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = pm.queryIntentActivities(intent, 0)
        return resolveInfos
            .filter { it.activityInfo.packageName != context.packageName }
            .distinctBy { it.activityInfo.packageName }
            .map { info ->
                val label = info.loadLabel(pm).toString()
                val drawable = info.loadIcon(pm)
                val fullBmp = renderDrawable(drawable, 144)
                val monoBmp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && drawable is AdaptiveIconDrawable) {
                    drawable.monochrome?.let { renderDrawable(it, 128).asImageBitmap() }
                } else {
                    null
                }
                InstalledApp(
                    label = label,
                    packageName = info.activityInfo.packageName,
                    iconBitmap = fullBmp.asImageBitmap(),
                    monochromeBitmap = monoBmp,
                    rawBitmap = fullBmp
                )
            }
            .sortedBy { it.label.lowercase() }
    }

    fun pickSmartDockApps(apps: List<InstalledApp>): List<InstalledApp> {
        val priorityKeywords = listOf("dialer", "phone", "messaging", "sms", "chrome", "browser", "gallery", "photos", "camera", "telegram", "whatsapp")
        val picked = mutableListOf<InstalledApp>()
        for (kw in priorityKeywords) {
            if (picked.size >= 5) break
            val match = apps.firstOrNull { app ->
                picked.none { it.packageName == app.packageName } &&
                    (app.packageName.lowercase().contains(kw) || app.label.lowercase().contains(kw))
            }
            if (match != null) picked.add(match)
        }
        for (app in apps) {
            if (picked.size >= 5) break
            if (picked.none { it.packageName == app.packageName }) picked.add(app)
        }
        return picked
    }

    fun launchApp(context: Context, packageName: String) {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
        if (launchIntent != null) {
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(launchIntent)
        }
    }

    private fun renderDrawable(drawable: Drawable, sizePx: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, sizePx, sizePx)
        drawable.draw(canvas)
        return bitmap
    }
}
