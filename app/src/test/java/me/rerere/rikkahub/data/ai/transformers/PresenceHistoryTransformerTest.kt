package me.rerere.rikkahub.data.ai.transformers

import me.rerere.ai.core.MessageRole
import me.rerere.ai.ui.UIMessage
import me.rerere.ai.ui.UIMessageAnnotation
import me.rerere.ai.ui.UIMessagePart
import me.rerere.rikkahub.utils.JsonInstant
import org.junit.Assert.*
import org.junit.Test

class PresenceHistoryTransformerTest {
    @Test fun `proactive annotation survives storage serialization`() {
        val message = UIMessage(role = MessageRole.ASSISTANT, parts = listOf(UIMessagePart.Text("hello")),
            annotations = listOf(UIMessageAnnotation.PresenceInitiated))
        val json = JsonInstant.encodeToString(message)
        assertTrue(json.contains("presence_initiated"))
        assertEquals(message, JsonInstant.decodeFromString<UIMessage>(json))
    }
    @Test fun `request marker is idempotent keeps assistant role and leaves source untouched`() {
        val proactive = UIMessage(role = MessageRole.ASSISTANT, parts = listOf(UIMessagePart.Text("hello")),
            annotations = listOf(UIMessageAnnotation.PresenceInitiated))
        val normal = proactive.copy(annotations = emptyList())
        val user = proactive.copy(role = MessageRole.USER)
        val source = listOf(proactive, normal, user)
        val marked = applyPresenceHistory(source)
        assertEquals("（这条是你主动发起的）hello", (marked[0].parts.single() as UIMessagePart.Text).text)
        assertEquals(MessageRole.ASSISTANT, marked[0].role)
        assertEquals(proactive.id, marked[0].id)
        assertEquals("hello", (source[0].parts.single() as UIMessagePart.Text).text)
        assertSame(normal, marked[1])
        assertSame(user, marked[2])
        assertEquals(marked, applyPresenceHistory(marked))
    }
}
