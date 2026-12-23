package me.rerere.rikkahub.data.ai

import me.rerere.ai.core.ReasoningLevel
import me.rerere.ai.core.Tool
import me.rerere.ai.provider.BuiltInTools
import me.rerere.ai.provider.Model
import me.rerere.ai.provider.ModelAbility
import me.rerere.ai.provider.ProviderSetting
import me.rerere.rikkahub.data.datastore.Settings
import me.rerere.rikkahub.data.model.Assistant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.uuid.Uuid

class DeepSeekSearchInstructionTest {
    private val model = Model(modelId = "alias", abilities = listOf(ModelAbility.REASONING, ModelAbility.TOOL))

    private fun prompt(
        host: String = "api.deepseek.com",
        selected: Model = model,
        level: ReasoningLevel = ReasoningLevel.AUTO,
        tools: Boolean = true,
    ): String {
        val local = Tool("search_web", "Search", execute = { emptyList() })
        val turn = ChatTurnContext(Settings(), Assistant(systemPrompt = "Persona", reasoningLevel = level),
            selected, ProviderSetting.OpenAI(baseUrl = "https://$host/v1"), Uuid.random(), null, null,
            emptyList(), if (tools) listOf(local) else emptyList())
        return buildSystemPrompt(turn, emptyList())
    }

    @Test fun `host and model aliases both apply when forced declaration is present`() {
        assertTrue(prompt().contains(DEEPSEEK_NO_BUILTIN_SEARCH_INSTRUCTION))
        assertTrue(
            prompt("relay.example", model.copy(modelId = "DeepSeek")).contains(DEEPSEEK_NO_BUILTIN_SEARCH_INSTRUCTION)
        )
    }

    @Test fun `native search other providers and disabled reasoning or tools remain unchanged`() {
        for (value in listOf(
            prompt("example.org"),
            prompt(selected = model.copy(tools = setOf(BuiltInTools.Search))),
            prompt(level = ReasoningLevel.OFF),
            prompt(tools = false),
            prompt(selected = model.copy(abilities = listOf(ModelAbility.REASONING))),
            prompt(selected = model.copy(abilities = listOf(ModelAbility.TOOL)))
        )) {
            assertEquals(false, value.contains("【联网搜索】"))
        }
    }
}
