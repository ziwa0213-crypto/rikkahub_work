package me.rerere.rikkahub.service.character

import me.rerere.rikkahub.data.model.Conversation
import me.rerere.rikkahub.data.model.GROUP_CHAT_ASSISTANT_ID
import me.rerere.rikkahub.data.model.PULSE_ASSISTANT_ID
import org.junit.Assert.*
import org.junit.Test
import kotlin.uuid.Uuid

class PresenceConversationSelectionTest {
    private val characterId = Uuid.random()
    private fun conversation(owner: Uuid = characterId) = Conversation(assistantId = owner, messageNodes = emptyList())

    @Test fun `valid default wins over recent conversation`() {
        val preferred = conversation()
        assertSame(preferred, selectPresenceConversation(characterId, preferred, conversation()))
    }

    @Test fun `missing or transferred default falls back to recent`() {
        val recent = conversation()
        assertSame(recent, selectPresenceConversation(characterId, null, recent))
        assertSame(recent, selectPresenceConversation(characterId, conversation(Uuid.random()), recent))
    }

    @Test fun `no valid conversation leaves creation to caller`() {
        assertNull(selectPresenceConversation(characterId, null, null))
        assertNull(selectPresenceConversation(characterId, conversation(Uuid.random()), conversation(Uuid.random())))
    }

    @Test fun `group and pulse conversations cannot be selected even with matching owner`() {
        for (owner in listOf(GROUP_CHAT_ASSISTANT_ID, PULSE_ASSISTANT_ID)) {
            assertNull(selectPresenceConversation(owner, conversation(owner), conversation(owner)))
        }
    }
}
