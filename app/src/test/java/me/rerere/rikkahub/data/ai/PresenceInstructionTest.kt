package me.rerere.rikkahub.data.ai

import me.rerere.ai.core.Tool
import me.rerere.ai.provider.Model
import me.rerere.ai.provider.ProviderSetting
import me.rerere.rikkahub.data.datastore.Settings
import me.rerere.rikkahub.data.model.*
import org.junit.Assert.*
import org.junit.Test
import kotlin.uuid.Uuid

class PresenceInstructionTest {
    @Test fun `presence guidance is independent from persona and includes privacy and explicit screenshot consent`() {
        val character = Character(name = "Role", presence = PresenceConfig(enabled = true))
        val target = StringBuilder("Custom persona")
        appendPresenceInstruction(target, character, true)
        assertTrue(target.startsWith("Custom persona\n\n【主动消息】"))
        assertTrue(target.contains("【当下感知】"))
        assertTrue(target.contains("先调用对应的 presence_* 工具"))
        assertTrue(target.contains("不要编造"))
        assertTrue(target.contains("用户明确要求查看屏幕"))
        assertTrue(target.contains("不要写进记忆或工作区"))
        assertEquals("", character.characterSystemPrompt)
    }

    @Test fun `disabled or missing character leaves prefix byte for byte unchanged`() {
        val character = Character(presence = PresenceConfig(enabled = true))
        val original = "Persona\n<memory>unchanged\u0000中文</memory>\n\n"
        for ((role, enabled) in listOf(null to true, character.copy(presence = PresenceConfig()) to true)) {
            val target = StringBuilder(original)
            appendPresenceInstruction(target, role, enabled)
            assertArrayEquals(original.toByteArray(), target.toString().toByteArray())
        }
    }

    @Test fun `autonomous prompt explains initiated history without inviting sense tools`() {
        val target = StringBuilder("Persona")
        appendPresenceInstruction(target, Character(presence = PresenceConfig(enabled = true)), false)
        assertTrue(target.startsWith("Persona\n\n【主动消息】"))
        assertTrue(target.contains("这条是你主动发起的"))
        assertFalse(target.contains("【当下感知】"))
        assertFalse(target.contains("presence_*"))
    }

    @Test fun `full role prompt keeps override memory and tool layers while autonomous suppresses only presence guidance`() {
        val character = Character(presence = PresenceConfig(enabled = true), characterSystemPrompt = "Role identity")
        val settings = Settings(characters = listOf(character))
        fun prompt(enabled: Boolean): String {
            val turn = ChatTurnContext(settings, character.toAssistant(settings).copy(allowConversationSystemPrompt = true, enableMemory = true),
                Model(), ProviderSetting.OpenAI(), Uuid.random(), "Conversation override", null,
                listOf(MemoryFile("/memory.md", "Memory content", 0)),
                listOf(Tool("other", "Other", systemPrompt = { _, _ -> "Other tool instructions" }, execute = { emptyList() })),
                character = character, presenceToolsEnabled = enabled)
            return buildSystemPrompt(turn, emptyList())
        }
        val ordinary = prompt(true)
        val autonomous = prompt(false)
        for (value in listOf(ordinary, autonomous)) {
            assertTrue(value.startsWith("Conversation override"))
            // File memory is indexed by path; bodies remain behind memory_read, as before.
            assertTrue(value.contains("<memory_system>"))
            assertTrue(value.contains("/memory.md"))
            assertTrue(value.contains("Other tool instructions"))
        }
        assertTrue(ordinary.contains("【当下感知】"))
        assertFalse(autonomous.contains("【当下感知】"))
        assertEquals(1, Regex("【当下感知】").findAll(ordinary).count())
    }
}
