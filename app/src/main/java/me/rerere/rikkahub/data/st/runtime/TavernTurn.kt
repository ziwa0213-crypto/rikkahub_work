package me.rerere.rikkahub.data.st.runtime

import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.JsonObject
import me.rerere.ai.core.MessageRole
import me.rerere.ai.ui.UIMessage
import me.rerere.ai.ui.UIMessagePart
import me.rerere.rikkahub.data.ai.transformers.applyInjections
import me.rerere.rikkahub.data.datastore.Settings
import me.rerere.rikkahub.data.model.Assistant
import me.rerere.rikkahub.data.model.PromptInjection
import me.rerere.rikkahub.data.st.preset.SpresetCompat
import me.rerere.rikkahub.data.st.preset.parseStPresetBundleCompat
import me.rerere.rikkahub.data.st.regex.RegexPlacement
import me.rerere.rikkahub.data.st.regex.RegexScriptEngine

/** Request-only adapter. Never rebuild persisted messages or mutate tool/attachment parts. */
internal class TavernTurn(
    private val settings: Settings,
    private val assistant: Assistant,
    val conversationId: String,
    private val enabled: () -> Boolean,
) {
    private val presetRoot = settings.tavernPresets[settings.tavernSelectedPreset] as? JsonObject
    private val preset = presetRoot?.let { parseStPresetBundleCompat(it.toString(), settings.tavernSelectedPreset) }
    private val config = SpresetCompat.parse(presetRoot)
    private var stepInjections = emptyList<InjectedPromptStore.InjectedPrompt>()
    val scanText: String get() = stepInjections.filter { it.shouldScan }.joinToString("\n") { it.content }
    private val outputCache = mutableMapOf<Triple<String, Int, List<UIMessagePart>>, List<UIMessagePart>>()

    fun event(name: String, payload: String = "{}") {
        if (enabled()) TavernRuntimeManager.fireConversationEvent(conversationId, name, payload)
    }

    suspend fun beforePrepare() {
        stepInjections = emptyList()
        if (!enabled()) return
        TavernRuntimeManager.evaluateActiveInjectFilters(conversationId)
        if (enabled()) stepInjections = InjectedPromptStore.snapshot(conversationId)
    }

    suspend fun prepare(source: List<UIMessage>): List<UIMessage> {
        if (!enabled()) return source
        var messages = source.filterNot { it.isHidden }
        val injections = preset?.injections.orEmpty().filter { it.enabled }
        if (injections.isNotEmpty()) messages = applyInjections(messages, injections.groupBy { it.position })
        val dynamic = stepInjections.filter { it.position == "in_chat" }
        for (injection in dynamic) {
            val role = when (injection.role) {
                "assistant" -> MessageRole.ASSISTANT
                "user" -> MessageRole.USER
                else -> MessageRole.SYSTEM
            }
            val index = (messages.size - injection.depth).coerceIn(0, messages.size)
            messages = messages.toMutableList().apply {
                add(
                    index,
                    UIMessage(role = role, parts = listOf(UIMessagePart.Text(injection.content)), isSynthetic = true)
                )
            }
        }
        val texts = messages.flatMap { it.parts.filterIsInstance<UIMessagePart.Text>().map { part -> part.text } }
        val rendered = if (TavernRuntimeManager.activeConversationId ==
            conversationId) {
            TavernRuntimeManager.renderEjsBatch(texts)
        } else {
            null
        }
        if (rendered != null && rendered.size == texts.size && enabled()) {
            var index = 0
            messages = messages.map { message ->
                message.copy(parts = message.parts.map { part ->
                    if (part is UIMessagePart.Text) part.copy(text = rendered[index++]) else part
                })
            }
        }
        messages = messages.map { message ->
            message.copy(parts = message.parts.map { part ->
                if (part is UIMessagePart.Text) {
                    part.copy(text = RegexScriptEngine.getRegexedString(
                        part.text,
                        preset?.regexScripts.orEmpty(),
                        if (message.role ==
                            MessageRole.USER) {
                            RegexPlacement.USER_INPUT
                        } else {
                            RegexPlacement.AI_OUTPUT
                        },
                        isPrompt = true,
                    ))
                } else {
                    part
                }
            })
        }
        // Squashing pure-text histories is safe; mixed tool/media histories retain their structure.
        if (messages.all { it.parts.all { p -> p is UIMessagePart.Text } }) {
            messages =
                SpresetCompat.applyChatSquash(
                    messages,
                    config.chatSquash,
                    settings.displaySetting.userNickname,
                    assistant.name
                )
        }
        // Imported examples are request data, never executable tool calls.
        messages = SpresetCompat.applyMessageInjections(messages, config.copy(
            messageInjections = config.messageInjections.filter { it.toolCalls.isEmpty() && it.toolResults.isEmpty() },
        ))
        val processed = SpresetCompat.applyFinalRequestProcessing(
            messages,
            emptyList(),
            config.finalRequestProcessing
        )?.first
        if (processed != null) messages = mergeTavernTextChanges(messages, processed)
        if (TavernRuntimeManager.activeConversationId == conversationId && enabled()) {
            val result = TavernRuntimeManager.runGenerationHooks(
                buildStMessagesJson(messages)
            )?.let(::parseStGenerationHookResult)
            if (result?.aborted == true) throw CancellationException("Tavern generation stopped")
            if (result != null) messages = mergeTavernTextChanges(messages, result.messages)
        }
        if (enabled()) InjectedPromptStore.consumeOnce(conversationId, stepInjections.filter { it.once }.map { it.id })
        return messages
    }

    suspend fun finish(message: UIMessage, newPartsFrom: Int = 0): UIMessage {
        if (!enabled() || message.role != MessageRole.ASSISTANT) return message
        val from = newPartsFrom.coerceIn(0, message.parts.size)
        val prefix = message.parts.take(from)
        val newParts = message.parts.drop(from)
        val key = Triple(message.id.toString(), from, newParts)
        outputCache[key]?.let { return message.copy(parts = prefix + it) }
        val transformed = newParts.map { part ->
            if (part !is UIMessagePart.Text) return@map part
            // Process only this step's text. Never flatten across tools or replay an earlier step's variables.
            val single = message.copy(parts = listOf(part))
            val final = SpresetCompat.finalizeAssistantOutput(listOf(single), config.copy(
                outputPreprocessing = config.outputPreprocessing.copy(consumeToolCalls = false),
            ), toolCallsAlreadyFormatted = true).single()
            var text = RegexScriptEngine.getRegexedString(
                final.tavernText(),
                preset?.regexScripts.orEmpty(),
                RegexPlacement.AI_OUTPUT
            )
            if (enabled() && text.contains("UpdateVariable", ignoreCase = true)) {
                TavernVariableStore.mutateChat(conversationId) { variables ->
                    val update = UpdateVariableParser.apply(text, JsonObject(variables))
                    if (update.applied) {
                        variables.clear()
                        variables.putAll(update.variables)
                        text = update.text
                    }
                }
            }
            part.copy(text = text)
        }
        outputCache[key] = transformed
        return message.copy(parts = prefix + transformed)
    }
}

/** Same count/roles, text-only changes. IDs, usage, attachments and approvals stay original. */
internal fun mergeTavernTextChanges(original: List<UIMessage>, candidate: List<UIMessage>): List<UIMessage> {
    if (candidate.size != original.size ||
        candidate.indices.any { candidate[it].role != original[it].role }) {
        return original
    }
    if (candidate.sumOf { it.toText().length.toLong() } > 4L * 1024 * 1024) return original
    return original.zip(candidate) { old, changed -> old.withTavernText(changed.tavernText()) }
}

internal fun UIMessage.tavernText(): String =
    parts.filterIsInstance<UIMessagePart.Text>().joinToString("\n") { it.text }

/** A flat hook cannot redistribute text across intervening tool parts without changing their order. */
internal fun UIMessage.withTavernText(text: String): UIMessage {
    val count = parts.count { it is UIMessagePart.Text }
    if (count !=
        1) {
        return if (parts.isEmpty() && text.isNotEmpty()) copy(parts = listOf(UIMessagePart.Text(text))) else this
    }
    return copy(parts = parts.map { if (it is UIMessagePart.Text) it.copy(text = text) else it })
}
