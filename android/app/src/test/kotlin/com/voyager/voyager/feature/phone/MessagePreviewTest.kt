package com.voyager.voyager.feature.phone

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MessagePreviewTest {
    @After
    fun disconnectSources() {
        MessagePreviewHub.setSmsConnected(false)
        MessagePreviewHub.setNotificationConnected(false)
        MessagePreviewHub.setNotificationConsent(false)
    }

    @Test
    fun consentAndMessagingAreRequiredAndTextIsBounded() {
        assertNull(messagePreviewOrNull(consent = false, messaging = true, title = "Ada", text = "hello", atEpochMs = 1))
        assertNull(messagePreviewOrNull(consent = true, messaging = false, title = "Ada", text = "hello", atEpochMs = 1))
        assertNull(messagePreviewOrNull(consent = true, messaging = true, title = "Ada", text = "  ", atEpochMs = 1))
        val preview = messagePreviewOrNull(
            consent = true,
            messaging = true,
            title = "Ada\n",
            text = "x".repeat(800),
            atEpochMs = 5,
        )
        requireNotNull(preview)
        assertEquals("Ada", preview.sender)
        assertEquals(MessagePreviewHub.MAX_BODY, preview.body.length)
        assertTrue(preview.body.all { it == 'x' })
    }

    @Test
    fun hubKeepsOnlyTheNewestMessagesAndReadsTheLatestAloud() {
        MessagePreviewHub.setNotificationConnected(true)
        MessagePreviewHub.setNotificationConsent(false)
        MessagePreviewHub.add(MessagePreview("Ada", "secret", 1))
        assertEquals(MessageReadiness.DISABLED, MessagePreviewHub.readiness())
        assertNull(MessagePreviewHub.readAloudText())

        MessagePreviewHub.setNotificationConsent(true)
        assertEquals(MessageReadiness.EMPTY, MessagePreviewHub.readiness())
        repeat(12) { index ->
            MessagePreviewHub.add(MessagePreview("Ada", "message $index", index.toLong()))
        }
        assertEquals(MessagePreviewHub.MAX_RETAINED, MessagePreviewHub.messages.value.size)
        assertEquals("message 11", MessagePreviewHub.messages.value.first().body)
        assertEquals("Ada. message 11", MessagePreviewHub.readAloudText())
        assertEquals("message 2", MessagePreviewHub.messages.value.last().body)

        MessagePreviewHub.setNotificationConsent(false)
        assertTrue(MessagePreviewHub.messages.value.isEmpty())
        MessagePreviewHub.setNotificationConnected(false)
    }

    @Test
    fun missingNotificationAccessIsNotReportedAsAnEmptyInbox() {
        MessagePreviewHub.setNotificationConnected(false)
        MessagePreviewHub.setNotificationConsent(true)
        assertEquals(MessageReadiness.UNBOUND, MessagePreviewHub.readiness())
        MessagePreviewHub.setNotificationConsent(false)
    }

    @Test
    fun smsPermissionDoesNotOptIntoOtherMessagingApps() {
        MessagePreviewHub.setSmsConnected(true)
        MessagePreviewHub.setNotificationConnected(true)
        MessagePreviewHub.add(MessagePreview("Chat", "ignored", 1))
        assertEquals(MessageReadiness.EMPTY, MessagePreviewHub.readiness())
        assertNull(MessagePreviewHub.readAloudText())

        val sms = MessagePreview("SMS", "kept", 2, MessageSource.SMS)
        MessagePreviewHub.add(sms)
        MessagePreviewHub.setNotificationConsent(true)
        MessagePreviewHub.add(MessagePreview("Chat", "new", 3))
        assertEquals("Chat. new", MessagePreviewHub.readAloudText())
        MessagePreviewHub.setNotificationConsent(false)
        assertEquals(listOf(sms), MessagePreviewHub.messages.value)
        assertEquals("SMS. kept", MessagePreviewHub.readAloudText())
    }

    @Test
    fun losingSmsPermissionRemovesOnlySmsAndBlocksLateDelivery() {
        MessagePreviewHub.setNotificationConsent(true)
        MessagePreviewHub.setNotificationConnected(true)
        val chat = MessagePreview("Chat", "kept", 1)
        MessagePreviewHub.add(chat)
        MessagePreviewHub.setSmsConnected(true)
        val sms = MessagePreview("SMS", "new", 2, MessageSource.SMS)
        MessagePreviewHub.add(sms)
        assertEquals("SMS. new", MessagePreviewHub.readAloudText())

        MessagePreviewHub.setSmsConnected(false)
        MessagePreviewHub.add(sms)
        assertEquals(listOf(chat), MessagePreviewHub.messages.value)
        MessagePreviewHub.setNotificationConnected(false)
        MessagePreviewHub.add(chat)
        assertTrue(MessagePreviewHub.messages.value.isEmpty())
        assertEquals(MessageReadiness.UNBOUND, MessagePreviewHub.readiness())
        assertNull(MessagePreviewHub.readAloudText())
    }
}
