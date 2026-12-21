package me.rerere.rikkahub.data.model

import me.rerere.ai.core.MessageRole
import me.rerere.ai.ui.UIMessage
import me.rerere.ai.ui.UIMessageAnnotation
import me.rerere.ai.ui.UIMessagePart
import me.rerere.ai.ui.limitContext
import kotlin.math.ceil
import kotlin.uuid.Uuid

data class ContextUsage(val currentTokens: Int, val maxTokens: Int) {
    val ratio: Float get() = if (maxTokens <= 0) 0f else (currentTokens.toFloat() / maxTokens).coerceIn(0f, 1f)
}

internal fun heuristicTokens(text: String): Int {
    val cjk = text.count { it.code in 0x4E00..0x9FFF }
    return ceil(cjk * 1.5 + (text.length - cjk) / 4.0).toInt()
}

private fun UIMessage.textTokens(): Long = parts.sumOf { part ->
    if (part is UIMessagePart.Text) heuristicTokens(part.text).toLong() else 0L
}

/** 从末尾回溯到最近一次可信请求，只估算此后新增的正文，不计入思考和工具结果。 */
internal fun List<UIMessage>.estimatedContextAfterServerTools(checkpointIndex: Int, replyIndex: Int): Int {
    val checkpoint = getOrNull(checkpointIndex)
    var total = 0L
    for (i in lastIndex downTo checkpointIndex + 1) {
        val message = this[i]
        // 压缩会把检查点插到保留的近期消息之前，这些旧回复的用量仍属于压缩前。
        if (i < replyIndex && message.role == MessageRole.ASSISTANT &&
            (checkpoint == null || message.createdAt >= checkpoint.createdAt)
        ) {
            val base = message.contextTokens()
            if (base != null) {
                total += base
                break
            }
        }
        total += message.textTokens()
    }
    return total.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
}

internal fun List<UIMessage>.estimateContextTokens(): Int {
    if (indexOfLast { it.isContextCheckpoint } > 0) {
        return limitContext(0).estimateContextTokens()
    }
    // Compression creates a new first message but retains older recent-message IDs and usage.
    // Those usage records describe the pre-compression context and must not be reused.
    val boundary = firstOrNull()?.createdAt
    asReversed().firstNotNullOfOrNull { message ->
        message.usage?.takeIf {
            message.role == MessageRole.ASSISTANT && !message.usesDeepSeekServerTools() &&
                (boundary == null || message.createdAt >= boundary) && (it.promptTokens > 0 || it.cachedTokens > 0)
        }
    }?.let {
        val total = it.promptTokens.coerceAtLeast(0).toLong() + it.cachedTokens.coerceAtLeast(0)
        return total.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
    }
    return sumOf { it.textTokens() }.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
}

internal data class TieredCompressContent(val primary: String, val others: String)

private fun String.headAndTail(limit: Int): String = if (length <= limit) {
    this
} else {
    val size = limit.coerceAtLeast(1)
    take(size / 2) + "…" + takeLast((size - 1) / 2)
}

internal fun buildTieredCompressContent(
    messages: List<UIMessage>,
    deputyMemberId: Uuid?,
    ownerLabel: String,
    primaryMaxLength: Int = 4000,
    otherPerMemberMaxLength: Int = 300,
): TieredCompressContent {
    fun UIMessage.sender() = annotations.filterIsInstance<UIMessageAnnotation.GroupSender>().firstOrNull()
    val (primary, others) = messages.partition {
        it.role == MessageRole.USER || (deputyMemberId != null && it.sender()?.memberId == deputyMemberId.toString())
    }
    return TieredCompressContent(
        primary.joinToString("\n") { message ->
            val name = if (message.role == MessageRole.USER) {
                ownerLabel
            } else {
                message.sender()?.memberName ?: message.role.name
            }
            "[$name]: ${message.toText().headAndTail(primaryMaxLength)}"
        },
        others.groupBy { it.sender()?.memberName ?: it.role.name }.entries.joinToString("\n") { (name, history) ->
            "- $name: ${history.joinToString(" ") { it.toText() }.headAndTail(otherPerMemberMaxLength)}"
        },
    )
}
