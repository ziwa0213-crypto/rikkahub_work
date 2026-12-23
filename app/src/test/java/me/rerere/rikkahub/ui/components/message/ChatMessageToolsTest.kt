package me.rerere.rikkahub.ui.components.message

import me.rerere.ai.ui.ServerToolMetadata
import me.rerere.ai.ui.ServerToolProtocol
import me.rerere.ai.ui.toMetadata
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.Json
import me.rerere.ai.ui.ServerToolStatus
import me.rerere.ai.ui.UIMessagePart
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatMessageToolsTest {
    private fun tool(name: String = "deepseek_web_search", output: String? = null) = UIMessagePart.ServerTool(
        toolCallId = "call",
        toolName = name,
        status = ServerToolStatus.COMPLETED,
        output = output?.let { Json.parseToJsonElement(it) },
    )

    @Test
    fun `map just the two built in names without changing the stored call`() {
        val search = tool().copy(status = ServerToolStatus.IN_PROGRESS)
        assertEquals("ds_search_web", search.localToolName())
        assertEquals("deepseek_web_search", search.toolName)
        assertEquals("ds_scrape_web", tool("deepseek_read_url").localToolName())
        for (name in listOf("search_web", "scrape_web", "web_search", "web_fetch", "deepseek_other")) {
            val other = tool(name, """{"sources":[{"title":"not a DeepSeek call"}]}""")
            assertEquals(name, other.localToolName())
            assertNull(other.deepSeekContent())
        }
    }

    @Test
    fun `sources keep returned snippets and title fallback without exposing the query or signed fields`() {
        val output = """
            {
              "action":{"queries":["private"]}, "signature":"not for display",
              "sources":[
                {"title":"Article","snippet":"Returned text","url":"https://example.org/news"},
                {"title":" ","url":"http://example.org/other"},
                {"title":"No link","snippet":null}
              ]
            }
        """.trimIndent()
        val call = tool(output = output)
        val content = requireNotNull(call.deepSeekContent())
        assertEquals(
            listOf(
                DeepSeekSource("Article", "https://example.org/news", "Returned text"),
                DeepSeekSource("http://example.org/other", "http://example.org/other", null),
                DeepSeekSource("No link", "", null),
            ),
            content.sources,
        )
        assertNull(content.error)
        assertEquals(Json.parseToJsonElement(output), call.output)
    }

    @Test
    fun `page follows sources and never adds a preview snippet`() {
        val result = tool(
            "deepseek_read_url",
            """{"sources":[{"title":"first"}],"page":{"title":"Page","url":"https://example.org","snippet":"ignored"}}""",
        )
        val pages = requireNotNull(result.deepSeekContent()).sources
        assertEquals(listOf("first", "Page"), pages.map { it.title })
        assertEquals(DeepSeekSource("Page", "https://example.org", null), pages.last())
        val page = tool("deepseek_read_url", """{"page":{"url":"https://example.org"}}""")
        assertEquals("https://example.org", page.deepSeekContent()?.sources?.single()?.title)
    }

    @Test
    fun `missing or malformed results do not create an empty expandable section`() {
        for (output in listOf(
            null,
            "null",
            "[]",
            "{}",
            """{"sources":[],"page":null,"error":null}""",
            """{"sources":[null,17,{},{"url":{},"title":null}],"page":[],"error":"  "}""",
            """{"action":{"queries":["hidden"]},"signature":"hidden","sources":{}}""",
        )) {
            assertNull(tool(output = output).deepSeekContent())
        }
    }

    @Test
    fun `errors remain visible without sources`() {
        val failure = tool(output = """{"error":{"code":"timeout"}}""").copy(status = ServerToolStatus.FAILED)
        val content = requireNotNull(failure.deepSeekContent())
        assertTrue(content.sources.isEmpty())
        assertEquals("timeout", content.error)
        assertEquals("error", tool(output = """{"error":"error"}""").deepSeekContent()?.error)
    }

    @Test
    fun `only web links can open`() {
        for (url in listOf("http://example.org", "HTTPS://example.org/path?q=1")) {
            assertTrue(DeepSeekSource("title", url, null).canOpen)
        }
        for (url in listOf(
            "",
            "https://",
            "file:///tmp/doc",
            "intent://app",
            "javascript:void(0)",
            "content://doc",
            "//example.org"
        )) {
            assertFalse(DeepSeekSource("title", url, null).canOpen)
        }
    }

    @Test
    fun `responses metadata renders only for deepseek including legacy names`() {
        fun legacy(raw: String, protocol: ServerToolProtocol = ServerToolProtocol.OPENAI_RESPONSES) =
            tool("web_search").copy(metadata = ServerToolMetadata(protocol, Json.parseToJsonElement(raw).jsonObject).toMetadata())
        val search = """{"kind":"search","action":{"sources":[{"url":"https://test.org","title":"Title","snippet":"Body"}]}}"""
        assertEquals("ds_search_web", legacy(search).localToolName())
        assertEquals(DeepSeekSource("Title", "https://test.org", "Body"), legacy(search).deepSeekContent()?.sources?.single())
        val read = legacy("""{"kind":"read_link","page":{"title":"Page","url":"https://test.org","snippet":"ignored"}}""")
        assertEquals("ds_scrape_web", read.localToolName())
        assertNull(read.deepSeekContent()?.sources?.single()?.snippet)
        assertEquals("E", legacy("""{"kind":"deep_search","error":{"code":"E"}}""").deepSeekContent()?.error)
        assertNull(legacy("""{"kind":"image_search"}""").deepSeekContent())
        assertNull(legacy(search, ServerToolProtocol.ANTHROPIC_MESSAGES).deepSeekContent())
        for (raw in listOf("{}", """{"kind":null}""", """{"kind":{}}""", """{"kind":""}""")) {
            assertEquals("web_search", legacy(raw).localToolName())
        }
    }
}
