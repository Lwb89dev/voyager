package com.voyager.voyager.feature.phone

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class MessagePreview(
    val sender: String,
    val body: String,
    val atEpochMs: Long,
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
    private val _consent = MutableStateFlow(false)
    val consent: StateFlow<Boolean> = _consent.asStateFlow()
    private val _connected = MutableStateFlow(false)
    val connected: StateFlow<Boolean> = _connected.asStateFlow()

    fun setConsent(enabled: Boolean) {
        _consent.value = enabled
        if (!enabled) clear()
    }

    private var notificationConnected = false
    private var smsConnected = false
    fun setConnected(connected: Boolean) {
        notificationConnected = connected
        _connected.value = notificationConnected || smsConnected
    }
    fun setSmsConnected(connected: Boolean) {
        smsConnected = connected
        _connected.value = notificationConnected || smsConnected
    }

    fun clear() {
        _messages.value = emptyList()
    }

    fun add(preview: MessagePreview) {
        if (!_consent.value) return
        _messages.value = (listOf(preview) + _messages.value).take(MAX_RETAINED)
    }

    fun readiness(): MessageReadiness = when {
        !_consent.value -> MessageReadiness.DISABLED
        !_connected.value -> MessageReadiness.UNBOUND
        _messages.value.isEmpty() -> MessageReadiness.EMPTY
        else -> MessageReadiness.READY
    }

    fun readAloudText(): String? {
        if (readiness() != MessageReadiness.READY) return null
        val latest = _messages.value.first()
        val sender = latest.sender.ifBlank { "Message" }
        return "$sender. ${latest.body}".take(240)
    }
}

/**
 * The newest preview when it is not the one already shown to the driver.
 * A full inbox stays at [MessagePreviewHub.MAX_RETAINED], so size alone cannot
 * tell a new message from the previous list.
 */
internal fun newestUnseenMessage(
    previous: MessagePreview?,
    current: List<MessagePreview>,
): MessagePreview? {
    val newest = current.firstOrNull() ?: return null
    return newest.takeIf { it != previous }
}

fun messagePreviewOrNull(
    consent: Boolean,
    messaging: Boolean,
    title: String?,
    text: String?,
    atEpochMs: Long,
): MessagePreview? {
    if (!consent || !messaging) return null
    val body = sanitize(text, MessagePreviewHub.MAX_BODY)
    if (body.isEmpty()) return null
    return MessagePreview(
        sender = sanitize(title, MessagePreviewHub.MAX_SENDER),
        body = body,
        atEpochMs = atEpochMs,
    )
}

private fun sanitize(value: String?, limit: Int): String =
    value?.replace(Regex("[\\u0000-\\u001f]"), " ")?.trim()?.take(limit).orEmpty()
