package me.rerere.rikkahub.service.character

import me.rerere.ai.ui.UIMessage
import me.rerere.rikkahub.data.event.GenerationOutcome
import org.junit.Assert.*
import org.junit.Test
import kotlin.uuid.Uuid

class PresenceCompletionTest {
    private val characterId = Uuid.random()
    private val conversationId = Uuid.random()
    private fun event(result: SpeakResult) = presenceCompletionEvent(result, characterId, conversationId, "Role")

    @Test fun `committed response produces one sanitized completion for the correct conversation`() {
        val event = event(SpeakResult.Committed(UIMessage.assistant("Song 123456 sounds nice\nSecond line")))!!
        assertEquals(GenerationOutcome.SUCCESS, event.outcome)
        assertEquals(conversationId, event.conversationId)
        assertEquals(characterId, event.presenceCharacterId)
        assertEquals("Role", event.senderName)
        assertEquals("Song *** sounds nice", event.contentPreview)
    }

    @Test fun `silent blank and unknown do not produce completion notifications`() {
        assertNull(event(SpeakResult.Committed(null)))
        assertNull(event(SpeakResult.Committed(UIMessage.assistant("  "))))
        assertNull(event(SpeakResult.Unknown))
    }

    @Test fun `confirmed generation failure uses the common failure notification event`() {
        val event = event(SpeakResult.NotCommitted)!!
        assertEquals(GenerationOutcome.FAILED, event.outcome)
        assertEquals(characterId, event.presenceCharacterId)
        assertNull(event.contentPreview)
        assertNull(event.failureMessage)
    }

    @Test fun `autonomous notification requires background enabled notification and safe enabled presence`() {
        assertTrue(shouldNotifyPresence(false, true, true, false))
        assertFalse(shouldNotifyPresence(true, true, true, false))
        assertFalse(shouldNotifyPresence(false, false, true, false))
        assertFalse(shouldNotifyPresence(false, true, false, false))
        assertFalse(shouldNotifyPresence(false, true, true, true))
    }
}
