package me.rerere.rikkahub.data.model

import me.rerere.ai.ui.UIMessage
import me.rerere.rikkahub.data.datastore.Settings
import me.rerere.rikkahub.data.repository.memoryId
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.uuid.Uuid

class CharacterRollbackAssistantTest {
    @Test
    fun `only enabled personas survive in order without variable expansion`() {
        val character = Character(
            name = "Mira",
            description = "description",
            scenario = "scenario",
            exampleMessages = "example",
            depthPrompt = "depth",
            promptModules = listOf(
                PromptModule(kind = PromptModuleKind.PERSONA, content = "second {{char}}", order = 2),
                PromptModule(kind = PromptModuleKind.SCENARIO, content = "module scenario"),
                PromptModule(kind = PromptModuleKind.PERSONA, content = "first", order = 1),
                PromptModule(kind = PromptModuleKind.PERSONA, content = "disabled", enabled = false),
                PromptModule(kind = PromptModuleKind.OUTPUT_RULES, content = "rules"),
                PromptModule(kind = PromptModuleKind.GUARDRAIL, content = "guardrail"),
                PromptModule(kind = PromptModuleKind.CUSTOM, content = "custom"),
            ),
        )
        assertEquals("first\n\nsecond {{char}}", character.toRollbackAssistant(Settings()).systemPrompt)
    }

    @Test
    fun `legacy prompt then description are fallbacks for blank persona`() {
        val character = Character(characterSystemPrompt = "legacy", description = "description")
        assertEquals("legacy", character.toRollbackAssistant(Settings()).systemPrompt)
        val blank = listOf(PromptModule(kind = PromptModuleKind.PERSONA, content = "  "))
        assertEquals("legacy", character.copy(promptModules = blank).toRollbackAssistant(Settings()).systemPrompt)
        assertEquals("description", character.copy(characterSystemPrompt = "", promptModules = blank)
            .toRollbackAssistant(Settings()).systemPrompt)
        assertEquals("", Character().toRollbackAssistant(Settings()).systemPrompt)
    }

    @Test
    fun `conversion preserves the complete existing mapping except system prompt`() {
        val id = Uuid.random()
        val character = Character(
            id = id, name = "kept", avatar = Avatar.Emoji("🌙"),
            characterSystemPrompt = "persona", scenario = "discarded", firstMessage = "hello",
            temperature = 0.7f, topP = 0.8f, contextMessageLimit = 30, streamOutput = false,
            enableMemory = true, autoConsolidateMemory = false, enableRecentChatsReference = true,
            chatModelId = Uuid.random(), maxTokens = 1234, mcpServers = setOf(Uuid.random()),
            enabledSkills = setOf("skill"), lorebookIds = setOf(Uuid.random()),
            workspaceId = Uuid.random(), background = "background", backgroundOpacity = 0.4f,
        )
        val settings = Settings()
        val result = character.toRollbackAssistant(settings)
        assertEquals(
            character.toAssistant(settings).copy(systemPrompt = "persona", presetMessages = result.presetMessages),
            result,
        )
        assertEquals(id.toString(), result.memoryId)
        assertEquals("hello", result.presetMessages.single().toText())
        val explicit = listOf(UIMessage.assistant("explicit"))
        assertEquals(explicit, character.copy(presetMessages = explicit).toRollbackAssistant(settings).presetMessages)
    }
}
