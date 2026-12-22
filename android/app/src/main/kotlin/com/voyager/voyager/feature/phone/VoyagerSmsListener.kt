package com.voyager.voyager.feature.phone

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.provider.Telephony
import androidx.core.content.ContextCompat
import java.io.Closeable

/** Receives new SMS only for this process; never queries or persists the inbox. */
class VoyagerSmsListener(private val context: Context) : Closeable {
    private var registered = false
    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION || !permitted()) return
            val parts = Telephony.Sms.Intents.getMessagesFromIntent(intent).orEmpty()
            if (parts.isEmpty()) return
            val preview = messagePreviewOrNull(
                consent = MessagePreviewHub.accepts(MessageSource.SMS),
                messaging = true,
                title = parts[0].displayOriginatingAddress,
                text = parts.joinToString("") { it.displayMessageBody.orEmpty() },
                atEpochMs = System.currentTimeMillis(),
                source = MessageSource.SMS,
            ) ?: return
            MessagePreviewHub.add(preview)
        }
    }

    fun permitted(): Boolean = ContextCompat.checkSelfPermission(context, Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED

    fun refresh() {
        val granted = permitted()
        if (granted && !registered) {
            // Android's telephony sender can run under a privileged non-system UID.
            // The signature permission authenticates it even on Android 14+.
            ContextCompat.registerReceiver(context, receiver, IntentFilter(Telephony.Sms.Intents.SMS_RECEIVED_ACTION),
                Manifest.permission.BROADCAST_SMS, null, ContextCompat.RECEIVER_EXPORTED)
            registered = true
        } else if (!granted && registered) {
            context.unregisterReceiver(receiver); registered = false
        }
        MessagePreviewHub.setSmsConnected(granted)
    }

    override fun close() {
        if (registered) context.unregisterReceiver(receiver)
        registered = false
        MessagePreviewHub.setSmsConnected(false)
    }
}
