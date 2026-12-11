package me.rerere.rikkahub.data.ai.transformers

import me.rerere.ai.core.MessageRole
import me.rerere.ai.ui.UIMessage
import me.rerere.ai.ui.UIMessageAnnotation
import me.rerere.ai.ui.UIMessagePart

/** Marks proactive assistant messages in the request copy without changing stored history. */
object PresenceHistoryTransformer : InputMessageTransformer {
    override suspend fun transform(
        ctx: TransformerContext,
        messages: List<UIMessage>,
    ): List<UIMessage> = applyPresenceHistory(messages)
}

internal fun applyPresenceHistory(messages: List<UIMessage>): List<UIMessage> = messages.map { message ->
    val prefix = "（这条是你主动发起的）"
    val initiated = message.role == MessageRole.ASSISTANT &&
        message.annotations.any { it is UIMessageAnnotation.PresenceInitiated }
    if (!initiated) return@map message
    message.copy(parts = message.parts.map { part ->
        if (part is UIMessagePart.Text && !part.text.startsWith(prefix)) {
            part.copy(text = prefix + part.text)
        } else {
            part
        }
    })
}
