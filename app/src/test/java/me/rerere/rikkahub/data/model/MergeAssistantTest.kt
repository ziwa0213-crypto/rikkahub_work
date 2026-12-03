package me.rerere.rikkahub.data.model

import kotlinx.serialization.json.JsonPrimitive
import me.rerere.ai.core.ReasoningLevel
import me.rerere.ai.provider.CustomBody
import me.rerere.ai.provider.CustomHeader
import me.rerere.ai.ui.UIMessage
import me.rerere.rikkahub.data.ai.tools.local.LocalToolOption
import me.rerere.rikkahub.data.datastore.Settings
import org.junit.Assert.*
import org.junit.Test
import kotlin.reflect.full.memberProperties
import kotlin.reflect.full.primaryConstructor
import kotlin.uuid.Uuid

class MergeAssistantTest {
    private val fields = setOf("name", "avatar", "chatModelId", "useAssistantAvatar", "temperature", "topP",
        "contextMessageLimit", "streamOutput", "enableMemory", "autoConsolidateMemory", "enableRecentChatsReference",
        "messageTemplate", "quickMessageIds", "regexes", "reasoningLevel", "toolApprovalMode", "maxTokens",
        "customHeaders", "customBodies", "mcpServers", "localTools", "enableWebSearch", "workspaceId", "background",
        "backgroundOpacity", "useGradientBackground", "modeInjectionIds", "lorebookIds", "enabledSkills",
        "enableTimeReminder", "timeReminderIntervalMinutes", "allowConversationSystemPrompt")
    private val base = Character().toAssistant(Settings()).copy(systemPrompt = "", presetMessages = emptyList())
    private val uuid = Uuid.random()
    private val changed = base.copy(name = "new", avatar = Avatar.Emoji("🌙"), chatModelId = uuid,
        useAssistantAvatar = !base.useAssistantAvatar, temperature = 0.4f, topP = 0.7f, contextMessageLimit = 12,
        streamOutput = !base.streamOutput, enableMemory = !base.enableMemory, autoConsolidateMemory = !base.autoConsolidateMemory,
        enableRecentChatsReference = true, messageTemplate = "new", quickMessageIds = setOf(uuid), regexes = listOf(AssistantRegex(uuid)),
        reasoningLevel = ReasoningLevel.HIGH, toolApprovalMode = ToolApprovalMode.AskAll, maxTokens = 128,
        customHeaders = listOf(CustomHeader("header", "value")), customBodies = listOf(CustomBody("key", JsonPrimitive("value"))),
        mcpServers = setOf(uuid), localTools = emptyList(), enableWebSearch = true, workspaceId = uuid, background = "image",
        backgroundOpacity = 0.4f, useGradientBackground = true, modeInjectionIds = setOf(uuid), lorebookIds = setOf(uuid),
        enabledSkills = setOf("A"), enableTimeReminder = true, timeReminderIntervalMinutes = 8, allowConversationSystemPrompt = true,
        systemPrompt = "persona", presetMessages = listOf(UIMessage.assistant("greeting")))
    private val properties = Assistant::class.memberProperties.associateBy { it.name }
    private fun only(field: String): Assistant = Assistant::class.primaryConstructor!!.let { ctor ->
        ctor.callBy(ctor.parameters.associateWith { properties.getValue(it.name!!).get(if (it.name == field) changed else base) })
    }

    @Test fun onlySkillsChangeAndReplacementIsNotBlindUnion() {
        assertEquals(base.copy(enabledSkills = setOf("B")), mergeAssistant(base, base.copy(enabledSkills = setOf("B"))))
        val before = base.copy(enabledSkills = setOf("A"))
        assertEquals(setOf("B"), mergeAssistant(before, before.copy(enabledSkills = setOf("B"))).enabledSkills)
    }
    @Test fun workspaceCanBeSetAndNoOpPreservesLiveValues() {
        assertEquals(uuid, mergeAssistant(base, base.copy(workspaceId = uuid)).workspaceId)
        assertEquals(base, mergeAssistant(base, base))
        assertEquals(changed, mergeAssistant(base, base, changed))
    }
    @Test fun everyMappedFieldChangesAloneAndWritesBackWithoutTouchingOthers() {
        val characterProperties = Character::class.memberProperties.associateBy { it.name }
        val source = Character(id = base.id)
        val projected = source.withAssistantSettings(changed)
        val actuallyChanged = characterProperties.keys.filterTo(mutableSetOf()) {
            characterProperties.getValue(it).get(source) != characterProperties.getValue(it).get(projected)
        }
        assertEquals("Keep field coverage aligned with withAssistantSettings", fields, actuallyChanged)
        for (field in fields + setOf("systemPrompt", "presetMessages")) {
            val target = only(field)
            assertNotEquals("Fixture must change $field", properties.getValue(field).get(base), properties.getValue(field).get(target))
            assertEquals(field, target, mergeAssistant(base, target))
            val result = source.withAssistantEdit(base, target, Settings())
            val projectedBack = result.toAssistant(Settings()).copy(systemPrompt = result.characterSystemPrompt, presetMessages = result.presetMessages)
            assertEquals(field, properties.getValue(field).get(target), properties.getValue(field).get(projectedBack))
        }
    }
    @Test fun staleTemperatureCallbackDoesNotResetNewWorkspaceSkillsOrCardData() {
        val original = Character(name = "card", description = "keep card", scenario = "keep scenario")
        val editor = original.toAssistant(Settings()).copy(systemPrompt = original.characterSystemPrompt, presetMessages = original.presetMessages)
        val latest = original.copy(workspaceId = uuid, enabledSkills = setOf("A"), styleNotes = listOf("keep style"))
        val result = latest.withAssistantEdit(editor, editor.copy(temperature = 0.4f), Settings())
        assertEquals(latest.copy(temperature = 0.4f), result)
    }
    @Test fun rapidSkillTogglesRebaseAdditionsAndRemovals() {
        val first = mergeAssistant(base, base.copy(enabledSkills = setOf("A")))
        assertEquals(setOf("A", "B"), mergeAssistant(base, base.copy(enabledSkills = setOf("B")), first).enabledSkills)
        val withA = base.copy(enabledSkills = setOf("A"))
        val concurrent = withA.copy(enabledSkills = setOf("A", "C"))
        assertEquals(setOf("B", "C"), mergeAssistant(withA, withA.copy(enabledSkills = setOf("B")), concurrent).enabledSkills)
    }
    @Test fun workspaceInitializationAndPromptFieldsUseLiveState() {
        val source = Character(workspaceId = uuid, workspaceInitialized = true, characterSystemPrompt = "old")
        val editor = source.toAssistant(Settings()).copy(systemPrompt = "old", presetMessages = emptyList())
        val latest = source.copy(characterSystemPrompt = "concurrent")
        val other = latest.withAssistantEdit(editor, editor.copy(topP = 0.8f), Settings())
        assertTrue(other.workspaceInitialized)
        assertEquals("concurrent", other.characterSystemPrompt)
        assertFalse(latest.withAssistantEdit(editor, editor.copy(workspaceId = Uuid.random()), Settings()).workspaceInitialized)
        assertEquals("new", latest.withAssistantEdit(editor, editor.copy(systemPrompt = "new"), Settings()).characterSystemPrompt)
    }
}
