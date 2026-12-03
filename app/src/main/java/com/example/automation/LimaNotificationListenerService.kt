package com.example.automation

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class LimaNotificationListenerService : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        _isConnected.value = true
        refreshActiveNotifications()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        _isConnected.value = false
        _summaries.value = emptyList()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        refreshActiveNotifications()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        refreshActiveNotifications()
    }

    private fun refreshActiveNotifications() {
        val list = runCatching {
            activeNotifications.orEmpty()
                .filter { !it.isOngoing }
                .take(8)
                .mapNotNull { sbn ->
                    val extras = sbn.notification?.extras ?: return@mapNotNull null
                    val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim()
                    val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim()
                    if (title.isNullOrBlank() && text.isNullOrBlank()) null
                    else listOfNotNull(title, text).joinToString(": ")
                }
        }.getOrDefault(emptyList())
        _summaries.value = list
    }

    companion object {
        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

        private val _summaries = MutableStateFlow<List<String>>(emptyList())
        val summaries: StateFlow<List<String>> = _summaries.asStateFlow()
    }
}
