package me.rerere.rikkahub.data.ai

import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import me.rerere.ai.core.MessageRole
import me.rerere.ai.ui.UIMessage
import me.rerere.ai.ui.UIMessageAnnotation

internal const val ORIGINAL_MEMORY_BATCH_TURNS = 8

/** Unlike the legacy Pulse path, checkpoints never hide original turns from the organizer. */
internal fun pendingOriginalMemoryTurns(
    messages: List<UIMessage>,
    consolidatedAt: Long,
    throughTime: Long = Long.MAX_VALUE,
    timeZone: TimeZone = TimeZone.currentSystemDefault(),
): PendingMemoryTurns {
    fun UIMessage.time() = createdAt.toInstant(timeZone).toEpochMilliseconds()
    val originals = messages.withIndex().filter { (_, message) ->
        !message.isContextCheckpoint && !message.isSynthetic &&
            message.role in setOf(MessageRole.USER, MessageRole.ASSISTANT)
    }
    val starts = originals.indices.filter {
        it == 0 || (originals[it].value.role == MessageRole.USER && originals[it - 1].value.role != MessageRole.USER)
    }
    val all = starts.mapIndexed { index, start ->
        MemoryTurn(originals.subList(start, starts.getOrElse(index + 1) { originals.size }))
    }
    // Stop at the first unfinished turn; do not silently step over waiting tool approval.
    val closed = all.filter { turn -> turn.messages.any { it.value.time() > consolidatedAt } }
        .takeWhile { it.isFinished }.filter { turn ->
            turn.messages.all { it.value.time() <= throughTime }
        }.map { turn -> MemoryTurn(turn.messages.filter { it.value.time() > consolidatedAt }) }
    val count = (1..minOf(ORIGINAL_MEMORY_BATCH_TURNS, closed.size)).lastOrNull { size ->
        closed.take(size).maxOf { turn -> turn.messages.maxOf { it.value.time() } } <
            (closed.drop(size).minOfOrNull { turn -> turn.messages.minOf { it.value.time() } } ?: Long.MAX_VALUE)
    } ?: 0
    val selected = closed.take(count)
    return PendingMemoryTurns(
        turns = selected,
        totalTurns = closed.size,
        consolidatedThrough = selected.flatMap { it.messages }.maxOfOrNull { it.value.time() },
        originalRange = true,
    )
}

internal fun UIMessage.memorySpeaker(): String = annotations.filterIsInstance<UIMessageAnnotation.GroupSender>()
    .firstOrNull()?.let { " speaker=${it.memberName.replace(Regex("[\\r\\n<>]"), " ")}" }.orEmpty()
