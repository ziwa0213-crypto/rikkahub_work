package me.rerere.rikkahub.service.character

import me.rerere.ai.ui.UIMessage
import kotlin.uuid.Uuid

data class CharacterPresenceTurnResult(val conversationId: Uuid, val incarnation: Int, val response: UIMessage) {
    val silent get() = response.getTools().none { it.isPending } &&
        (response.toText().isBlank() || response.toText().trim() == "<silent>")
}
sealed interface PresenceCommit {
    data class Committed(val messageId: String) : PresenceCommit
    data object NotCommitted : PresenceCommit
    data object Unknown : PresenceCommit
}
sealed interface SpeakResult {
    data class Committed(val response: UIMessage?) : SpeakResult
    data object NotCommitted : SpeakResult
    data object Unknown : SpeakResult
}
