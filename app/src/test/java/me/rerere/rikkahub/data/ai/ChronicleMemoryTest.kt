package me.rerere.rikkahub.data.ai

import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import me.rerere.ai.core.MessageRole
import me.rerere.ai.provider.Model
import me.rerere.ai.ui.UIMessage
import me.rerere.ai.ui.UIMessageAnnotation
import me.rerere.ai.ui.UIMessagePart
import me.rerere.rikkahub.data.ai.prompts.buildCharacterMemoryConsolidationPrompt
import me.rerere.rikkahub.data.ai.prompts.buildGroupMemoryConsolidationPrompt
import me.rerere.rikkahub.data.ai.prompts.buildLegacyMemoryConsolidationPrompt
import me.rerere.rikkahub.data.ai.prompts.buildMemoryConsolidationPrompt
import me.rerere.rikkahub.data.ai.prompts.buildMemoryPrompt
import me.rerere.rikkahub.data.ai.tools.MemoryToolNames
import me.rerere.rikkahub.data.ai.tools.buildMemoryTools
import me.rerere.rikkahub.data.ai.tools.isMemoryConversationAllowed
import me.rerere.rikkahub.data.model.GROUP_CHAT_ASSISTANT_ID
import me.rerere.rikkahub.data.model.ChronicleOutline
import me.rerere.rikkahub.data.model.Conversation
import me.rerere.rikkahub.data.model.MemoryFile
import me.rerere.rikkahub.data.model.toMessageNode
import me.rerere.rikkahub.data.repository.FakeMemoryDAO
import me.rerere.rikkahub.data.repository.FakeMemoryEntityDAO
import me.rerere.rikkahub.data.repository.MemoryRepository
import me.rerere.rikkahub.data.repository.MemoryWriteResult
import org.junit.Assert.*
import org.junit.Test
import kotlin.uuid.Uuid

class ChronicleMemoryTest {
    private fun volume(title: String = "起念与约定", detail: String = "未注入的正文细节", time: String = "2026-12-14 10:00") = """
        ---
        type: chronicle
        name: 卷1
        summary: 吉他与琴行之约
        range: $time ~ $time
        ---
        ## 大纲
        - e01 | $title | $time

        ## e01 $title
        时间：$time
        正文：$detail
    """.trimIndent()
    private fun repo() = MemoryRepository(FakeMemoryDAO(), FakeMemoryEntityDAO())
    private fun message(index: Int, role: MessageRole, text: String = "原文$index") = UIMessage(
        role = role, parts = listOf(UIMessagePart.Text(text)),
        createdAt = LocalDateTime(2026, 12, 14, 10, index / 60, index % 60),
    )
    private fun millis(message: UIMessage) = message.createdAt.toInstant(TimeZone.UTC).toEpochMilliseconds()

    @Test fun outlineIsOneToOneAndDoesNotContainBodies() {
        val outline = ChronicleOutline.parseOutline(volume())
        assertEquals("e01", outline.sections.single().id)
        assertFalse(outline.text.contains("未注入的正文细节"))
        assertTrue(outline.sectionOf("e01")!!.contains("未注入的正文细节"))
        assertNull(outline.sectionOf("e02"))
    }

    @Test fun mismatchedTitlesDatesAndOverlongUnicodeTitlesAreRejected() {
        assertNotNull(ChronicleOutline.validationError(volume().replace("## e01 起念与约定", "## e01 不同标题")))
        assertNotNull(ChronicleOutline.validationError(volume(time = "2026-02-30 10:00")))
        assertNull(ChronicleOutline.validationError(volume(title = "😀".repeat(24))))
        assertNotNull(ChronicleOutline.validationError(volume(title = "😀".repeat(25))))
    }

    @Test fun chronicleByteLimitDiffersFromNormalMemoryAndPreservesVersionChecks() = runBlocking {
        val repo = repo()
        val content = volume(detail = "字".repeat(20_000))
        assertTrue(content.toByteArray().size > MemoryFile.MAX_BYTES)
        val created = repo.writeFile("owner", "/chronicle/0001.md", content, "new") as MemoryWriteResult.Success
        assertTrue(repo.writeFile("owner", "/ordinary.md", content, "new") is MemoryWriteResult.Rejected)
        assertTrue(repo.appendToFile("owner", "/chronicle/0001.md", volume(), "stale") is MemoryWriteResult.Conflict)
        assertEquals(content, created.file!!.content)
        assertEquals(MemoryFile.CHRONICLE_MAX_BYTES, MemoryFile.maxBytesFor("chronicle/0001.md"))
    }

    @Test fun appendKeepsOldDetailsAndSynchronizesIds() = runBlocking {
        val repo = repo()
        val old = (repo.writeFile("o", "/chronicle/0001.md", volume(), "new") as MemoryWriteResult.Success).file!!
        val next = (repo.appendToFile("o", old.path, volume("到了琴行", "新细节"), old.version) as MemoryWriteResult.Success).file!!
        val parsed = ChronicleOutline.parseOutline(next.content)
        assertEquals(listOf("e01", "e02"), parsed.sections.map { it.id })
        assertTrue(next.content.contains("未注入的正文细节"))
        assertTrue(parsed.sectionOf("e02")!!.startsWith("## e02 到了琴行"))
    }

    @Test fun fullVolumeRollsOverWithoutOverwritingAnyOldVolumeOrOtherOwner() = runBlocking {
        val repo = repo()
        val old = (repo.writeFile("o", "/chronicle/0001.md", volume(detail = "字".repeat(30_000)), "new") as MemoryWriteResult.Success).file!!
        repo.writeFile("other", "/chronicle/9999.md", volume(), "new")
        val next = (repo.appendToFile("o", old.path, volume("琴行阶段", "新".repeat(6_000)), old.version) as MemoryWriteResult.Success).file!!
        assertEquals("/chronicle/0002.md", next.path)
        assertEquals(old, repo.getFile("o", old.path))
        assertEquals("e01", ChronicleOutline.parseOutline(next.content).sections.single().id)
    }

    @Test fun invalidOrOversizedFragmentsNeverChangeOldVolume() = runBlocking {
        val repo = repo()
        val old = (repo.writeFile("o", "/chronicle/0001.md", volume(), "new") as MemoryWriteResult.Success).file!!
        assertTrue(repo.appendToFile("o", old.path, "plain text", old.version) is MemoryWriteResult.Rejected)
        assertTrue(repo.appendToFile("o", old.path, volume(detail = "字".repeat(40_000)), old.version) is MemoryWriteResult.Rejected)
        assertEquals(old, repo.getFile("o", old.path))
    }

    @Test fun systemPromptIncludesDirectoryAndLatestOutlineButNeverBody() {
        val prompt = buildMemoryPrompt(listOf(MemoryFile("/chronicle/0001.md", volume(), 0),
            MemoryFile("/profile.md", "保留完整个人档案", 0)))
        assertTrue(prompt.contains("保留完整个人档案"))
        assertTrue(prompt.contains("<chronicle_index>"))
        assertTrue(prompt.contains("吉他与琴行之约"))
        assertTrue(prompt.contains("- e01 | 起念与约定"))
        assertFalse(prompt.contains("未注入的正文细节"))
    }

    @Test fun allThreePromptsRequireContentSectionsAndInventoryButPulseKeepsLegacyPrompt() {
        for (prompt in listOf(buildMemoryConsolidationPrompt(false), buildCharacterMemoryConsolidationPrompt(false), buildGroupMemoryConsolidationPrompt(false))) {
            assertTrue(prompt.contains("Split by CONTENT, not message count"))
            assertTrue(prompt.contains("Mandatory inventory and verification"))
            assertTrue(prompt.contains("24 characters"))
            assertFalse(prompt.contains("Most runs should produce"))
        }
        assertFalse(buildLegacyMemoryConsolidationPrompt(false).contains("/chronicle/"))
        assertTrue(buildGroupMemoryConsolidationPrompt(false).contains("GroupSender"))
        assertTrue(buildMemoryConsolidationPrompt(false).contains("[stated]"))
    }

    @Test fun readOutlineAndConflictsNeverLeakWholeChronicle() = runBlocking {
        val repo = repo()
        repo.writeFile("owner", "/chronicle/0001.md", volume(), "new")
        val tools = buildMemoryTools(repo, "owner").associateBy { it.name }
        suspend fun call(name: String, section: String? = null) = tools.getValue(name).execute(buildJsonObject {
            put("path", "/chronicle/0001.md")
            if (section != null) put("section", section)
            if (name == MemoryToolNames.WRITE) { put("content", volume()); put("if_version", "stale") }
        }).filterIsInstance<UIMessagePart.Text>().joinToString { it.text }
        val read = call(MemoryToolNames.READ)
        assertTrue(read.contains("section"))
        assertFalse(read.contains("未注入的正文细节"))
        assertFalse(call(MemoryToolNames.OUTLINE).contains("未注入的正文细节"))
        assertFalse(call(MemoryToolNames.WRITE).contains("未注入的正文细节"))
        val section = Json.parseToJsonElement(call(MemoryToolNames.READ, "e01")).jsonObject["files"]!!.jsonArray.single().jsonObject
        assertTrue(section["content"].toString().contains("未注入的正文细节"))
    }

    @Test fun originalRangeIncludesPreCheckpointTurnsAndExcludesSyntheticSummary() {
        val first = listOf(message(1, MessageRole.USER), message(2, MessageRole.ASSISTANT))
        val checkpoint = message(3, MessageRole.ASSISTANT, "摘要不可整理").copy(isContextCheckpoint = true)
        val synthetic = message(4, MessageRole.USER, "合成不可整理").copy(isSynthetic = true)
        val tail = listOf(message(5, MessageRole.USER), message(6, MessageRole.ASSISTANT))
        val result = pendingOriginalMemoryTurns(first + checkpoint + synthetic + tail, 0, millis(first.last()), TimeZone.UTC)
        assertEquals(first, result.turns.flatMap { it.messages }.map { it.value })
        assertEquals(millis(first.last()), result.consolidatedThrough)
        val remaining = pendingOriginalMemoryTurns(first + checkpoint + synthetic + tail, result.consolidatedThrough!!, timeZone = TimeZone.UTC)
        assertEquals(tail, remaining.turns.flatMap { it.messages }.map { it.value })
    }

    @Test fun batchesNeverSplitEqualTimestampGroupsOrSkipUnfinishedTurns() {
        val messages = (1..13).flatMap { n -> listOf(message(n * 2, MessageRole.USER), message(n * 2 + 1, MessageRole.ASSISTANT)) }
        val first = pendingOriginalMemoryTurns(messages, 0, timeZone = TimeZone.UTC)
        assertEquals(8, first.turns.size)
        assertEquals(5, pendingOriginalMemoryTurns(messages, first.consolidatedThrough!!, timeZone = TimeZone.UTC).totalTurns)
        val sameTime = messages.map { it.copy(createdAt = messages.first().createdAt) }
        val blocked = pendingOriginalMemoryTurns(sameTime, 0, timeZone = TimeZone.UTC)
        assertEquals(13, blocked.totalTurns)
        assertTrue(blocked.turns.isEmpty())
        assertNull(blocked.consolidatedThrough)
        assertEquals(12, pendingOriginalMemoryTurns(messages.dropLast(1), 0, timeZone = TimeZone.UTC).totalTurns)
    }

    @Test fun storyInputKeepsEightThousandCharactersSpeakerAndTimestamp() {
        val messages = listOf(message(1, MessageRole.USER, "字".repeat(8000)),
            message(2, MessageRole.ASSISTANT, "细节").copy(annotations = listOf(UIMessageAnnotation.GroupSender("id", "小明"))))
        val conversation = Conversation(assistantId = Uuid.random(), messageNodes = messages.map { it.toMessageNode() })
        val batch = MemoryConsolidationBatch(conversation, pendingOriginalMemoryTurns(messages, 0, timeZone = TimeZone.UTC), "摘要".repeat(2000))
        val input = batch.input(MemoryConsolidationLimits(userLength = 8000, assistantLength = 8000), true)
        assertTrue(input.newTurns.contains("字".repeat(8000)))
        assertTrue(input.newTurns.contains("speaker=小明"))
        assertTrue(input.newTurns.contains("2026-12-14"))
        assertEquals(4000, input.summary.length)
    }

    @Test fun storyBudgetShrinksBatchesNotOriginalMessages() {
        val messages = (1..12).flatMap { n -> listOf(message(n * 2, MessageRole.USER, "字".repeat(3000)), message(n * 2 + 1, MessageRole.ASSISTANT, "回复")) }
        val conversation = Conversation(assistantId = Uuid.random(), messageNodes = messages.map { it.toMessageNode() })
        val batch = MemoryConsolidationBatch(conversation, pendingOriginalMemoryTurns(messages, 0, timeZone = TimeZone.UTC))
        val result = planMemoryConsolidation(Model(contextLength = 32_000), emptyList(), emptyList(), emptyList(), listOf(batch), false, groupMode = true)
        assertTrue(result.budget.fits)
        assertTrue(result.batches.single().pending.turns.size < 12)
        assertTrue(result.messages.single().toText().contains("字".repeat(3000)))
        assertEquals(8000, result.limits.userLength)
    }

    @Test fun fiftyTurnsAcrossThreeCheckpointsAreAllProcessedExactlyOnceInOriginalOrder() {
        val messages = (1..50).flatMap { n ->
            listOf(message(n * 3, MessageRole.USER), message(n * 3 + 1, MessageRole.ASSISTANT)) +
                if (n in listOf(12, 25, 40)) listOf(message(n * 3 + 2, MessageRole.ASSISTANT, "summary").copy(isContextCheckpoint = true)) else emptyList()
        }
        var mark = 0L
        val seen = mutableListOf<Uuid>()
        repeat(7) {
            val batch = pendingOriginalMemoryTurns(messages, mark, timeZone = TimeZone.UTC)
            seen += batch.turns.flatMap { it.messages }.map { it.value.id }
            mark = batch.consolidatedThrough!!
        }
        assertEquals(messages.filterNot { it.isContextCheckpoint }.map { it.id }, seen)
        assertEquals(100, seen.distinct().size)
        assertTrue(pendingOriginalMemoryTurns(messages, mark, timeZone = TimeZone.UTC).turns.isEmpty())
    }

    @Test fun consecutiveUserMessagesBelongToTheSameFinishedTurn() {
        val messages = listOf(message(1, MessageRole.USER), message(2, MessageRole.USER), message(3, MessageRole.ASSISTANT))
        val pending = pendingOriginalMemoryTurns(messages, 0, timeZone = TimeZone.UTC)
        assertEquals(1, pending.totalTurns)
        assertEquals(messages, pending.turns.single().messages.map { it.value })
    }

    @Test fun alreadyConsolidatedUnfinishedHistoryDoesNotBlockNewTurns() {
        val messages = listOf(message(1, MessageRole.USER), message(2, MessageRole.ASSISTANT).copy(
            parts = listOf(UIMessagePart.Tool(toolCallId = "old", toolName = "old", input = "{}", output = emptyList()))
        ), message(3, MessageRole.USER), message(4, MessageRole.ASSISTANT))
        val pending = pendingOriginalMemoryTurns(messages, millis(messages[1]), timeZone = TimeZone.UTC)
        assertEquals(messages.drop(2), pending.turns.single().messages.map { it.value })
    }

    @Test fun groupConversationReadRejectsOtherGroupsEvenWithSharedAssistantId() {
        val own = Conversation(assistantId = GROUP_CHAT_ASSISTANT_ID, messageNodes = emptyList())
        val other = own.copy(id = Uuid.random())
        val allowed = setOf(own.id)
        assertTrue(isMemoryConversationAllowed(own, setOf(GROUP_CHAT_ASSISTANT_ID), allowed))
        assertFalse(isMemoryConversationAllowed(other, setOf(GROUP_CHAT_ASSISTANT_ID), allowed))
        assertFalse(isMemoryConversationAllowed(own.copy(assistantId = Uuid.random()), setOf(GROUP_CHAT_ASSISTANT_ID), allowed))
    }

    @Test fun oversizedStoryMessageIncludesExactContinuationWithoutMutatingOriginal() {
        val messages = listOf(message(1, MessageRole.USER, "字".repeat(8001)), message(2, MessageRole.ASSISTANT))
        val conversation = Conversation(assistantId = Uuid.random(), messageNodes = messages.map { it.toMessageNode() })
        val batch = MemoryConsolidationBatch(conversation, pendingOriginalMemoryTurns(messages, 0, timeZone = TimeZone.UTC))
        val input = batch.input(MemoryConsolidationLimits(userLength = 8000, assistantLength = 8000), true)
        assertTrue(input.newTurns.contains("字".repeat(8000)))
        assertTrue(input.newTurns.contains("conversation_id=${conversation.id} offset=0 char_offset=8000"))
        assertEquals(8001, messages.first().toText().length)
    }

    @Test fun tooManyOutlineEntriesRequireMergeRatherThanDeletingOldDetails() {
        val entries = (1..151).joinToString("\n") { "- e${it.toString().padStart(2, '0')} | 事件 | 2026-12-14 10:00" }
        val sections = (1..151).joinToString("\n\n") { "## e${it.toString().padStart(2, '0')} 事件\n正文：细节" }
        assertTrue(runCatching { ChronicleOutline.parseOutline("## 大纲\n$entries\n\n$sections") }.isFailure)
    }
}
