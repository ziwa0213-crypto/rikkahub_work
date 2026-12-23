package me.rerere.ai.provider.providers.openai

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import me.rerere.ai.core.InputSchema
import me.rerere.ai.core.MessageRole
import me.rerere.ai.core.ReasoningLevel
import me.rerere.ai.core.Tool
import me.rerere.ai.provider.BuiltInTools
import me.rerere.ai.provider.CustomBody
import me.rerere.ai.provider.Model
import me.rerere.ai.provider.ModelAbility
import me.rerere.ai.provider.ProviderSetting
import me.rerere.ai.provider.TextGenerationParams
import me.rerere.ai.ui.OpenAIReasoningMetadata
import me.rerere.ai.ui.ReasoningType
import me.rerere.ai.ui.ServerToolMetadata
import me.rerere.ai.ui.ServerToolProtocol
import me.rerere.ai.ui.ServerToolStatus
import me.rerere.ai.ui.UIMessage
import me.rerere.ai.ui.UIMessagePart
import me.rerere.ai.ui.toMetadata
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Unit tests for ResponseAPI message building logic.
 * Tests the conversion from UIMessage list to OpenAI Response API format,
 * specifically focusing on multi-round reasoning/tool scenarios.
 *
 * ResponseAPI uses a different format than ChatCompletionsAPI:
 * - function_call items for tool invocations
 * - function_call_output items for tool results
 */
class ResponseApiRequestMessageTest {

    private lateinit var api: ResponseAPI

    @Before
    fun setUp() {
        api = ResponseAPI(OkHttpClient())
    }

    // Helper to invoke buildMessages method
    private fun invokeBuildMessages(messages: List<UIMessage>): JsonArray {
        return api.buildMessages(messages)
    }

    private fun invokeBuildRequestBody(
        providerSetting: ProviderSetting.OpenAI,
        params: TextGenerationParams,
        stream: Boolean = false
    ): JsonObject {
        val capabilities = resolveResponseProviderCapabilities(providerSetting.baseUrl.toHttpUrl().host)
        return api.buildRequestBody(capabilities, listOf(UIMessage.user("hello")), params, stream)
    }

    private fun createReasoningParams(reasoningLevel: ReasoningLevel = ReasoningLevel.OFF): TextGenerationParams {
        return TextGenerationParams(
            model = Model(
                modelId = "test-model",
                displayName = "test-model",
                abilities = listOf(ModelAbility.REASONING)
            ),
            reasoningLevel = reasoningLevel
        )
    }

    @Test
    fun `multi-round tool calls should produce correct function_call and function_call_output pairs`() {
        // Scenario: Multiple tool calls in sequence
        val assistantMessage = UIMessage(
            role = MessageRole.ASSISTANT,
            parts = listOf(
                UIMessagePart.Text("Let me search"),
                createExecutedTool("call_1", "search", """{"query": "test"}""", "Search result"),
                UIMessagePart.Text("Now calculating"),
                createExecutedTool("call_2", "calculate", """{"expr": "2+2"}""", "4"),
                UIMessagePart.Text("The answer is 4")
            )
        )

        val messages = listOf(
            UIMessage.user("Calculate something"),
            assistantMessage
        )

        val result = invokeBuildMessages(messages)

        // Verify structure for ResponseAPI:
        // 1. user message
        // 2. assistant content (text)
        // 3. function_call (search)
        // 4. function_call_output (search result)
        // 5. assistant content (text)
        // 6. function_call (calculate)
        // 7. function_call_output (calculate result)
        // 8. assistant content (final text)

        // Collect function_call items
        val functionCalls = result.filter {
            it.jsonObject["type"]?.jsonPrimitive?.content == "function_call"
        }
        assertEquals("Should have 2 function_call items", 2, functionCalls.size)

        // Collect function_call_output items
        val functionOutputs = result.filter {
            it.jsonObject["type"]?.jsonPrimitive?.content == "function_call_output"
        }
        assertEquals("Should have 2 function_call_output items", 2, functionOutputs.size)

        // Verify first function_call
        val call1 = functionCalls[0].jsonObject
        assertEquals("call_1", call1["call_id"]?.jsonPrimitive?.content)
        assertEquals("search", call1["name"]?.jsonPrimitive?.content)

        // Verify first function_call_output
        val output1 = functionOutputs[0].jsonObject
        assertEquals("call_1", output1["call_id"]?.jsonPrimitive?.content)
        assertTrue(output1["output"]?.jsonPrimitive?.content?.contains("Search result") == true)

        // Verify second function_call
        val call2 = functionCalls[1].jsonObject
        assertEquals("call_2", call2["call_id"]?.jsonPrimitive?.content)
        assertEquals("calculate", call2["name"]?.jsonPrimitive?.content)

        // Verify second function_call_output
        val output2 = functionOutputs[1].jsonObject
        assertEquals("call_2", output2["call_id"]?.jsonPrimitive?.content)
        assertTrue(output2["output"]?.jsonPrimitive?.content?.contains("4") == true)
    }

    @Test
    fun `function_call should be immediately followed by function_call_output`() {
        val assistantMessage = UIMessage(
            role = MessageRole.ASSISTANT,
            parts = listOf(
                createExecutedTool("call_abc", "my_tool", """{"x": 1}""", "result")
            )
        )

        val messages = listOf(
            UIMessage.user("Use tool"),
            assistantMessage
        )

        val result = invokeBuildMessages(messages)

        // Find function_call index
        var functionCallIndex = -1
        for (i in result.indices) {
            if (result[i].jsonObject["type"]?.jsonPrimitive?.content == "function_call") {
                functionCallIndex = i
                break
            }
        }

        assertTrue("Should find function_call", functionCallIndex >= 0)
        assertTrue("function_call_output should follow", functionCallIndex < result.size - 1)

        val nextItem = result[functionCallIndex + 1].jsonObject
        assertEquals("function_call_output", nextItem["type"]?.jsonPrimitive?.content)
        assertEquals("call_abc", nextItem["call_id"]?.jsonPrimitive?.content)
    }

    @Test
    fun `parallel tool calls should emit all calls before their outputs`() {
        // Multiple tools called together
        val assistantMessage = UIMessage(
            role = MessageRole.ASSISTANT,
            parts = listOf(
                UIMessagePart.Text("Running multiple tools"),
                createExecutedTool("call_1", "tool_a", "{}", "Result A"),
                createExecutedTool("call_2", "tool_b", "{}", "Result B"),
                createExecutedTool("call_3", "tool_c", "{}", "Result C"),
                UIMessagePart.Text("All done")
            )
        )

        val messages = listOf(
            UIMessage.user("Do things"),
            assistantMessage
        )

        val result = invokeBuildMessages(messages)

        // Should have 3 function_calls and 3 function_call_outputs
        val functionCalls = result.filter {
            it.jsonObject["type"]?.jsonPrimitive?.content == "function_call"
        }
        val functionOutputs = result.filter {
            it.jsonObject["type"]?.jsonPrimitive?.content == "function_call_output"
        }

        assertEquals(3, functionCalls.size)
        assertEquals(3, functionOutputs.size)

        val callIds = listOf("call_1", "call_2", "call_3")
        assertEquals(
            callIds,
            functionCalls.map { it.jsonObject["call_id"]?.jsonPrimitive?.content },
        )
        assertEquals(
            callIds,
            functionOutputs.map { it.jsonObject["call_id"]?.jsonPrimitive?.content },
        )

        val toolItems = result.filter {
            it.jsonObject["type"]?.jsonPrimitive?.content in setOf(
                "function_call",
                "function_call_output",
            )
        }
        assertEquals(
            listOf(
                "function_call",
                "function_call",
                "function_call",
                "function_call_output",
                "function_call_output",
                "function_call_output",
            ),
            toolItems.map { it.jsonObject["type"]?.jsonPrimitive?.content },
        )
    }

    @Test
    fun `content with text should be properly formatted`() {
        val assistantMessage = UIMessage(
            role = MessageRole.ASSISTANT,
            parts = listOf(
                UIMessagePart.Text("Hello world"),
                createExecutedTool("call_1", "test", "{}", "output"),
                UIMessagePart.Text("Goodbye")
            )
        )

        val messages = listOf(
            UIMessage.user("Hi"),
            assistantMessage
        )

        val result = invokeBuildMessages(messages)

        // Find assistant content messages
        val assistantContents = result.filter {
            val obj = it.jsonObject
            obj["role"]?.jsonPrimitive?.content == "assistant"
        }

        assertTrue("Should have assistant content messages", assistantContents.isNotEmpty())

        // First assistant message should have "Hello world"
        val firstAssistant = assistantContents[0].jsonObject
        val content = firstAssistant["content"]
        val hasHello = when {
            content is kotlinx.serialization.json.JsonPrimitive -> content.content.contains("Hello")
            content is JsonArray -> content.any {
                it.jsonObject["text"]?.jsonPrimitive?.content?.contains("Hello") == true
            }
            else -> false
        }
        assertTrue("First assistant should contain 'Hello'", hasHello)
    }

    @Test
    fun `complex multi-round scenario with text and tools interleaved`() {
        val messages = listOf(
            UIMessage.user("Execute a complex task"),
            UIMessage(
                role = MessageRole.ASSISTANT,
                parts = listOf(
                    UIMessagePart.Text("Starting task"),
                    createExecutedTool("step1", "init", "{}", "initialized"),
                    UIMessagePart.Text("Processing..."),
                    createExecutedTool("step2", "process", """{"data": "test"}""", "processed"),
                    UIMessagePart.Text("Finalizing..."),
                    createExecutedTool("step3", "finalize", "{}", "done"),
                    UIMessagePart.Text("Task completed successfully")
                )
            )
        )

        val result = invokeBuildMessages(messages)

        // Count items
        val userMessages = result.count {
            it.jsonObject["role"]?.jsonPrimitive?.content == "user"
        }
        val assistantMessages = result.count {
            it.jsonObject["role"]?.jsonPrimitive?.content == "assistant"
        }
        val functionCalls = result.count {
            it.jsonObject["type"]?.jsonPrimitive?.content == "function_call"
        }
        val functionOutputs = result.count {
            it.jsonObject["type"]?.jsonPrimitive?.content == "function_call_output"
        }

        assertEquals("Should have 1 user message", 1, userMessages)
        assertEquals("Should have 3 function_calls", 3, functionCalls)
        assertEquals("Should have 3 function_call_outputs", 3, functionOutputs)
        assertTrue("Should have multiple assistant messages", assistantMessages >= 1)

        // Verify the order: each function_call immediately followed by function_call_output
        var lastCallIndex = -1
        for (i in result.indices) {
            val item = result[i].jsonObject
            if (item["type"]?.jsonPrimitive?.content == "function_call") {
                assertTrue("function_call should not be last", i < result.size - 1)
                val next = result[i + 1].jsonObject
                assertEquals(
                    "function_call_output should follow",
                    "function_call_output",
                    next["type"]?.jsonPrimitive?.content
                )
                assertTrue(
                    "call_id should match",
                    item["call_id"]?.jsonPrimitive?.content == next["call_id"]?.jsonPrimitive?.content
                )
                assertTrue("Order should be maintained", i > lastCallIndex)
                lastCallIndex = i
            }
        }
    }

    @Test
    fun `encrypted reasoning should not replay plaintext content`() {
        val reasoningItem = invokeBuildMessages(listOf(
            UIMessage(
                role = MessageRole.ASSISTANT,
                parts = listOf(UIMessagePart.Reasoning(
                    reasoning = "plaintext reasoning",
                    metadata = OpenAIReasoningMetadata(
                        reasoningId = "rs_1",
                        encryptedContent = "encrypted",
                    ).toMetadata(),
                    reasoningType = ReasoningType.REASONING_TEXT,
                )),
            ),
        )).single().jsonObject

        assertEquals("reasoning", reasoningItem["type"]?.jsonPrimitive?.content)
        assertEquals("rs_1", reasoningItem["id"]?.jsonPrimitive?.content)
        assertEquals("encrypted", reasoningItem["encrypted_content"]?.jsonPrimitive?.content)
        assertFalse(reasoningItem.containsKey("content"))
    }

    @Test
    fun `unencrypted reasoning should replay plaintext content`() {
        val reasoningItem = invokeBuildMessages(listOf(
            UIMessage(
                role = MessageRole.ASSISTANT,
                parts = listOf(UIMessagePart.Reasoning(
                    reasoning = "plaintext reasoning",
                    metadata = OpenAIReasoningMetadata(reasoningId = "rs_1").toMetadata(),
                    reasoningType = ReasoningType.REASONING_TEXT,
                )),
            ),
        )).single().jsonObject

        val content = reasoningItem["content"]?.jsonArray
        assertEquals(1, content?.size)
        assertEquals(
            "plaintext reasoning",
            content?.single()?.jsonObject?.get("text")?.jsonPrimitive?.content,
        )
        assertFalse(reasoningItem.containsKey("encrypted_content"))
    }

    @Test
    fun `deepseek responses replay plaintext even alongside previous encrypted metadata`() {
        val provider = ProviderSetting.OpenAI(baseUrl = "https://api.deepseek.com/v1")
        val message = UIMessage(role = MessageRole.ASSISTANT, parts = listOf(
            UIMessagePart.Reasoning(
                reasoning = "actual thinking",
                reasoningType = ReasoningType.REASONING_TEXT,
                metadata = OpenAIReasoningMetadata(reasoningId = "rs_ds", encryptedContent = "legacy").toMetadata()
            ),
            UIMessagePart.Text("answer")
        ))
        val body = api.buildRequestBody(
            provider,
            listOf(UIMessage.user("question"), message),
            createReasoningParams(),
            false
        )
        assertFalse(
            body["include"]?.jsonArray.orEmpty().any { it.jsonPrimitive.content == "reasoning.encrypted_content" }
        )
        val reasoning = body["input"]!!.jsonArray.map { it.jsonObject }.first {
            it["type"]?.jsonPrimitive?.content ==
                "reasoning"
        }
        assertEquals(
            "actual thinking",
            reasoning["content"]!!.jsonArray.single().jsonObject["text"]!!.jsonPrimitive.content
        )
        assertFalse(reasoning.containsKey("encrypted_content"))
        assertFalse(body["reasoning"]?.jsonObject?.containsKey("summary") == true)
        assertFalse(resolveResponseProviderCapabilities("relay.DeepSeek.example").supportEncryptedContent)
        assertTrue(resolveResponseProviderCapabilities("api.openai.com").supportEncryptedContent)
    }

    @Test
    fun `blank reasoning is omitted without losing assistant text`() {
        val input = api.buildMessages(
            listOf(
                UIMessage.assistant(
                    "answer"
                ).copy(
                    parts = listOf(
                        UIMessagePart.Reasoning(reasoning = "", reasoningType = ReasoningType.REASONING_TEXT),
                        UIMessagePart.Text("answer")
                    )
                )
            )
        )
        assertEquals(1, input.size)
        assertEquals("assistant", input.single().jsonObject["role"]!!.jsonPrimitive.content)
    }

    @Test fun `deepseek reasoning accompanies each tool continuation including missing parts`() {
        for (emptyPart in listOf(emptyList(), listOf(UIMessagePart.Reasoning(reasoning = "")))) {
            val message = UIMessage(role = MessageRole.ASSISTANT, parts = listOf(
                UIMessagePart.Reasoning(reasoning = "first", reasoningType = ReasoningType.REASONING_TEXT),
                createExecutedTool("call_1", "test_tool", "{}", "result"),
            ) + emptyPart + UIMessagePart.Text("done"))
            val params = TextGenerationParams(
                model = Model(
                    modelId = "deepseek-reasoner",
                    abilities = listOf(ModelAbility.REASONING, ModelAbility.TOOL)
                ),
                reasoningLevel = ReasoningLevel.AUTO,
                tools = listOf(Tool("test_tool", "test", execute = { emptyList() }))
            )
            val body = api.buildRequestBody(
                ProviderSetting.OpenAI(baseUrl = "https://relay.example/v1"),
                listOf(UIMessage.user("question"), message),
                params,
                false
            )
            val input = body["input"]!!.jsonArray.map { it.jsonObject }
            val reasoning = input.filter { it["type"]?.jsonPrimitive?.content == "reasoning" }
            assertEquals(2, reasoning.size)
            assertEquals(
                "",
                reasoning.last()["content"]!!.jsonArray.single().jsonObject["text"]!!.jsonPrimitive.content
            )
            assertTrue(reasoning.all { it.containsKey("id") && !it.containsKey("encrypted_content") })
            assertEquals(
                "reasoning",
                input[input.indexOfLast {
                    it["role"]?.jsonPrimitive?.content == "assistant"
                } - 1]["type"]!!.jsonPrimitive.content
            )
            for (provider in listOf(
                ProviderSetting.OpenAI(baseUrl = "https://api.openai.com/v1"),
                ProviderSetting.OpenAI(baseUrl = "https://api.deepseek.com/v1")
            )) {
                val normal = if (provider.baseUrl.contains("openai")) {
                    params.copy(model = params.model.copy(modelId = "gpt-5"))
                } else {
                    params.copy(tools = emptyList())
                }
                val previous = api.buildRequestBody(provider, listOf(UIMessage.assistant("done")), normal, false)
                assertFalse(previous["input"]!!.jsonArray.any {
                    it.jsonObject["type"]?.jsonPrimitive?.content ==
                        "reasoning"
                })
            }
        }
    }

    @Test fun `deepseek multi turn reasoning order and tool results hold in both stream modes and chat prefixes`() {
        for (stream in listOf(false, true)) {
            for (group in listOf(false, true)) {
                val prefix = if (group) "[Alice] " else ""
                val message = UIMessage(role = MessageRole.ASSISTANT, parts = listOf(
                    UIMessagePart.Reasoning(reasoning = "first", reasoningType = ReasoningType.REASONING_TEXT),
                    UIMessagePart.Text(prefix + "search"),
                    createExecutedTool("one", "test_tool", "{}", "one-result"),
                    createExecutedTool("two", "test_tool", "{}", "two-result"),
                    UIMessagePart.Text(prefix + "again"),
                    createExecutedTool("three", "test_tool", "{}", "three-result"),
                    UIMessagePart.Text(prefix + "done")
                ))
                val params = TextGenerationParams(
                    model = Model(
                        modelId = "deepseek-reasoner",
                        abilities = listOf(ModelAbility.REASONING, ModelAbility.TOOL)
                    ),
                    reasoningLevel = ReasoningLevel.AUTO,
                    tools = listOf(Tool("test_tool", "test", execute = { emptyList() }))
                )
                val input = api.buildRequestBody(
                    ProviderSetting.OpenAI(baseUrl = "https://relay.example/v1"),
                    listOf(UIMessage.user("question"), message),
                    params,
                    stream
                )["input"]!!.jsonArray.map { it.jsonObject }
                val types = input.map { it["type"]?.jsonPrimitive?.content ?: it["role"]!!.jsonPrimitive.content }
                assertEquals(listOf("user", "reasoning", "assistant", "function_call", "function_call",
                    "function_call_output", "function_call_output", "reasoning", "assistant", "function_call",
                    "function_call_output", "reasoning", "assistant"), types)
                val reasoning = input.filter { it["type"]?.jsonPrimitive?.content == "reasoning" }
                assertEquals(
                    listOf("first", "", ""),
                    reasoning.map { it["content"]!!.jsonArray.single().jsonObject["text"]!!.jsonPrimitive.content }
                )
                assertEquals(listOf(prefix + "search", prefix + "again", prefix + "done"), input
                    .filter {
                        it["role"]?.jsonPrimitive?.content == "assistant"
                    }.map { it["content"]!!.jsonPrimitive.content })
            }
        }
    }

    @Test fun `deepseek empty reasoning respects normal and custom disabled thinking`() {
        val provider = ProviderSetting.OpenAI(baseUrl = "https://api.deepseek.com/v1")
        val params =
            TextGenerationParams(
                model = Model(modelId = "deepseek-chat", abilities = listOf(ModelAbility.REASONING, ModelAbility.TOOL)),
                tools = listOf(Tool("test_tool", "test", execute = { emptyList() })),
                reasoningLevel = ReasoningLevel.OFF
            )
        for ((enabled, request) in listOf(
            false to params,
            true to params.copy(customBody = listOf(CustomBody(
                "thinking",
                buildJsonObject { put("type", "enabled") }
            )), model = params.model.copy(abilities = listOf(ModelAbility.TOOL))),
            false to params.copy(reasoningLevel = ReasoningLevel.AUTO, customBody = listOf(CustomBody(
                "thinking",
                buildJsonObject { put("type", "disabled") }
            )))
        )) {
            val input = api.buildRequestBody(
                provider,
                listOf(UIMessage.assistant("answer")),
                request,
                false
            )["input"]!!.jsonArray
            assertEquals(enabled, input.any { it.jsonObject["type"]?.jsonPrimitive?.content == "reasoning" })
        }
    }

    @Test
    fun `volc response api should not include reasoning summary`() {
        val providerSetting = ProviderSetting.OpenAI(
            baseUrl = "https://ark.cn-beijing.volces.com/api/v3"
        )
        val requestBody = invokeBuildRequestBody(
            providerSetting = providerSetting,
            params = createReasoningParams()
        )

        val reasoning = requestBody["reasoning"]?.jsonObject
        assertTrue("reasoning should exist", reasoning != null)
        assertFalse("volc should not include reasoning.summary", reasoning!!.containsKey("summary"))
    }

    @Test
    fun `openai response api should include reasoning summary`() {
        val providerSetting = ProviderSetting.OpenAI(
            baseUrl = "https://api.openai.com/v1"
        )
        val requestBody = invokeBuildRequestBody(
            providerSetting = providerSetting,
            params = createReasoningParams()
        )

        val reasoning = requestBody["reasoning"]?.jsonObject
        assertTrue("reasoning should exist", reasoning != null)
        assertEquals("auto", reasoning!!["summary"]?.jsonPrimitive?.content)
    }

    @Test
    fun `volc response api should keep reasoning effort when non auto`() {
        val providerSetting = ProviderSetting.OpenAI(
            baseUrl = "https://ark.cn-beijing.volces.com/api/v3"
        )
        val requestBody = invokeBuildRequestBody(
            providerSetting = providerSetting,
            params = createReasoningParams(reasoningLevel = ReasoningLevel.LOW)
        )

        val reasoning = requestBody["reasoning"]?.jsonObject
        assertTrue("reasoning should exist", reasoning != null)
        assertEquals("low", reasoning!!["effort"]?.jsonPrimitive?.content)
    }

    @Test
    fun `function tools and built-in tools should coexist in the same tools array`() {
        val requestBody = invokeBuildRequestBody(
            providerSetting = ProviderSetting.OpenAI(baseUrl = "https://api.openai.com/v1"),
            params = createToolParams(
                tools = listOf(createFunctionTool("get_weather")),
                builtInTools = setOf(BuiltInTools.Search)
            )
        )

        val tools = requestBody["tools"]?.jsonArray
        assertTrue("tools should exist", tools != null)
        val types = tools!!.map { it.jsonObject["type"]?.jsonPrimitive?.content }
        assertTrue("function tool should not be dropped", types.contains("function"))
        assertTrue("built-in web_search should be present", types.contains("web_search"))
        assertEquals(2, tools.size)
    }

    @Test
    fun `function tools should be sent when no built-in tools configured`() {
        val requestBody = invokeBuildRequestBody(
            providerSetting = ProviderSetting.OpenAI(baseUrl = "https://api.openai.com/v1"),
            params = createToolParams(tools = listOf(createFunctionTool("get_weather")))
        )

        val tools = requestBody["tools"]?.jsonArray
        assertEquals(1, tools?.size)
        assertEquals("function", tools!![0].jsonObject["type"]?.jsonPrimitive?.content)
        assertEquals("get_weather", tools[0].jsonObject["name"]?.jsonPrimitive?.content)
    }

    @Test
    fun `function tools should disable strict mode so optional fields stay optional`() {
        val requestBody = invokeBuildRequestBody(
            providerSetting = ProviderSetting.OpenAI(baseUrl = "https://api.openai.com/v1"),
            params = createToolParams(tools = listOf(createFunctionTool("get_weather")))
        )

        val tool = requestBody["tools"]!!.jsonArray[0].jsonObject
        assertEquals("false", tool["strict"]?.jsonPrimitive?.content)
    }

    @Test
    fun `tools key should be absent when neither function nor built-in tools exist`() {
        val requestBody = invokeBuildRequestBody(
            providerSetting = ProviderSetting.OpenAI(baseUrl = "https://api.openai.com/v1"),
            params = createToolParams()
        )

        assertFalse("tools key should not be written", requestBody.containsKey("tools"))
    }

    @Test
    fun `server tool should replay the original response item`() {
        val rawItem = buildJsonObject {
            put("type", "web_search_call")
            put("id", "ws_1")
            put("status", "completed")
            put("action", buildJsonObject { put("type", "search") })
        }
        val messages = listOf(
            UIMessage.user("search"),
            UIMessage(
                role = MessageRole.ASSISTANT,
                parts = listOf(UIMessagePart.ServerTool(
                    toolCallId = "ws_1",
                    toolName = "web_search",
                    status = ServerToolStatus.COMPLETED,
                    metadata = ServerToolMetadata(
                        protocol = ServerToolProtocol.OPENAI_RESPONSES,
                        call = rawItem,
                    ).toMetadata(),
                )),
            ),
        )

        val item = invokeBuildMessages(messages).last().jsonObject
        assertEquals(rawItem, item)
    }

    @Test
    fun `server tool should not replay Claude blocks into Responses input`() {
        val claudeCall = buildJsonObject {
            put("type", "server_tool_use")
            put("id", "srvtoolu_1")
            put("name", "web_search")
            put("input", buildJsonObject {})
        }
        val messages = listOf(
            UIMessage.user("search"),
            UIMessage(
                role = MessageRole.ASSISTANT,
                parts = listOf(UIMessagePart.ServerTool(
                    toolCallId = "srvtoolu_1",
                    toolName = "web_search",
                    status = ServerToolStatus.COMPLETED,
                    metadata = ServerToolMetadata(
                        protocol = ServerToolProtocol.ANTHROPIC_MESSAGES,
                        call = claudeCall,
                    ).toMetadata(),
                )),
            ),
        )

        val items = invokeBuildMessages(messages)

        assertEquals(1, items.size)
        assertEquals("user", items.single().jsonObject["role"]?.jsonPrimitive?.content)
    }

    // ==================== Helper Functions ====================

    private fun createToolParams(
        tools: List<Tool> = emptyList(),
        builtInTools: Set<BuiltInTools> = emptySet()
    ): TextGenerationParams {
        return TextGenerationParams(
            model = Model(
                modelId = "test-model",
                displayName = "test-model",
                abilities = listOf(ModelAbility.TOOL),
                tools = builtInTools
            ),
            tools = tools
        )
    }

    private fun createFunctionTool(name: String): Tool {
        return Tool(
            name = name,
            description = "test tool",
            parameters = { InputSchema.Obj(properties = JsonObject(emptyMap())) },
            execute = { emptyList() }
        )
    }

    private fun createExecutedTool(
        callId: String,
        name: String,
        input: String,
        output: String
    ): UIMessagePart.Tool {
        return UIMessagePart.Tool(
            toolCallId = callId,
            toolName = name,
            input = input,
            output = listOf(UIMessagePart.Text(output))
        )
    }

    @Test
    fun `deepseek normalized read link keeps exact replay payload`() {
        val raw = buildJsonObject {
            put("type", "web_search_call")
            put("id", "ds-read")
            put("status", "completed")
            put("kind", "read_link")
            put("opaque_signature", "preserve-unchanged")
            put("action", buildJsonObject { put("url", "https://example.org") })
        }
        val message = UIMessage(role = MessageRole.ASSISTANT, parts = listOf(UIMessagePart.ServerTool(
            toolCallId = "ds-read",
            toolName = "deepseek_read_url",
            status = ServerToolStatus.COMPLETED,
            metadata = ServerToolMetadata(protocol = ServerToolProtocol.OPENAI_RESPONSES, call = raw).toMetadata(),
        )))
        assertEquals(raw, invokeBuildMessages(listOf(message)).single())
    }

    @Test fun `deepseek forced server search declaration survives search provider mode`() {
        val search = createFunctionTool("search_web")
        val base = TextGenerationParams(
            model = Model(
                modelId = "alias",
                abilities = listOf(ModelAbility.TOOL, ModelAbility.REASONING)
            ),
            tools = listOf(search),
            reasoningLevel = ReasoningLevel.AUTO
        )
        for (stream in listOf(false, true)) {
            val request = api.buildRequestBody(
                ProviderSetting.OpenAI(baseUrl = "https://api.deepseek.com/v1"),
                listOf(UIMessage.user("hello")),
                base,
                stream
            )
            val types = request["tools"]!!.jsonArray.map { it.jsonObject["type"]!!.jsonPrimitive.content }
            assertTrue(types.contains("deepseek_web_search"))
            assertTrue(types.contains("function"))
        }
        val other = api.buildRequestBody(
            ProviderSetting.OpenAI(baseUrl = "https://api.example.org/v1"),
            listOf(UIMessage.user("hello")),
            base,
            false
        )
        assertFalse(other["tools"]!!.jsonArray.any { it.jsonObject["type"]?.jsonPrimitive?.content == "web_search" })
    }
}
