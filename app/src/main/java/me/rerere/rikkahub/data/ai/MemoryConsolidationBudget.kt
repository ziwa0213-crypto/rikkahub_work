package me.rerere.rikkahub.data.ai

import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import me.rerere.ai.core.Tool
import me.rerere.ai.provider.Model
import me.rerere.ai.ui.UIMessage
import me.rerere.rikkahub.data.ai.prompts.MemoryConsolidationConversation
import me.rerere.rikkahub.data.ai.prompts.buildCharacterMemoryConsolidationPrompt
import me.rerere.rikkahub.data.ai.prompts.buildMemoryConsolidationInput
import me.rerere.rikkahub.data.ai.prompts.buildMemoryConsolidationPrompt
import me.rerere.rikkahub.data.ai.tools.dialogueMessages
import me.rerere.rikkahub.data.model.Conversation
import me.rerere.rikkahub.data.model.MemoryFile
import me.rerere.rikkahub.data.model.RowMemory

internal data class MemoryConsolidationLimits(
    val recentMessages: Int = 6,
    val userLength: Int = 4_000,
    val assistantLength: Int = 1_500,
    val rowMemories: Int = 200,
)

internal data class MemoryConsolidationBatch(
    val conversation: Conversation,
    val pending: PendingMemoryTurns,
    val summary: String = "",
) {
    fun input(limits: MemoryConsolidationLimits, characterMode: Boolean = false): MemoryConsolidationConversation {
        val firstPosition = pending.turns.first().position
        return MemoryConsolidationConversation(
            id = conversation.id.toString(),
            title = conversation.title,
            recentContext = memoryMessagesSinceCheckpoint(conversation.dialogueMessages())
                .filter { it.index < firstPosition }.takeLast(limits.recentMessages)
                .toMemoryTranscript(500, 500, tokenBounded = true),
            newTurns = pending.turns.flatMap { it.messages }
                .toMemoryTranscript(limits.userLength, limits.assistantLength, tokenBounded = true),
            summary = if (characterMode) ContextBudget.truncateText(summary, 1_500, 1_500) else "",
        )
    }

    fun takeTurns(limit: Int, timeZone: TimeZone = TimeZone.currentSystemDefault()): MemoryConsolidationBatch {
        if (pending.turns.size <= limit) return this
        fun MemoryTurn.time() = anchorMessage.createdAt.toInstant(timeZone).toEpochMilliseconds()
        // The persisted progress is a timestamp, not a position. Never split equal-time turns or
        // jump over a later turn with an earlier timestamp: that would silently mark omitted work done.
        val count = (1..limit).lastOrNull { size ->
            pending.turns.take(size).maxOf { it.time() } < pending.turns.drop(size).minOf { it.time() }
        } ?: return this
        val through = pending.turns.drop(count).minOf { it.time() } - 1
        return copy(pending = PendingMemoryTurns(
            turns = pending.turns.take(count),
            totalTurns = pending.totalTurns,
            consolidatedThrough = minOf(pending.consolidatedThrough ?: through, through),
        ))
    }
}

internal data class MemoryConsolidationPlan(
    val batches: List<MemoryConsolidationBatch>,
    val messages: List<UIMessage>,
    val budget: BackgroundRequestBudget,
    val limits: MemoryConsolidationLimits,
)

internal fun memoryConsolidationMessages(
    messages: List<UIMessage>,
    model: Model,
    tools: List<Tool>,
    fullReview: Boolean,
    characterMode: Boolean = false,
): List<UIMessage> {
    val prompt = if (characterMode) {
        buildCharacterMemoryConsolidationPrompt(fullReview)
    } else {
        buildMemoryConsolidationPrompt(fullReview)
    }
    val system = (listOf(prompt) + tools.map { it.systemPrompt(model, messages) })
        .filter { it.isNotBlank() }.joinToString("\n")
    return listOf(UIMessage.system(system)) + messages
}

/** Measure the complete rendered request at every stage, not just the new-turn transcript. */
internal fun planMemoryConsolidation(
    model: Model,
    tools: List<Tool>,
    files: List<MemoryFile>,
    rowMemories: List<RowMemory>,
    batches: List<MemoryConsolidationBatch>,
    fullReview: Boolean,
    characterMode: Boolean = false,
): MemoryConsolidationPlan {
    var selected = batches.take(8)
    var limits = MemoryConsolidationLimits()
    fun measure(): MemoryConsolidationPlan {
        val messages = listOf(UIMessage.user(buildMemoryConsolidationInput(
            files = files,
            rowMemories = rowMemories,
            conversations = selected.map { it.input(limits, characterMode) },
            rowMemoryLimit = limits.rowMemories,
            characterMode = characterMode,
        )))
        return MemoryConsolidationPlan(selected, messages, ContextBudget.measure(
            model,
            memoryConsolidationMessages(messages, model, tools, fullReview, characterMode),
            tools,
        ), limits)
    }
    var plan = measure()
    while (!plan.budget.fits && selected.size > 1) {
        selected = selected.dropLast(1)
        plan = measure()
    }
    if (plan.budget.fits) return plan
    for (recent in listOf(3, 0)) {
        limits = limits.copy(recentMessages = recent)
        plan = measure()
        if (plan.budget.fits) return plan
    }
    limits = limits.copy(userLength = 2_000, assistantLength = 750)
    plan = measure()
    if (plan.budget.fits) return plan
    for (rows in listOf(100, 50)) {
        limits = limits.copy(rowMemories = rows)
        plan = measure()
        if (plan.budget.fits) return plan
    }
    for (turns in listOf(6, 3)) {
        selected = selected.map { it.takeTurns(turns) }
        plan = measure()
        if (plan.budget.fits) return plan
    }
    // Caller must skip without running an agent or advancing any selected/omitted progress.
    return plan
}
