package me.rerere.rikkahub.data.ai

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import me.rerere.ai.core.Tool
import me.rerere.ai.provider.Model
import me.rerere.ai.ui.UIMessage
import me.rerere.ai.ui.UIMessagePart

/** A deliberately conservative text estimate, not a provider tokenizer or persisted model setting. */
internal object ContextBudget {
    private const val BACKGROUND_FALLBACK = 32_000
    private const val REQUEST_OVERHEAD = 256
    private const val MESSAGE_OVERHEAD = 16
    private const val TOOL_OVERHEAD = 32

    fun estimateTokens(text: String): Int {
        var units = 0L
        for (char in text) units += if (char.code >= 0x2E80) 4 else 1
        return ((units + 3) / 4).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
    }

    // toText() excludes tool arguments/results and reasoning. Count the serialized parts instead,
    // including all read-back data in later agent steps, plus framing/schema overhead.
    fun estimateTokens(messages: List<UIMessage>): Int = messages.sumOf { message ->
        MESSAGE_OVERHEAD.toLong() + message.parts.sumOf { part ->
            estimateTokens(Json.encodeToString(UIMessagePart.serializer(), part)).toLong()
        }
    }.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()

    fun backgroundLimit(model: Model): Int =
        model.contextLength.takeIf { it > 0 } ?: BACKGROUND_FALLBACK

    fun outputReserve(limit: Int): Int = (limit / 8).coerceIn(2_000, 8_000)

    fun measure(model: Model, messages: List<UIMessage>, tools: List<Tool> = emptyList()): BackgroundRequestBudget {
        val schemaTokens = tools.sumOf { tool ->
            TOOL_OVERHEAD.toLong() + estimateTokens(tool.name) + estimateTokens(tool.description) +
                estimateTokens(tool.parameters()?.let { Json.encodeToString(it) }.orEmpty())
        }
        val limit = backgroundLimit(model)
        return BackgroundRequestBudget(
            limit = limit,
            reserve = outputReserve(limit),
            inputTokens = (REQUEST_OVERHEAD + estimateTokens(messages).toLong() + schemaTokens)
                .coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
        )
    }

    fun requireFits(model: Model, messages: List<UIMessage>, tools: List<Tool> = emptyList()): BackgroundRequestBudget =
        measure(model, messages, tools).also { if (!it.fits) throw BackgroundContextBudgetExceeded(it) }

    /** Truncate request copies only; never split a surrogate pair or exceed the ellipsis budget. */
    fun truncateText(text: String, maxTokens: Int, maxCharacters: Int = Int.MAX_VALUE): String {
        if (maxTokens <= 0 || maxCharacters <= 0) return ""
        if (text.length <= maxCharacters && estimateTokens(text) <= maxTokens) return text
        val suffix = "...".take(maxCharacters)
        val availableUnits = (maxTokens - estimateTokens(suffix)).coerceAtLeast(0).toLong() * 4
        val characterLimit = (maxCharacters - suffix.length).coerceAtLeast(0)
        var units = 0L
        var end = 0
        while (end < text.length && end < characterLimit) {
            val cost = if (text[end].code >= 0x2E80) 4 else 1
            if (units + cost > availableUnits) break
            units += cost
            end++
        }
        if (end > 0 && end < text.length && text[end - 1].isHighSurrogate() && text[end].isLowSurrogate()) end--
        return text.take(end) + suffix
    }
}

internal data class BackgroundRequestBudget(val limit: Int, val reserve: Int, val inputTokens: Int) {
    val fits: Boolean get() = inputTokens.toLong() + reserve <= limit
    override fun toString(): String = "estimated_input=$inputTokens output_reserve=$reserve limit=$limit"
}

internal class BackgroundContextBudgetExceeded(val budget: BackgroundRequestBudget) :
    IllegalStateException("Background request exceeds context budget: $budget")
