package me.rerere.rikkahub.ui.components.message

import me.rerere.ai.core.TokenUsage
import me.rerere.ai.ui.ServerToolMetadata
import me.rerere.ai.ui.ServerToolProtocol
import me.rerere.ai.ui.ServerToolStatus
import me.rerere.ai.ui.UIMessage
import me.rerere.ai.ui.UIMessagePart
import me.rerere.ai.ui.toMetadata
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatMessageNerdLineTest {
    private val total = TokenUsage(promptTokens = 1_700_000, completionTokens = 600, cachedTokens = 300_000)
    private val last = TokenUsage(promptTokens = 250, completionTokens = 20, cachedTokens = 80)
    private val search = UIMessagePart.ServerTool(
        toolCallId = "search",
        toolName = "deepseek_web_search",
        status = ServerToolStatus.COMPLETED,
        metadata = ServerToolMetadata(protocol = ServerToolProtocol.DEEPSEEK_CHAT_COMPLETIONS).toMetadata(),
    )

    @Test
    fun `single request without timing keeps all billed totals instead of a context bar`() {
        val message = UIMessage.assistant("reply").copy(usage = total, parts = listOf(search))
        val stats = requireNotNull(message.nerdStats())
        assertNull(stats.contextTokens)
        assertNull(stats.tps)
        assertEquals(1, stats.steps)
        assertTrue(stats.showTotals)
        assertEquals(total, stats.total)
        assertEquals(total, stats.lastUsage)
    }

    @Test
    fun `multi step search retains speed timing steps and both usage snapshots`() {
        val message = UIMessage.assistant("reply")
        val stats = requireNotNull(
            message.copy(
                parts = listOf(search) + message.parts,
                usage = total,
                lastUsage = last,
                stepCount = 3,
                finishedAt = message.createdAt,
                generationTimeMs = 2000,
            ).nerdStats(),
        )
        assertNull(stats.contextTokens)
        assertTrue(stats.showTotals)
        assertEquals(total, stats.total)
        assertEquals(last, stats.lastUsage)
        assertEquals(3, stats.steps)
        assertEquals(2_000L, stats.durationMillis)
        assertEquals(300f, stats.tps)
    }

    @Test
    fun `ordinary replies retain the exact context and the previous totals rule`() {
        val reply = UIMessage.assistant("answer")
        assertNull(reply.nerdStats())
        val single = requireNotNull(reply.copy(usage = last).nerdStats())
        assertEquals(270, single.contextTokens)
        assertFalse(single.showTotals)
        val multiple = requireNotNull(reply.copy(usage = total, lastUsage = last, stepCount = 2).nerdStats())
        assertEquals(270, multiple.contextTokens)
        assertTrue(multiple.showTotals)
        assertEquals(80, multiple.lastUsage.cachedTokens)
    }
}
