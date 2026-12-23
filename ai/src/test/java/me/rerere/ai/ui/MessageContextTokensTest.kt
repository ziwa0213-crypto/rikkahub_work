package me.rerere.ai.ui

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import me.rerere.ai.core.TokenUsage
import me.rerere.ai.provider.providers.openai.ChatCompletionsStreamDecoder
import me.rerere.ai.provider.stream.SseEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class MessageContextTokensTest {
    private val total = TokenUsage(promptTokens = 1_700_000, completionTokens = 500, cachedTokens = 600_000)
    private val last = TokenUsage(promptTokens = 1_600_000, completionTokens = 300, cachedTokens = 400_000)
    private val reply = UIMessage.assistant("answer").copy(usage = total, lastUsage = last)

    private fun tool(protocol: ServerToolProtocol, name: String = "deepseek_web_search") = UIMessagePart.ServerTool(
        toolCallId = "search",
        toolName = name,
        status = ServerToolStatus.COMPLETED,
        metadata = ServerToolMetadata(protocol = protocol).toMetadata(),
    )

    @Test
    fun `deepseek tools disqualify context without changing billed usage even after serialization`() {
        for (name in listOf("deepseek_web_search", "deepseek_read_url")) {
            val part = tool(ServerToolProtocol.DEEPSEEK_CHAT_COMPLETIONS, name)
            val message = reply.copy(parts = reply.parts + part)
            assertTrue(message.usesDeepSeekServerTools())
            assertNull(message.contextTokens())
            assertSame(total, message.usage)
            assertSame(last, message.lastRequestUsage())
            val restored = Json.decodeFromString<UIMessage>(Json.encodeToString(message))
            assertNull(restored.contextTokens())
            assertEquals(total, restored.usage)
            assertEquals(last, restored.lastUsage)
            assertNull(message.copy(lastUsage = null).contextTokens())
        }
    }

    @Test
    fun `stream with only a signed final snapshot keeps billing but invalidates context`() {
        val call = """{"id":"s1","type":"deepseek_web_search","status":"completed","signature":"signed"}"""
        val decoder = ChatCompletionsStreamDecoder()
        val handler = StreamChunkHandler()
        val events = listOf(
            """{"choices":[{"delta":{"content":"answer"}}]}""",
            """{"choices":[{"delta":{"server_tool_calls":[{"index":0,"calls":[$call]}]},"finish_reason":"stop"}]}""",
            """{"choices":[],"usage":{"prompt_tokens":1700000,"completion_tokens":500,"prompt_cache_hit_tokens":600000}}""",
        )
        val chunks = events.flatMap { decoder.accept(SseEvent(data = it)).chunks } + decoder.onClosed()
        val message = chunks.fold(listOf(UIMessage.user("question")), handler::handle).last()
        val part = message.parts.filterIsInstance<UIMessagePart.ServerTool>().single()
        assertEquals(Json.parseToJsonElement(call).jsonObject, part.metadataAs<ServerToolMetadata>()?.call)
        assertEquals(total.copy(totalTokens = 1_700_500), message.usage)
        assertNull(message.contextTokens())
    }

    @Test
    fun `generic tool names retain normal context outside deepseek chat completions`() {
        for (protocol in ServerToolProtocol.entries - ServerToolProtocol.DEEPSEEK_CHAT_COMPLETIONS) {
            val message = reply.copy(parts = listOf(tool(protocol, "web_search")))
            assertFalse(message.usesDeepSeekServerTools())
            assertEquals(1_600_300, message.contextTokens())
        }
        for (status in ServerToolStatus.entries) {
            val part = tool(ServerToolProtocol.DEEPSEEK_CHAT_COMPLETIONS, "another_call").copy(status = status)
            assertNull(
                reply.copy(
                    parts = listOf(tool(ServerToolProtocol.OPENAI_RESPONSES, "web_search"), part)
                ).contextTokens()
            )
        }
    }

    @Test
    fun `missing or invalid protocol and local tools retain the previous fallback`() {
        val server = tool(ServerToolProtocol.DEEPSEEK_CHAT_COMPLETIONS, "web_search")
        val unknown = buildJsonObject { put("server_tool_protocol", "future_protocol") }
        val local = UIMessagePart.Tool("local", "deepseek_web_search", "{}", metadata = server.metadata)
        val message = reply.copy(
            parts = listOf(server.copy(metadata = null), server.copy(metadata = unknown), local),
            lastUsage = null,
        )
        assertFalse(message.usesDeepSeekServerTools())
        assertEquals(1_700_500, message.contextTokens())
        assertNull(message.copy(usage = null).contextTokens())
    }

    @Test
    fun `normalized names and legacy Responses calls skip context but keep billing`() {
        for (name in listOf("deepseek_web_search", "deepseek_read_url")) {
            val server = tool(ServerToolProtocol.OPENAI_RESPONSES, name)
            for (part in listOf(server, server.copy(metadata = null))) {
                val message = reply.copy(parts = listOf(part))
                assertTrue(message.usesDeepSeekServerTools())
                assertNull(message.contextTokens())
                assertSame(last, message.lastRequestUsage())
            }
        }
        val server = tool(ServerToolProtocol.OPENAI_RESPONSES, "web_search")
        for (protocol in ServerToolProtocol.entries) {
            val raw = ServerToolMetadata(protocol, buildJsonObject { put("kind", "read_link") })
            val part = server.copy(metadata = raw.toMetadata())
            val message = reply.copy(parts = listOf(part))
            assertEquals(
                protocol == ServerToolProtocol.OPENAI_RESPONSES ||
                    protocol == ServerToolProtocol.DEEPSEEK_CHAT_COMPLETIONS,
                message.usesDeepSeekServerTools()
            )
        }
    }
}
