package com.voyager.voyager.feature.phone

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MessagePreviewTest {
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
        MessagePreviewHub.clear()
        MessagePreviewHub.setConnected(true)
        MessagePreviewHub.setConsent(false)
        MessagePreviewHub.add(MessagePreview("Ada", "secret", 1))
        assertEquals(MessageReadiness.DISABLED, MessagePreviewHub.readiness())
        assertNull(MessagePreviewHub.readAloudText())

        MessagePreviewHub.setConsent(true)
        assertEquals(MessageReadiness.EMPTY, MessagePreviewHub.readiness())
        repeat(12) { index ->
            MessagePreviewHub.add(MessagePreview("Ada", "message $index", index.toLong()))
        }
        assertEquals(MessagePreviewHub.MAX_RETAINED, MessagePreviewHub.messages.value.size)
        assertEquals("message 11", MessagePreviewHub.messages.value.first().body)
        assertEquals("Ada. message 11", MessagePreviewHub.readAloudText())
        val previous = MessagePreviewHub.messages.value.first()
        val incoming = MessagePreview("Bea", "new", 99)
        val capped = listOf(incoming) + MessagePreviewHub.messages.value.drop(1)
        assertEquals(MessagePreviewHub.MAX_RETAINED, capped.size)
        assertEquals(incoming, newestUnseenMessage(previous, capped))
        assertNull(newestUnseenMessage(incoming, capped))

        MessagePreviewHub.setConsent(false)
        assertTrue(MessagePreviewHub.messages.value.isEmpty())
        MessagePreviewHub.setConnected(false)
    }

    @Test
    fun missingNotificationAccessIsNotReportedAsAnEmptyInbox() {
        MessagePreviewHub.clear()
        MessagePreviewHub.setConnected(false)
        MessagePreviewHub.setConsent(true)
        assertEquals(MessageReadiness.UNBOUND, MessagePreviewHub.readiness())
        MessagePreviewHub.setConsent(false)
    }
}
