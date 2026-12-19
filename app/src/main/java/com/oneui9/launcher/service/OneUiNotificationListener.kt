package com.oneui9.launcher.service

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class SimpleNotification(
    val key: String,
    val appName: String,
    val title: String,
    val text: String
)

class OneUiNotificationListener : NotificationListenerService() {

    companion object {
        private val _notifications = MutableStateFlow<List<SimpleNotification>>(emptyList())
        val notifications: StateFlow<List<SimpleNotification>> = _notifications
        var instance: OneUiNotificationListener? = null
            private set
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        instance = this
        refreshNotifications()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        refreshNotifications()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        refreshNotifications()
    }

    fun dismissNotification(key: String) {
        cancelNotification(key)
        refreshNotifications()
    }

    fun dismissAll() {
        cancelAllNotifications()
        _notifications.value = emptyList()
    }

    private fun refreshNotifications() {
        val active = activeNotifications ?: return
        val pm = packageManager
        _notifications.value = active
            .filter { it.isClearable }
            .mapNotNull { sbn ->
                val extras = sbn.notification.extras
                val title = extras.getCharSequence("android.title")?.toString() ?: return@mapNotNull null
                val text = extras.getCharSequence("android.text")?.toString().orEmpty()
                val appLabel = try {
                    pm.getApplicationLabel(pm.getApplicationInfo(sbn.packageName, 0)).toString()
                } catch (_: Exception) {
                    sbn.packageName
                }
                SimpleNotification(sbn.key, appLabel, title, text)
            }
    }
}
