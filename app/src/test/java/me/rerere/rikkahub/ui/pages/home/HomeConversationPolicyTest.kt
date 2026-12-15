package me.rerere.rikkahub.ui.pages.home

import me.rerere.rikkahub.data.datastore.Settings
import me.rerere.rikkahub.data.datastore.UiMode
import me.rerere.rikkahub.data.model.Character
import me.rerere.rikkahub.data.model.Conversation
import me.rerere.rikkahub.data.model.GROUP_CHAT_ASSISTANT_ID
import me.rerere.rikkahub.data.model.PULSE_ASSISTANT_ID
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.uuid.Uuid

class HomeConversationPolicyTest {
    @Test fun eachModeShowsOnlyItsOwnConversations() {
        val character = Character()
        val chats = listOf(
            Conversation.ofId(Uuid.random()),
            Conversation.ofId(Uuid.random(), assistantId = character.id),
            Conversation.ofId(Uuid.random(), assistantId = GROUP_CHAT_ASSISTANT_ID),
            Conversation.ofId(Uuid.random(), assistantId = PULSE_ASSISTANT_ID)
        )
        listOf(UiMode.CHAT, UiMode.ROLE, UiMode.GROUP, UiMode.PULSE).forEachIndexed { i, mode ->
            val settings = Settings(uiMode = mode, characters = listOf(character))
            chats.forEachIndexed { j, chat ->
                org.junit.Assert.assertEquals("$mode / $j", i == j, chat.visibleInImHome(settings))
            }
        }
    }

    @Test
    fun workConversationIsVisible() {
        assertTrue(Conversation.ofId(Uuid.random()).visibleInImHome(Settings()))
    }

    @Test
    fun groupAndPulseAreExcluded() {
        assertFalse(Conversation.ofId(Uuid.random(), assistantId = GROUP_CHAT_ASSISTANT_ID).visibleInImHome(Settings()))
        assertFalse(Conversation.ofId(Uuid.random(), assistantId = PULSE_ASSISTANT_ID).visibleInImHome(Settings()))
    }

    @Test
    fun currentAndDeletedCharactersAreExcluded() {
        val character = Character()
        val conversation = Conversation.ofId(Uuid.random(), assistantId = character.id)
        assertFalse(conversation.visibleInImHome(Settings(characters = listOf(character))))
        assertFalse(conversation.visibleInImHome(Settings(deletedCharacterIds = setOf(character.id))))
    }

    @Test
    fun updatedSettingsChangeVisibilityWithoutChangingTheConversation() {
        val character = Character()
        val conversation = Conversation.ofId(Uuid.random(), assistantId = character.id)
        assertTrue(conversation.visibleInImHome(Settings()))
        assertFalse(conversation.visibleInImHome(Settings(characters = listOf(character))))
    }
}
