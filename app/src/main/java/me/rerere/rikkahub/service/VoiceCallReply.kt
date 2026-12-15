package me.rerere.rikkahub.service

import kotlinx.coroutines.CompletableDeferred
import me.rerere.ai.core.MessageRole
import me.rerere.rikkahub.data.model.Conversation
import kotlin.uuid.Uuid

/** A single in-memory voice turn, including any number of approval resumptions. */
internal class VoiceCallReply(
    val reply: CompletableDeferred<String?>,
    private val previousIds: Set<Uuid>,
) {
    fun complete(conversation: Conversation) {
        reply.complete(
            conversation.currentMessages
                .filter { it.id !in previousIds && it.role == MessageRole.ASSISTANT }
                .joinToString("\n") { it.toText() }
        )
    }
}
