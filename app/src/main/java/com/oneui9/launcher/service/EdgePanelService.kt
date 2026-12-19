package com.oneui9.launcher.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Outline
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.hardware.camera2.CameraManager
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.ViewOutlineProvider
import android.view.WindowManager
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.app.NotificationCompat
import com.oneui9.launcher.data.AppRepository
import com.oneui9.launcher.data.LauncherPrefs

class EdgePanelService : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var prefs: LauncherPrefs
    private var handleView: View? = null
    private var panelView: View? = null
    private var isTorchOn = false

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        prefs = LauncherPrefs(this)
        startForegroundNotification()
        if (Settings.canDrawOverlays(this)) {
            showEdgeHandle()
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        prefs = LauncherPrefs(this)
        removeViews()
        if (prefs.edgeEnabled && Settings.canDrawOverlays(this)) {
            showEdgeHandle()
        }
        return START_STICKY
    }

    private fun startForegroundNotification() {
        val channelId = "oneui9_edge_channel"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(channelId, "One UI 9 Edge Panel", NotificationManager.IMPORTANCE_MIN)
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
        val notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle("One UI 9 Edge Panel активен")
            .setContentText("Прозрачное боковое меню работает поверх приложений")
            .setSmallIcon(android.R.drawable.ic_menu_more)
            .setOngoing(true)
            .build()
        startForeground(1001, notification)
    }

    private fun showEdgeHandle() {
        val density = resources.displayMetrics.density
        val handle = View(this).apply {
            background = GradientDrawable().apply {
                cornerRadius = 12f * density
                setColor(Color.WHITE)
            }
            alpha = prefs.edgeHandleAlpha.coerceIn(0.05f, 1f)
            setOnClickListener { toggleEdgePanel() }
        }

        val screenH = resources.displayMetrics.heightPixels
        val params = WindowManager.LayoutParams(
            (7 * density).toInt(),
            (86 * density).toInt(),
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = (if (prefs.edgeRightSide) Gravity.END else Gravity.START) or Gravity.TOP
            y = (screenH * (prefs.edgeHandlePosPercent / 100f)).toInt()
        }

        handleView = handle
        windowManager.addView(handle, params)
    }

    private fun toggleEdgePanel() {
        if (panelView != null) {
            windowManager.removeView(panelView)
            panelView = null
            return
        }

        val density = resources.displayMetrics.density
        val bgAlphaInt = (prefs.edgePanelBgAlpha * 255).toInt().coerceIn(0, 230)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding((10 * density).toInt(), (14 * density).toInt(), (10 * density).toInt(), (14 * density).toInt())
            background = GradientDrawable().apply {
                cornerRadius = 26f * density
                setColor(Color.argb(bgAlphaInt, 18, 22, 32))
                if (bgAlphaInt > 10) {
                    setStroke((1 * density).toInt(), Color.argb(45, 255, 255, 255))
                }
            }
        }

        val closeBtn = TextView(this).apply {
            text = "✕"
            setTextColor(Color.WHITE)
            textSize = 15f
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, (10 * density).toInt())
            setOnClickListener { toggleEdgePanel() }
        }
        root.addView(closeBtn)

        val torchBtn = TextView(this).apply {
            text = if (isTorchOn) "🔦 ВКЛ" else "🔦"
            setTextColor(Color.WHITE)
            textSize = 13f
            gravity = Gravity.CENTER
            setPadding((8 * density).toInt(), (8 * density).toInt(), (8 * density).toInt(), (8 * density).toInt())
            background = GradientDrawable().apply {
                cornerRadius = 18f * density
                setColor(Color.argb(110, 15, 23, 42))
            }
            setOnClickListener {
                toggleTorch()
                text = if (isTorchOn) "🔦 ВКЛ" else "🔦"
            }
        }
        root.addView(torchBtn)

        val scroll = ScrollView(this).apply {
            isVerticalScrollBarEnabled = false
        }
        val appColumn = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(0, (12 * density).toInt(), 0, 0)
        }

        val iconSizePx = (48 * density).toInt()
        val apps = AppRepository.loadInstalledAppsSync(this).take(12)
        apps.forEach { app ->
            val icon = ImageView(this).apply {
                setImageBitmap(app.rawBitmap)
                scaleType = ImageView.ScaleType.CENTER_CROP
                clipToOutline = true
                outlineProvider = object : ViewOutlineProvider() {
                    override fun getOutline(view: View, outline: Outline) {
                        outline.setRoundRect(0, 0, view.width, view.height, view.width * 0.34f)
                    }
                }
                layoutParams = LinearLayout.LayoutParams(iconSizePx, iconSizePx).apply {
                    bottomMargin = (12 * density).toInt()
                }
                setOnClickListener {
                    toggleEdgePanel()
                    AppRepository.launchApp(this@EdgePanelService, app.packageName)
                }
            }
            appColumn.addView(icon)
        }
        scroll.addView(appColumn)
        root.addView(scroll)

        val params = WindowManager.LayoutParams(
            (80 * density).toInt(),
            (resources.displayMetrics.heightPixels * 0.66f).toInt(),
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = (if (prefs.edgeRightSide) Gravity.END else Gravity.START) or Gravity.CENTER_VERTICAL
            x = (10 * density).toInt()
        }

        panelView = root
        windowManager.addView(root, params)
    }

    private fun toggleTorch() {
        try {
            val cm = getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val cameraId = cm.cameraIdList.firstOrNull() ?: return
            isTorchOn = !isTorchOn
            cm.setTorchMode(cameraId, isTorchOn)
        } catch (_: Exception) {}
    }

    private fun removeViews() {
        handleView?.let { runCatching { windowManager.removeView(it) } }
        panelView?.let { runCatching { windowManager.removeView(it) } }
        handleView = null
        panelView = null
    }

    override fun onDestroy() {
        removeViews()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
