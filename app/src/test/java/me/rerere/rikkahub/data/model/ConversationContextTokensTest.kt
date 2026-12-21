package me.rerere.rikkahub.data.model

import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.json.JsonPrimitive
import me.rerere.ai.core.MessageRole
import me.rerere.ai.core.TokenUsage
import me.rerere.ai.ui.ServerToolMetadata
import me.rerere.ai.ui.ServerToolProtocol
import me.rerere.ai.ui.ServerToolStatus
import me.rerere.ai.ui.UIMessage
import me.rerere.ai.ui.UIMessagePart
import me.rerere.ai.ui.toMetadata
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.uuid.Uuid

class ConversationContextTokensTest {
    private fun conversation(vararg messages: UIMessage) = Conversation(
        assistantId = Uuid.random(),
        messageNodes = messages.map { it.toMessageNode() },
    )

    private fun at(minute: Int) = LocalDateTime(2026, 1, 1, 0, minute)

    private fun searchReply(minute: Int, text: String) = assistantMessage(
        minute,
        usage = TokenUsage(promptTokens = 1_700_000, completionTokens = 100, cachedTokens = 50_000),
    ).copy(
        parts = List(12) { index ->
            UIMessagePart.ServerTool(
                toolCallId = "call-$index",
                toolName = "deepseek_web_search",
                output = JsonPrimitive("temporary".repeat(1000)),
                status = ServerToolStatus.COMPLETED,
                metadata = ServerToolMetadata(protocol = ServerToolProtocol.DEEPSEEK_CHAT_COMPLETIONS).toMetadata(),
            )
        } + UIMessagePart.Reasoning("thinking".repeat(1000)) + UIMessagePart.Text(text),
    )

    private fun assistantMessage(
        minute: Int,
        usage: TokenUsage? = null,
        lastUsage: TokenUsage? = null,
    ) = UIMessage(
        role = MessageRole.ASSISTANT,
        parts = emptyList(),
        createdAt = at(minute),
        usage = usage,
        lastUsage = lastUsage,
    )

    @Test
    fun `uses the last request of the last reply instead of accumulated usage`() {
        val conversation = conversation(
            UIMessage.user("hi"),
            assistantMessage(
                1,
                usage = TokenUsage(promptTokens = 15_000, completionTokens = 140),
                lastUsage = TokenUsage(promptTokens = 7_500, completionTokens = 100),
            ),
        )

        assertEquals(7_600, conversation.lastContextTokens())
    }

    @Test
    fun `falls back to usage for messages without last usage`() {
        val conversation = conversation(
            assistantMessage(1, usage = TokenUsage(promptTokens = 7_000, completionTokens = 100)),
        )

        assertEquals(7_100, conversation.lastContextTokens())
    }

    @Test
    fun `returns null when compressed after the last reply`() {
        val conversation = conversation(
            assistantMessage(1, lastUsage = TokenUsage(promptTokens = 7_500, completionTokens = 100)),
            UIMessage.user("summary").copy(createdAt = at(2), isContextCheckpoint = true),
        )

        assertNull(conversation.lastContextTokens())
    }

    @Test
    fun `reply after the checkpoint is used`() {
        val conversation = conversation(
            UIMessage.user("summary").copy(createdAt = at(1), isContextCheckpoint = true),
            UIMessage.user("hi").copy(createdAt = at(2)),
            assistantMessage(3, lastUsage = TokenUsage(promptTokens = 1_900, completionTokens = 100)),
        )

        assertEquals(2_000, conversation.lastContextTokens())
    }

    @Test
    fun `returns null without any reply`() {
        assertNull(conversation(UIMessage.user("hi")).lastContextTokens())
    }

    @Test
    fun `search uses last trusted request plus only subsequent text and normal replies restore exact usage`() {
        val base = assistantMessage(1, TokenUsage(100_000), TokenUsage(7_500, 100))
        val question = UIMessage.user("找找").copy(createdAt = at(2))
        val first = searchReply(3, "news")
        val second = searchReply(4, "你好")
        val history = arrayOf(base, question, first, second)
        val estimated = requireNotNull(conversation(*history).lastContextTokens())
        assertEquals(7_600 + 3 + 1 + 3, estimated)
        assertTrue(estimated < 1_000_000 * 0.8f)
        assertNull(second.contextTokens())
        assertEquals(1_700_000, second.usage?.promptTokens)
        assertEquals(10_001, conversation(*history, assistantMessage(5, TokenUsage(10_000, 1))).lastContextTokens())
        assertNull(conversation(*history, assistantMessage(5)).lastContextTokens())
    }

    @Test
    fun `without a trusted request count each top level text including pending user input`() {
        val parts = listOf(
            UIMessagePart.Text("a"),
            UIMessagePart.Text("b"),
            UIMessagePart.Tool("id", "read", "{}", output = listOf(UIMessagePart.Text("x".repeat(5000)))),
        )
        val input = UIMessage.user("").copy(parts = parts)
        assertEquals(2 + 3 + 1, conversation(input, searchReply(3, "回答"), UIMessage.user("more")).lastContextTokens())
    }

    @Test
    fun `skip both earlier history and stale usage from replies retained across compression`() {
        val old = assistantMessage(1, TokenUsage(800_000))
        val retained = assistantMessage(2, TokenUsage(900_000)).copy(parts = listOf(UIMessagePart.Text("abcd")))
        val checkpoint = UIMessage.user("summary").copy(createdAt = at(3), isContextCheckpoint = true)
        val search = searchReply(4, "new")
        assertEquals(2, conversation(old, checkpoint, retained, search).lastContextTokens())
        assertEquals(
            101,
            conversation(
                old,
                checkpoint,
                retained,
                assistantMessage(4, TokenUsage(100)),
                searchReply(5, "new")
            ).lastContextTokens()
        )
        assertNull(conversation(old, search, checkpoint.copy(createdAt = at(5))).lastContextTokens())
        assertNull(conversation(old, search, checkpoint.copy(createdAt = search.createdAt)).lastContextTokens())
    }

    @Test
    fun `real large context can still reach threshold and estimates saturate`() {
        val search = searchReply(2, "abcd")
        assertEquals(800_000, conversation(assistantMessage(1, TokenUsage(799_999)), search).lastContextTokens())
        assertEquals(
            Int.MAX_VALUE,
            conversation(assistantMessage(1, TokenUsage(Int.MAX_VALUE)), search).lastContextTokens()
        )
    }

    @Test
    fun `group ignores billed server usage and keeps prompt plus cache or its existing text fallback`() {
        val question = UIMessage.user("test").copy(createdAt = at(1))
        val trusted = assistantMessage(2, TokenUsage(promptTokens = 500, completionTokens = 20, cachedTokens = 100))
        val search = searchReply(3, "新闻")
        assertEquals(600, listOf(question, trusted, search).estimateContextTokens())
        assertEquals(4, listOf(question, search).estimateContextTokens())
        val checkpoint = question.copy(createdAt = at(3), isContextCheckpoint = true)
        assertEquals(4, listOf(question, checkpoint, trusted, searchReply(4, "新闻")).estimateContextTokens())
    }
}
