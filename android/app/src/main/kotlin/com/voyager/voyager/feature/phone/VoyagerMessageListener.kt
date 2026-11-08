package com.voyager.voyager.feature.phone

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/**
 * Opt-in notification access for messaging previews.
 * A normal app is not the default SMS app, so Voyager does not request
 * RECEIVE_SMS. Previews exist only after the user enables this listener and
 * the in-app consent switch.
 */
class VoyagerMessageListener : NotificationListenerService() {
    override fun onListenerConnected() {
        MessagePreviewHub.setConnected(true)
    }

    override fun onListenerDisconnected() {
        MessagePreviewHub.setConnected(false)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val notification = sbn.notification ?: return
        val extras = notification.extras ?: return
        val messaging = notification.category == Notification.CATEGORY_MESSAGE ||
            extras.containsKey(Notification.EXTRA_MESSAGES) ||
            extras.containsKey(Notification.EXTRA_CONVERSATION_TITLE)
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()
        val title = extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)?.toString()
            ?: extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
        val preview = messagePreviewOrNull(
            consent = MessagePreviewHub.consent.value,
            messaging = messaging,
            title = title,
            text = text,
            atEpochMs = sbn.postTime,
        ) ?: return
        MessagePreviewHub.add(preview)
    }

    companion object {
        fun isEnabled(context: Context): Boolean {
            val enabled = Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners",
            ) ?: return false
            val component = ComponentName(context, VoyagerMessageListener::class.java).flattenToString()
            return enabled.split(':').any { it.equals(component, ignoreCase = true) }
        }
    }
}
