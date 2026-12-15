package me.rerere.rikkahub.data.ai

import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.*
import me.rerere.ai.ui.UIMessage
import me.rerere.rikkahub.data.ai.tools.memoryReadPage
import me.rerere.rikkahub.data.model.Conversation
import me.rerere.rikkahub.data.model.toMessageNode
import org.junit.Assert.*
import org.junit.Test
import kotlin.uuid.Uuid

class MemoryContinuationTest {
    @Test fun continuationKeepsMessagePositionAndUnicodeOffsets() {
        val text = "🙂中".repeat(7001)
        val conversation = Conversation(assistantId = Uuid.random(), messageNodes =
            listOf(UIMessage.user("not this message"), UIMessage.assistant(text)).map { it.toMessageNode() })
        var offset = 0
        val read = StringBuilder()
        do {
            val page = memoryReadPage(conversation, 1, 1, offset, 6000, Int.MAX_VALUE)
            val row = page["messages"]!!.jsonArray.single().jsonObject
            assertEquals(1, row["position"]!!.jsonPrimitive.int)
            read.append(row["text"]!!.jsonPrimitive.content)
            val next = row["next_char_offset"]
            if (next == JsonNull) break
            offset = next!!.jsonPrimitive.int
            assertTrue(row["continuation"]!!.jsonPrimitive.content.contains("offset=1 char_offset=$offset"))
        } while (true)
        assertEquals(text, read.toString())
    }

    @Test fun readFitsSharedRemainingBudgetAndDoesNotGrantFullBudgetPerMessage() {
        val conversation = Conversation(assistantId = Uuid.random(), messageNodes =
            (1..3).map { UIMessage.user("字".repeat(10_000)).toMessageNode() })
        val page = memoryReadPage(conversation, 0, 3, 0, 12_000, 1800)
        assertTrue(ContextBudget.estimateTokens(listOf(UIMessage.user(page.toString()))) + 32 <= 1800)
        val row = page["messages"]!!.jsonArray.single().jsonObject
        assertTrue(row["truncated"]!!.jsonPrimitive.boolean)
        assertTrue(row["next_char_offset"]!!.jsonPrimitive.int in 1..1799)
    }

    @Test fun pageCursorReachesOldCandidateAndWrapsWithoutChangingWatermarks() = runBlocking {
        val pages = MemoryScanPages()
        val candidates = (0..120).toList()
        val seenOffsets = mutableListOf<Int>()
        suspend fun scan(key: String) = pages.next(key, 100) { offset ->
            seenOffsets += offset
            candidates.drop(offset).take(100)
        }
        assertFalse(120 in scan("owner"))
        assertTrue(120 in scan("owner"))
        assertEquals(100, scan("owner").size)
        assertEquals(listOf(0, 100, 0), seenOffsets)
        assertEquals(100, scan("other-owner").size)
        assertEquals(0, seenOffsets.last())
    }

    @Test fun emptyPageAfterConcurrentRemovalWrapsNextScan() = runBlocking {
        val pages = MemoryScanPages()
        pages.next("owner", 100) { List(100) { it } }
        assertTrue(pages.next<Int>("owner", 100) { emptyList() }.isEmpty())
        pages.next("owner", 100) { offset -> assertEquals(0, offset); listOf(1) }
        Unit
    }

    @Test fun insufficientBudgetCannotMasqueradeAsASuccessfulEmptyRead() {
        val conversation = Conversation(assistantId = Uuid.random(), messageNodes =
            listOf(UIMessage.user("unfinished content").toMessageNode()))
        val failure = assertThrows(BackgroundContextBudgetExceeded::class.java) {
            memoryReadPage(conversation, 0, 1, 0, 4000, 1)
        }
        assertFalse(failure.budget.fits)
    }

    @Test fun continuationOffsetDoesNotSkipTheStartOfFollowingMessages() {
        val conversation = Conversation(assistantId = Uuid.random(), messageNodes = listOf(
            UIMessage.user("earlier message"),
            UIMessage.assistant("abcremaining"),
            UIMessage.user("next message must be complete"),
        ).map { it.toMessageNode() })
        val rows = memoryReadPage(conversation, 1, 2, 3, 4000, Int.MAX_VALUE)["messages"]!!.jsonArray
        assertEquals(2, rows.size)
        assertEquals("remaining", rows[0].jsonObject["text"]!!.jsonPrimitive.content)
        assertEquals("next message must be complete", rows[1].jsonObject["text"]!!.jsonPrimitive.content)
        assertEquals(2, rows[1].jsonObject["position"]!!.jsonPrimitive.int)
    }
}
