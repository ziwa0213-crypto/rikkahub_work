package me.rerere.rikkahub.data.ai

import kotlin.uuid.Uuid

/** Process-local, bounded bookkeeping. Retries, tool approvals and compression are not new user turns. */
internal class StyleNoteRefineTracker {
    private data class Progress(
        val seen: LinkedHashSet<Uuid> = linkedSetOf(),
        var turns: Int = 0,
        var inFlight: Boolean = false
    )
    private val progress = LinkedHashMap<Uuid, Progress>(16, 0.75f, true)

    @Synchronized
    fun onCompleted(conversationId: Uuid, userMessageId: Uuid, every: Int): Boolean {
        if (every <= 0) {
            progress.remove(conversationId)
            return false
        }
        val state = progress.getOrPut(conversationId) { Progress() }
        if (progress.size > 128) progress.remove(progress.keys.first())
        if (!state.seen.add(userMessageId)) return false
        if (state.seen.size > 256) state.seen.remove(state.seen.first())
        state.turns++
        if (state.turns < every.coerceIn(1, 50) || state.inFlight) return false
        state.turns = 0
        state.inFlight = true
        return true
    }

    @Synchronized
    fun finished(conversationId: Uuid) {
        progress[conversationId]?.inFlight = false
    }
}
