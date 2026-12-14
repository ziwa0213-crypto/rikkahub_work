package me.rerere.rikkahub.data.ai

import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import me.rerere.ai.core.MessageRole
import me.rerere.ai.core.Tool
import me.rerere.ai.provider.Model
import me.rerere.ai.ui.UIMessage
import me.rerere.ai.ui.UIMessagePart
import me.rerere.rikkahub.data.ai.prompts.buildCharacterMemoryConsolidationPrompt
import me.rerere.rikkahub.data.ai.prompts.buildMemoryConsolidationInput
import me.rerere.rikkahub.data.ai.prompts.buildMemoryConsolidationPrompt
import me.rerere.rikkahub.data.ai.tools.dialogueMessages
import me.rerere.rikkahub.data.model.Conversation
import me.rerere.rikkahub.data.model.MemoryFile
import me.rerere.rikkahub.data.model.RowMemory
import me.rerere.rikkahub.data.model.toMessageNode
import org.junit.Assert.*
import org.junit.Test
import kotlin.uuid.Uuid

class MemoryConsolidationBudgetTest {
    private val model = Model(contextLength = 32_000)
    private val zone = TimeZone.currentSystemDefault()
    private fun date(index: Int) = LocalDateTime(2026, 1, 1, 10, index / 60, index % 60)
    private fun time(index: Int) = date(index).toInstant(zone).toEpochMilliseconds()
    private fun message(index: Int, role: MessageRole, text: String) = UIMessage(role = role, parts = listOf(UIMessagePart.Text(text)), createdAt = date(index))
    private fun dialogue(turns: Int, user: String = "question", assistant: String = "reply") = (1..turns).flatMap {
        listOf(message(it * 2 - 1, MessageRole.USER, user), message(it * 2, MessageRole.ASSISTANT, assistant))
    }
    private fun batch(messages: List<UIMessage>, mark: Long = 0): MemoryConsolidationBatch {
        val conversation = Conversation(assistantId = Uuid.random(), title = "Conversation", messageNodes = messages.map { it.toMessageNode() })
        val pending = pendingMemoryTurns(conversation.dialogueMessages(), time(119), mark, zone)
        return MemoryConsolidationBatch(conversation, pending)
    }
    private fun plan(batches: List<MemoryConsolidationBatch>, files: List<MemoryFile> = emptyList(), rows: List<RowMemory> = emptyList(), model: Model = this.model, tools: List<Tool> = emptyList(), fullReview: Boolean = false, characterMode: Boolean = false) =
        planMemoryConsolidation(model, tools, files, rows, batches, fullReview, characterMode)

    @Test fun normalInputsRetainEveryBatchContextRowAndExistingPromptFormat() {
        val source = listOf(batch(dialogue(2)), batch(dialogue(3)))
        val rows = listOf(RowMemory(1, "remember this"))
        val files = listOf(MemoryFile("/profile.md", "short profile", 0))
        val result = plan(source, files, rows)
        assertTrue(result.budget.fits)
        assertEquals(source, result.batches)
        assertEquals(MemoryConsolidationLimits(), result.limits)
        assertEquals(buildMemoryConsolidationInput(files, source.map { it.input(result.limits) }, rows), result.messages.single().toText())
    }

    @Test fun eightLongConversationsAnd200MemoriesAlwaysFitOrSkipLocally() {
        val source = (1..8).map { batch(dialogue(12, "长".repeat(8_000), "答".repeat(4_000))) }
        val rows = (1..200).map { RowMemory(it, "事实".repeat(15)) }
        val result = plan(source, rows = rows)
        assertTrue(result.budget.fits)
        assertEquals(1, result.batches.size)
        assertTrue(result.budget.inputTokens + result.budget.reserve <= result.budget.limit)
        assertEquals(12, source.first().pending.turns.size)
    }

    @Test fun removesConversationsBeforeChangingPerConversationLimits() {
        val source = (1..8).map { batch(dialogue(1, "长".repeat(4_000), "答".repeat(1_500))) }
        val result = plan(source)
        assertTrue(result.budget.fits)
        assertTrue(result.batches.size in 1..7)
        assertEquals(source.take(result.batches.size), result.batches)
        assertEquals(MemoryConsolidationLimits(), result.limits)
    }

    @Test fun atMostEightConversationsAreSelected() {
        val source = (1..10).map { batch(dialogue(1)) }
        assertEquals(source.take(8), plan(source).batches)
    }

    @Test fun recentContextIsCountedAndReducedBeforeNewTurnCaps() {
        val source = listOf(batch(dialogue(4, "旧".repeat(500), "答".repeat(500)), mark = time(6)))
        val full = plan(source)
        assertEquals(6, full.limits.recentMessages)
        val smaller = model.copy(contextLength = full.budget.inputTokens + 2_000 - 100)
        val result = plan(source, model = smaller)
        assertTrue(result.budget.fits)
        assertEquals(3, result.limits.recentMessages)
        assertEquals(4_000, result.limits.userLength)
        assertEquals(source.single().pending.turns, result.batches.single().pending.turns)
    }

    @Test fun longSingleMessagesAreTruncatedInRequestCopiesOnly() {
        val original = "长".repeat(50_000)
        val source = batch(dialogue(1, original))
        val result = plan(listOf(source))
        assertTrue(result.budget.fits)
        assertTrue(result.messages.single().toText().contains("..."))
        assertFalse(result.messages.single().toText().contains(original))
        assertEquals(original, source.conversation.currentMessages.first().toText())
    }

    @Test fun reducesMessageCapsBeforeRowsOrTurnCounts() {
        val source = batch(dialogue(12, "问".repeat(1_000), "答".repeat(2_000)))
        val result = plan(listOf(source))
        assertTrue(result.budget.fits)
        assertEquals(2_000, result.limits.userLength)
        assertEquals(750, result.limits.assistantLength)
        assertEquals(200, result.limits.rowMemories)
        assertEquals(12, result.batches.single().pending.turns.size)
    }

    @Test fun reducesRowsBeforeReducingTurnsAndDoesNotModifyStoredRows() {
        val rows = (1..200).map { RowMemory(it, "忆".repeat(250)) }
        // Leave room for the expanded inventory/chronicle prompt while keeping 200 rows over budget.
        val result = plan(listOf(batch(dialogue(1))), rows = rows, model = model.copy(contextLength = 40_000))
        assertTrue(result.budget.fits)
        assertEquals(100, result.limits.rowMemories)
        assertTrue(result.messages.single().toText().contains("100 more not shown"))
        assertEquals(200, rows.size)
        assertEquals(250, rows.first().content.length)
    }

    @Test fun aLargePinnedProfileReducesTranscriptButIsNeverSilentlyTruncated() {
        val profile = MemoryFile("/profile.md", "档".repeat(15_000), 0)
        val source = batch(dialogue(12, "问".repeat(4_000), "答".repeat(1_500)))
        val result = plan(listOf(source), files = listOf(profile))
        assertTrue(result.budget.fits)
        assertTrue(result.budget.toString(), result.batches.single().pending.turns.size <= 3)
        assertTrue(result.messages.single().toText().contains(profile.content))
    }

    @Test fun impossibleFixedContextIsRejectedEvenForManualFullReview() {
        val files = listOf(MemoryFile("/profile.md", "档".repeat(40_000), 0))
        val source = batch(dialogue(12, "问".repeat(8_000), "答".repeat(4_000)))
        val result = plan(listOf(source), files, fullReview = true)
        assertFalse(result.budget.fits)
        assertFalse(plan(emptyList(), files, fullReview = true).budget.fits)
        assertEquals(12, source.pending.turns.size)
        assertEquals(time(119), source.pending.consolidatedThrough)
    }

    @Test fun systemToolPromptsAreIncludedInTheFixedCost() {
        val tool = Tool("memory_read", "read", systemPrompt = { _, _ -> "中".repeat(40_000) }, execute = { emptyList() })
        val result = plan(listOf(batch(dialogue(1))), tools = listOf(tool))
        assertFalse(result.budget.fits)
        assertTrue(result.budget.inputTokens > 40_000)
    }

    @Test fun turnReductionAdvancesOnlyThroughSubmittedPrefixAndKeepsBacklog() {
        val messages = dialogue(15, "问".repeat(8_000), "答".repeat(4_000))
        val source = batch(messages)
        val result = plan(listOf(source))
        assertTrue(result.budget.fits)
        val submitted = result.batches.single().pending
        assertEquals(6, submitted.turns.size)
        assertEquals(15, submitted.totalTurns)
        val next = pendingMemoryTurns(messages, time(119), submitted.consolidatedThrough!!, zone)
        assertEquals((6 until 15).map { it * 2 }, next.turns.map { it.position })
        assertEquals(12, source.pending.turns.size)
    }

    @Test fun equalTimestampGroupsCannotBeSplitByReducedProgress() {
        val messages = (1..12).flatMap { dialogue(1, "问".repeat(8_000), "答".repeat(4_000)) }
        val source = batch(messages)
        assertEquals(source, source.takeTurns(3, zone))
        assertFalse(plan(listOf(source)).budget.fits)
    }

    @Test fun turnReductionChoosesAnEarlierSafeBoundaryForTimestampTies() {
        val messages = listOf(
            message(1, MessageRole.USER, "a"), message(2, MessageRole.ASSISTANT, "a"),
            message(3, MessageRole.USER, "b"), message(4, MessageRole.ASSISTANT, "b"),
            message(3, MessageRole.USER, "c"), message(4, MessageRole.ASSISTANT, "c"),
            message(5, MessageRole.USER, "d"), message(6, MessageRole.ASSISTANT, "d"),
        )
        val reduced = batch(messages).takeTurns(2, zone)
        assertEquals(1, reduced.pending.turns.size)
        val next = pendingMemoryTurns(messages, time(119), reduced.pending.consolidatedThrough!!, zone)
        assertEquals(listOf(2, 4, 6), next.turns.map { it.position })
    }

    @Test fun latestCheckpointBoundsPendingTurnsInitialProgressAndRecentContext() {
        val first = message(3, MessageRole.USER, "old summary").copy(isContextCheckpoint = true)
        val latest = message(7, MessageRole.USER, "latest summary").copy(isContextCheckpoint = true)
        val messages = dialogue(1, "ancient secret") + first + dialogue(1, "old secret") + latest +
            listOf(message(8, MessageRole.USER, "new"), message(9, MessageRole.ASSISTANT, "reply"))
        val source = batch(messages)
        assertEquals(listOf(6), source.pending.turns.map { it.position })
        assertEquals(time(8) - 1, initialMemoryProgress(messages, zone))
        val input = source.input(MemoryConsolidationLimits())
        assertEquals("", input.recentContext)
        assertTrue(input.newTurns.contains("[USER #6]: new"))
        assertFalse(input.newTurns.contains("secret"))
    }

    @Test fun justCompressedHistoryAndDanglingPreCheckpointApprovalProduceNoPendingTurns() {
        val waiting = UIMessage(role = MessageRole.ASSISTANT, parts = listOf(UIMessagePart.Tool("pending", "read", "{}")), createdAt = date(2))
        val checkpoint = message(3, MessageRole.USER, "summary").copy(isContextCheckpoint = true)
        val messages = listOf(message(1, MessageRole.USER, "old"), waiting, checkpoint)
        assertTrue(pendingMemoryTurns(messages, time(4), 0, zone).turns.isEmpty())
        assertEquals(0, initialMemoryProgress(messages, zone))
        val pulse = messages + message(4, MessageRole.ASSISTANT, "autonomous")
        val pending = pendingMemoryTurns(pulse, time(5), 0, zone, includeAutonomousReplies = true)
        assertEquals(listOf(3), pending.turns.map { it.position })
    }

    @Test fun characterSummaryIsBoundedInRequestCopiesAndSurvivesTurnReduction() {
        val original = "往".repeat(1_496) + "😀".repeat(3_000)
        val source = batch(dialogue(12)).copy(summary = original)
        val input = source.input(MemoryConsolidationLimits(), characterMode = true)

        assertTrue(input.summary.endsWith("..."))
        assertTrue(input.summary.length <= 1_500)
        assertTrue(ContextBudget.estimateTokens(input.summary) <= 1_500)
        assertFalse(input.summary.dropLast(3).last().isHighSurrogate())
        assertEquals(original, source.summary)
        assertEquals(input.summary, source.takeTurns(3, zone).input(MemoryConsolidationLimits(), true).summary)
        assertEquals("", source.input(MemoryConsolidationLimits()).summary)
    }

    @Test fun shortCharacterSummaryAndOriginalMessagePositionsAreRetained() {
        val checkpoint = message(3, MessageRole.USER, "earlier story").copy(isContextCheckpoint = true)
        val source = batch(dialogue(1, "old secret") + checkpoint +
            listOf(message(4, MessageRole.USER, "continue"), message(5, MessageRole.ASSISTANT, "The promise was kept")))
            .copy(summary = checkpoint.toText())
        val input = source.input(MemoryConsolidationLimits(), characterMode = true)

        assertEquals("earlier story", input.summary)
        assertEquals("", input.recentContext)
        assertTrue(input.newTurns.contains("[USER #3]: continue"))
        assertTrue(input.newTurns.contains("[ASSISTANT #4]: The promise was kept"))
        assertFalse(input.newTurns.contains("old secret"))
        assertFalse(input.newTurns.contains("earlier story"))
    }

    @Test fun characterSummaryPromptAndToolSchemaAreIncludedInTheFullRequestBudget() {
        val source = batch(dialogue(2)).copy(summary = "故".repeat(10_000))
        val tools = listOf(Tool("memory_read", "read", systemPrompt = { _, _ -> "tool system" }, execute = { emptyList() }))
        for (fullReview in listOf(false, true)) {
            val result = plan(listOf(source), tools = tools, fullReview = fullReview, characterMode = true)
            val request = memoryConsolidationMessages(result.messages, model, tools, fullReview, characterMode = true)
            val withoutSummary = plan(listOf(source.copy(summary = "")), tools = tools,
                fullReview = fullReview, characterMode = true)

            assertTrue(result.budget.fits)
            assertEquals(ContextBudget.measure(model, request, tools), result.budget)
            assertTrue(result.budget.inputTokens > withoutSummary.budget.inputTokens + 1_000)
            assertEquals(buildCharacterMemoryConsolidationPrompt(fullReview) + "\ntool system", request.first().toText())
            assertTrue(result.messages.single().toText().contains("<conversation_summary>"))
            assertFalse(result.messages.single().toText().contains(source.summary))
        }
    }

    @Test fun nonCharacterRequestsKeepTheSamePromptAndInputEvenWhenABatchHasSummary() {
        val plain = batch(dialogue(2))
        val withSummary = plain.copy(summary = "role only summary")
        val expected = plan(listOf(plain))
        val actual = plan(listOf(withSummary))

        assertEquals(expected.budget, actual.budget)
        assertEquals(expected.messages.single().toText(), actual.messages.single().toText())
        assertFalse(actual.messages.single().toText().contains("conversation_summary"))
        for (fullReview in listOf(false, true)) {
            assertEquals(buildMemoryConsolidationPrompt(fullReview),
                memoryConsolidationMessages(actual.messages, model, emptyList(), fullReview).first().toText())
        }
    }

    @Test fun characterSummaryCannotBypassAnImpossibleBudgetOrAdvanceSourceProgress() {
        val source = batch(dialogue(12, "问".repeat(4_000), "答".repeat(1_500))).copy(summary = "史".repeat(20_000))
        val originalProgress = source.pending.consolidatedThrough
        val result = plan(listOf(source), files = listOf(MemoryFile("/profile.md", "档".repeat(40_000), 0)),
            characterMode = true)

        assertFalse(result.budget.fits)
        assertEquals(originalProgress, source.pending.consolidatedThrough)
        assertEquals(12, source.pending.turns.size)
        assertEquals(20_000, source.summary.length)
    }
}
