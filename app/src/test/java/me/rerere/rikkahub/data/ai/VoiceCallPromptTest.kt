package me.rerere.rikkahub.data.ai

import me.rerere.ai.core.Tool
import me.rerere.ai.provider.Model
import me.rerere.ai.provider.ProviderSetting
import me.rerere.rikkahub.data.datastore.Settings
import me.rerere.rikkahub.data.model.Assistant
import me.rerere.rikkahub.data.model.Character
import me.rerere.rikkahub.data.model.toAssistant
import me.rerere.rikkahub.ui.pages.chat.VOICE_CALL_OUTPUT_RULES
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.uuid.Uuid

class VoiceCallPromptTest {
    private fun prompt(voiceCall: Boolean, character: Character?): String {
        val settings = Settings(characters = listOfNotNull(character))
        return buildSystemPrompt(
            ChatTurnContext(
                settings = settings,
                assistant = (character?.toAssistant(settings) ?: Assistant()).copy(
                    allowConversationSystemPrompt = true,
                    enableMemory = false,
                ),
                model = Model(),
                providerSetting = ProviderSetting.OpenAI(),
                conversationId = Uuid.random(),
                conversationSystemPrompt = "Keep original persona",
                workspaceCwd = null,
                memories = emptyList(),
                tools = listOf(Tool("approval", "Approval", systemPrompt = { _, _ ->
                    "Keep approval rules"
                }, execute = { emptyList() })),
                character = character,
                voiceCall = voiceCall,
            ),
            emptyList(),
        )
    }

    @Test fun onlyAnOwnedVoiceTurnAddsRulesAndPreservesOtherInstructions() {
        val character = Character(name = "Role")
        val ordinary = prompt(false, character)
        val call = prompt(true, character)
        assertFalse(ordinary.contains("live voice call"))
        assertTrue(call.contains(VOICE_CALL_OUTPUT_RULES.trimIndent()))
        assertTrue(call.startsWith("Keep original persona"))
        assertTrue(call.contains("Keep approval rules"))
        assertEquals(ordinary, prompt(false, character))
    }

    @Test fun voiceFlagWithoutACharacterDoesNotChangeWorkPrompt() {
        assertEquals(prompt(false, null), prompt(true, null))
    }
}
