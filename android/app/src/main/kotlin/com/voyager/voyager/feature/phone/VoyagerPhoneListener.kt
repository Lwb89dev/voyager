package com.voyager.voyager.feature.phone

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.ContactsContract
import android.telecom.TelecomManager
import android.telephony.PhoneStateListener
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat
import java.io.Closeable
import kotlinx.coroutines.*

/** Observes calls after optional permission, including when Voyager is not the default dialer. */
@Suppress("DEPRECATION")
class VoyagerPhoneListener(private val context: Context) : Closeable {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val telephony = context.getSystemService(TelephonyManager::class.java)
    private var registered = false
    private var revision = 0L
    private var lastNumber = ""
    private val listener = object : PhoneStateListener() {
        override fun onCallStateChanged(state: Int, phoneNumber: String?) {
            val current = ++revision
            if (state == TelephonyManager.CALL_STATE_IDLE) {
                lastNumber = ""; CallStateBus.setExternal(null); return
            }
            if (!phoneNumber.isNullOrBlank()) lastNumber = phoneNumber
            val number = lastNumber
            val ringing = state == TelephonyManager.CALL_STATE_RINGING
            // Surface the call immediately; resolving a single incoming number must not delay it.
            CallStateBus.setExternal(CallInfo(number, ringing))
            if (number.isNotBlank() && permitted(Manifest.permission.READ_CONTACTS)) scope.launch {
                val name = withContext(Dispatchers.IO) { contactName(number) }
                if (revision == current && name != null) CallStateBus.setExternal(CallInfo(number, ringing, name))
            }
        }
    }

    fun refresh() {
        val allowed = permitted(Manifest.permission.READ_PHONE_STATE) &&
            permitted(Manifest.permission.ANSWER_PHONE_CALLS) &&
            context.packageManager.hasSystemFeature(PackageManager.FEATURE_TELEPHONY)
        if (allowed && !registered) registered = runCatching {
            telephony?.listen(listener, PhoneStateListener.LISTEN_CALL_STATE)
            telephony != null
        }.getOrDefault(false)
        else if (!allowed && registered) {
            telephony?.listen(listener, PhoneStateListener.LISTEN_NONE); registered = false
            revision++; lastNumber = ""; CallStateBus.setExternal(null)
        }
    }

    fun answer(): Boolean {
        if (Build.VERSION.SDK_INT < 26 || !permitted(Manifest.permission.ANSWER_PHONE_CALLS)) return false
        return runCatching {
            val telecom = context.getSystemService(TelecomManager::class.java) ?: return false
            telecom.acceptRingingCall(); true
        }.getOrDefault(false)
    }

    fun reject(): Boolean {
        if (Build.VERSION.SDK_INT < 28 || !permitted(Manifest.permission.ANSWER_PHONE_CALLS)) return false
        return runCatching { context.getSystemService(TelecomManager::class.java)?.endCall() == true }.getOrDefault(false)
    }

    private fun permitted(permission: String) = ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
    private fun contactName(number: String): String? = runCatching {
        val uri = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(number))
        context.contentResolver.query(uri, arrayOf(ContactsContract.PhoneLookup.DISPLAY_NAME), null, null, null)?.use {
            if (it.moveToFirst()) it.getString(0)?.takeIf(String::isNotBlank) else null
        }
    }.getOrNull()

    override fun close() {
        if (registered) telephony?.listen(listener, PhoneStateListener.LISTEN_NONE)
        registered = false; revision++; lastNumber = ""
        CallStateBus.setExternal(null); scope.cancel()
    }
}
