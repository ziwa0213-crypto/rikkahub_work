package me.rerere.rikkahub.service.character

import me.rerere.rikkahub.data.model.Conversation
import me.rerere.rikkahub.data.model.isGroupChat
import me.rerere.rikkahub.data.model.isPulseChat
import kotlin.uuid.Uuid

/** A stale default must never redirect a proactive turn to another owner or mode. */
internal fun selectPresenceConversation(
    characterId: Uuid,
    preferred: Conversation?,
    recent: Conversation?,
): Conversation? = sequenceOf(preferred, recent).filterNotNull().firstOrNull {
    it.assistantId == characterId && !it.isGroupChat() && !it.isPulseChat()
}
