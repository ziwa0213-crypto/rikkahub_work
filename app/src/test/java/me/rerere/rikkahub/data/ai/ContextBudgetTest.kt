package me.rerere.rikkahub.data.ai

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import me.rerere.ai.agent.AgentHooks
import me.rerere.ai.agent.AgentRequest
import me.rerere.ai.agent.RetryPolicy
import me.rerere.ai.agent.StepRequest
import me.rerere.ai.agent.runAgent
import me.rerere.ai.core.InputSchema
import me.rerere.ai.core.MessageRole
import me.rerere.ai.core.Tool
import me.rerere.ai.provider.Model
import me.rerere.ai.provider.Provider
import me.rerere.ai.provider.ProviderSetting
import me.rerere.ai.provider.TextGenerationParams
import me.rerere.ai.provider.TextGenerationResult
import me.rerere.ai.ui.StreamChunk
import me.rerere.ai.ui.UIMessage
import me.rerere.ai.ui.UIMessagePart
import org.junit.Assert.*
import org.junit.Test

class ContextBudgetTest {
    private val model = Model()
    private val limitedModel = model.copy(contextLength = 32_000)

    @Test fun countsCjkConservativelyAndRoundsLatinUp() {
        assertEquals(0, ContextBudget.estimateTokens(""))
        assertEquals(1, ContextBudget.estimateTokens("a"))
        assertEquals(1, ContextBudget.estimateTokens("abcd"))
        assertEquals(2, ContextBudget.estimateTokens("abcde"))
        assertEquals(4, ContextBudget.estimateTokens("中文測試"))
        assertEquals(5, ContextBudget.estimateTokens("中文abcd測試"))
        assertTrue(ContextBudget.estimateTokens("😀") >= 1)
    }

    @Test fun modelWindowIsTheLimitAndOnlyInvalidWindowsUseTheFallback() {
        assertEquals(1_000_000, ContextBudget.backgroundLimit(model))
        for (declared in listOf(0, -1)) {
            assertEquals(32_000, ContextBudget.backgroundLimit(model.copy(contextLength = declared)))
        }
        for (declared in listOf(1, 4_096, 8_192, 16_384, 32_000, 128_000, 1_000_001, Int.MAX_VALUE)) {
            assertEquals(declared, ContextBudget.backgroundLimit(model.copy(contextLength = declared)))
        }
        assertEquals(1_000_000, model.contextLength)
    }

    @Test fun ordinarySixtyThreeThousandTokenInputFitsA128kModel() {
        val measured = ContextBudget.measure(
            model.copy(contextLength = 128_000),
            listOf(UIMessage.user("a".repeat(255_000))),
        )
        assertTrue(measured.inputTokens > 63_000)
        assertTrue(measured.fits)
        assertEquals(128_000, measured.limit)
    }

    @Test fun outputReserveIsBoundedAndTinyModelsCannotSendAnOversizedMinimum() {
        assertEquals(2_000, ContextBudget.outputReserve(8_000))
        assertEquals(4_000, ContextBudget.outputReserve(32_000))
        assertEquals(8_000, ContextBudget.outputReserve(128_000))
        assertFalse(ContextBudget.measure(model.copy(contextLength = 1_000), emptyList()).fits)
    }

    @Test fun measurementIncludesSystemFramingAndToolSchema() {
        val messages = listOf(UIMessage.system("中".repeat(1_000)), UIMessage.user("hello"))
        val tool = Tool("read", "中".repeat(500), parameters = {
            InputSchema.Obj(buildJsonObject { put("description", "中".repeat(2_000)) })
        }, execute = { emptyList() })
        val plain = ContextBudget.measure(model, messages)
        val withSchema = ContextBudget.measure(model, messages, listOf(tool))
        assertTrue(plain.inputTokens > 1_000)
        assertTrue(withSchema.inputTokens - plain.inputTokens > 2_500)
        assertEquals(1_000_000, withSchema.limit)
    }

    @Test fun measurementCountsToolArgumentsOutputsAndReasoningNotOnlyVisibleText() {
        val message = UIMessage(role = MessageRole.ASSISTANT, parts = listOf(
            UIMessagePart.Text("ok"),
            UIMessagePart.Reasoning("中".repeat(1_000)),
            UIMessagePart.Tool("call", "read", "中".repeat(2_000), listOf(UIMessagePart.Text("中".repeat(5_000)))),
        ))
        assertEquals("ok\n\n", message.toText())
        assertTrue(ContextBudget.measure(model, listOf(message)).inputTokens > 8_000)
    }

    @Test fun truncatePreservesSmallInputsAndFitsBothTokenAndCharacterCaps() {
        assertEquals("short", ContextBudget.truncateText("short", 100))
        assertEquals("", ContextBudget.truncateText("anything", 0))
        val cjk = ContextBudget.truncateText("中文".repeat(10_000), 2_000, 4_000)
        assertTrue(cjk.endsWith("..."))
        assertTrue(ContextBudget.estimateTokens(cjk) <= 2_000)
        assertTrue(cjk.length <= 4_000)
        val latin = ContextBudget.truncateText("a".repeat(10_000), 2_000, 4_000)
        assertTrue(latin.length <= 4_000)
        assertTrue(ContextBudget.estimateTokens(latin) <= 2_000)
    }

    @Test fun truncationNeverLeavesAHalfSurrogatePair() {
        for (limit in 1..12) {
            val result = ContextBudget.truncateText("😀".repeat(100), limit)
            val prefix = result.removeSuffix("...")
            assertTrue(prefix.isEmpty() || !prefix.last().isHighSurrogate())
            assertTrue(ContextBudget.estimateTokens(result) <= limit)
        }
    }

    @Test fun oversizedInitialAgentInputNeverReachesProviderOrRetry() = runBlocking {
        val provider = CountingProvider()
        try {
            runAgent(AgentRequest(provider, ProviderSetting.OpenAI(), listOf(UIMessage.user("中".repeat(72_472))),
                stream = false, retry = RetryPolicy.NETWORK), guardedHooks(emptyList(), limitedModel)).toList()
            fail("Expected preflight rejection")
        } catch (e: BackgroundContextBudgetExceeded) {
            assertTrue(e.budget.inputTokens > 72_472)
        }
        assertEquals(0, provider.calls)
    }

    @Test fun growingToolOutputIsStoppedBeforeTheNextRequest() = runBlocking {
        val provider = CountingProvider(returnTool = true)
        val tools = listOf(Tool("read", "Read memory", execute = { listOf(UIMessagePart.Text("中".repeat(50_000))) }))
        try {
            runAgent(AgentRequest(provider, ProviderSetting.OpenAI(), listOf(UIMessage.user("organize")), tools,
                stream = false, retry = RetryPolicy.NETWORK), guardedHooks(tools, limitedModel)).toList()
            fail("Expected second-step preflight rejection")
        } catch (_: BackgroundContextBudgetExceeded) { }
        assertEquals(1, provider.calls)
    }

    @Test fun fullCompressionPrefixIsRejectedWithoutMutatingAnyMessage() {
        val messages = listOf(UIMessage.system("system"), UIMessage.user("中".repeat(40_000)), UIMessage.user("compress"))
        val before = messages.toList()
        try {
            ContextBudget.requireFits(limitedModel, messages)
            fail("Oversized full history must not be sent or silently truncated")
        } catch (_: BackgroundContextBudgetExceeded) { }
        assertEquals(before, messages)
        assertEquals(40_000, messages[1].toText().length)
    }

    private fun guardedHooks(tools: List<Tool>, requestModel: Model = model) = object : AgentHooks {
        override suspend fun prepareStep(messages: List<UIMessage>): StepRequest {
            val actual = memoryConsolidationMessages(messages, requestModel, tools, false)
            val budget = ContextBudget.requireFits(requestModel, actual, tools)
            return StepRequest(actual, TextGenerationParams(requestModel, maxTokens = budget.reserve))
        }
    }

    private class CountingProvider(val returnTool: Boolean = false) : Provider<ProviderSetting> {
        var calls = 0
        override suspend fun listModels(providerSetting: ProviderSetting) = emptyList<Model>()
        override suspend fun streamText(providerSetting: ProviderSetting, messages: List<UIMessage>, params: TextGenerationParams): Flow<StreamChunk> = error("unused")
        override suspend fun generateText(providerSetting: ProviderSetting, messages: List<UIMessage>, params: TextGenerationParams): TextGenerationResult {
            calls++
            val parts = if (returnTool) listOf(UIMessagePart.Tool("call", "read", "{}")) else listOf(UIMessagePart.Text("done"))
            return TextGenerationResult("test", "test", UIMessage(role = MessageRole.ASSISTANT, parts = parts))
        }
    }
}
