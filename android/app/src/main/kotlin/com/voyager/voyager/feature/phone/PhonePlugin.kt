package com.voyager.voyager.feature.phone

import android.Manifest
import androidx.core.content.ContextCompat
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.runtime.Composable
import com.voyager.voyager.R
import com.voyager.voyager.core.plugin.PluginManifest
import com.voyager.voyager.core.plugin.VoyagerPlugin
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

object PhoneCapability {
    fun available(hasTelephony: Boolean, inCallServiceDeclared: Boolean, permissionGranted: Boolean): Boolean =
        hasTelephony && inCallServiceDeclared && permissionGranted
}

class PhonePlugin(private val context: Context) : VoyagerPlugin() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _available = MutableStateFlow(
        PhoneCapability.available(
            hasTelephony = context.packageManager.hasSystemFeature(PackageManager.FEATURE_TELEPHONY),
            inCallServiceDeclared = runCatching {
                context.packageManager.getServiceInfo(
                    ComponentName(context, VoyagerInCallService::class.java),
                    0,
                )
                true
            }.getOrDefault(false),
            permissionGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.ANSWER_PHONE_CALLS) == PackageManager.PERMISSION_GRANTED,
        ),
    )
    override val available: StateFlow<Boolean> = _available
    private val _wantsOverlay = MutableStateFlow(false)
    override val wantsOverlay: StateFlow<Boolean> = _wantsOverlay
    val state: StateFlow<CallInfo?> = CallStateBus.state
    val messages: StateFlow<List<MessagePreview>> = MessagePreviewHub.messages
    val messageConsent: StateFlow<Boolean> = MessagePreviewHub.consent
    val messageAccess: StateFlow<Boolean> = MessagePreviewHub.connected
    private val preferences = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private val phone = VoyagerPhoneListener(context.applicationContext)
    private val sms = VoyagerSmsListener(context.applicationContext)
    private var latestSeen: MessagePreview? = null
    private val _unseenMessage = MutableStateFlow(false)

    override val manifest = PluginManifest(
        id = ID,
        label = R.string.voyager_phone,
        icon = Icons.Rounded.Phone,
        order = 5,
        providesOverlay = true,
        overlayPriority = 3,
    )

    override suspend fun initialize() {
        refreshAvailability()
        scope.launch {
            state.collect { refreshOverlay() }
        }
        scope.launch {
            messages.collect { current ->
                val newest = newestUnseenMessage(latestSeen, current)
                if (newest != null) {
                    _unseenMessage.value = true
                    latestSeen = newest
                } else if (current.isEmpty()) {
                    latestSeen = null
                }
                refreshOverlay()
            }
        }
    }

    fun refreshAvailability() {
        phone.refresh()
        sms.refresh()
        val hasCalls = PhoneCapability.available(
            context.packageManager.hasSystemFeature(PackageManager.FEATURE_TELEPHONY),
            runCatching { context.packageManager.getServiceInfo(ComponentName(context, VoyagerInCallService::class.java), 0); true }.getOrDefault(false),
            ContextCompat.checkSelfPermission(context, Manifest.permission.ANSWER_PHONE_CALLS) == PackageManager.PERMISSION_GRANTED,
        )
        _available.value = hasCalls || sms.permitted()
        MessagePreviewHub.setConsent(preferences.getBoolean(PREF_MESSAGE_PREVIEWS, false) || sms.permitted())
    }

    fun setMessagePreviewsEnabled(enabled: Boolean) {
        preferences.edit().putBoolean(PREF_MESSAGE_PREVIEWS, enabled).apply()
        MessagePreviewHub.setConsent(enabled || sms.permitted())
        if (!enabled) {
            _unseenMessage.value = false
            latestSeen = null
        }
        refreshOverlay()
    }

    fun messageReadiness(): MessageReadiness = MessagePreviewHub.readiness()

    fun readAloudText(): String? = MessagePreviewHub.readAloudText()

    fun answer(): Boolean = CallStateBus.answer() || phone.answer()
    fun reject(): Boolean = CallStateBus.reject() || phone.reject()

    @Composable
    override fun FullscreenContent() = PhoneScreen(this)

    @Composable
    override fun OverlayContent() = PhoneScreen(this, compact = true)

    override fun onVisibilityChanged(visible: Boolean) {
        if (!visible) return
        _unseenMessage.value = false
        refreshOverlay()
    }

    override fun close() {
        phone.close()
        sms.close()
        MessagePreviewHub.clear()
        scope.cancel()
    }

    private fun refreshOverlay() {
        _wantsOverlay.value = state.value != null
    }

    companion object {
        const val ID = "phone"
        const val PREFS = "voyager_automotive"
        const val PREF_MESSAGE_PREVIEWS = "message_previews"
    }
}
