package com.voyager.voyager.feature.phone

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class MessageSource { SMS, NOTIFICATION }

data class MessagePreview(
    val sender: String,
    val body: String,
    val atEpochMs: Long,
    val source: MessageSource = MessageSource.NOTIFICATION,
)

enum class MessageReadiness {
    DISABLED,
    UNBOUND,
    EMPTY,
    READY,
}

/**
 * In-memory message previews for the current process. Nothing here is written
 * to disk or to logs. Consent gates both storage and read-aloud.
 */
object MessagePreviewHub {
    const val MAX_RETAINED = 10
    const val MAX_BODY = 500
    const val MAX_SENDER = 80

    private val _messages = MutableStateFlow<List<MessagePreview>>(emptyList())
    val messages: StateFlow<List<MessagePreview>> = _messages.asStateFlow()
    private var notificationConsent = false
    private var notificationConnected = false
    private var smsConnected = false

    fun setNotificationConsent(enabled: Boolean) {
        notificationConsent = enabled
        if (!enabled) discard(MessageSource.NOTIFICATION)
    }

    fun setNotificationConnected(connected: Boolean) {
        notificationConnected = connected
        if (!connected) discard(MessageSource.NOTIFICATION)
    }

    fun setSmsConnected(connected: Boolean) {
        smsConnected = connected
        if (!connected) discard(MessageSource.SMS)
    }

    private fun discard(source: MessageSource) {
        _messages.value = _messages.value.filterNot { it.source == source }
    }

    fun accepts(source: MessageSource): Boolean = when (source) {
        MessageSource.SMS -> smsConnected
        MessageSource.NOTIFICATION -> notificationConsent && notificationConnected
    }

    fun add(preview: MessagePreview) {
        if (!accepts(preview.source)) return
        _messages.value = (listOf(preview) + _messages.value).take(MAX_RETAINED)
    }

    fun readiness(): MessageReadiness = when {
        !smsConnected && !notificationConsent -> MessageReadiness.DISABLED
        !smsConnected && !notificationConnected -> MessageReadiness.UNBOUND
        _messages.value.isEmpty() -> MessageReadiness.EMPTY
        else -> MessageReadiness.READY
    }

    fun readAloudText(): String? {
        if (readiness() != MessageReadiness.READY) return null
        val latest = _messages.value.firstOrNull() ?: return null
        val sender = latest.sender.ifBlank { "Message" }
        return "$sender. ${latest.body}".take(240)
    }
}

fun messagePreviewOrNull(
    consent: Boolean,
    messaging: Boolean,
    title: String?,
    text: String?,
    atEpochMs: Long,
    source: MessageSource = MessageSource.NOTIFICATION,
): MessagePreview? {
    if (!consent || !messaging) return null
    val body = sanitize(text, MessagePreviewHub.MAX_BODY)
    if (body.isEmpty()) return null
    return MessagePreview(
        sender = sanitize(title, MessagePreviewHub.MAX_SENDER),
        body = body,
        atEpochMs = atEpochMs,
        source = source,
    )
}

private fun sanitize(value: String?, limit: Int): String =
    value?.replace(Regex("[\\u0000-\\u001f]"), " ")?.trim()?.take(limit).orEmpty()
