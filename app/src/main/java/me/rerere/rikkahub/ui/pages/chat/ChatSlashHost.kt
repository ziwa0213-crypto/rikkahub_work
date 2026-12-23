package me.rerere.rikkahub.ui.pages.chat

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.*
import me.rerere.ai.core.MessageRole
import me.rerere.rikkahub.R
import me.rerere.rikkahub.data.model.Conversation
import me.rerere.rikkahub.data.st.runtime.*
import me.rerere.rikkahub.data.st.script.StSlashHost

internal data class TavernProposal(
    val text: String,
    val expected: Conversation? = null,
    val updates: String? = null,
    val input: String? = null,
)

/** Synchronous script callbacks only propose UI actions; they cannot call tools or models. */
internal class ChatSlashHost(
    private val context: Context,
    private val conversation: () -> Conversation,
    private val authorized: () -> Boolean,
) : StSlashHost {
    val proposal = MutableStateFlow<TavernProposal?>(null)
    val output = MutableStateFlow<String?>(null)
    val frontend = MutableStateFlow(false)
    override val chatKey: String get() = conversation().id.toString()

    fun propose(text: String, input: Boolean): Boolean {
        if (!authorized() || text.length > 512 * 1024) return false
        return proposal.compareAndSet(null, if (input) TavernProposal(text = text, input = text)
            else TavernProposal(text = text, expected = conversation(), updates = text))
    }
    private fun prepare(text: String): String {
        propose(text, input = true)
        return context.getString(R.string.tavern_action_pending)
    }
    private fun unsupported(): String = context.getString(R.string.tavern_command_unavailable)
    override fun varOp(cmd: String, name: String, value: String): String? {
        if (!authorized()) return unsupported()
        val global = cmd.contains("global", ignoreCase = true)
        val key = if (global) null else chatKey
        return when {
            cmd.startsWith("set") -> { TavernVariableStore.macroSet(key, name, value); value }
            cmd.startsWith("get") -> TavernVariableStore.macroGet(key, name).orEmpty()
            cmd.startsWith("add") -> TavernVariableStore.macroAdd(key, name, value)
            cmd.startsWith("inc") -> TavernVariableStore.macroInc(key, name)
            cmd.startsWith("dec") -> TavernVariableStore.macroDec(key, name)
            cmd.startsWith("flush") -> { TavernVariableStore.macroDelete(key, name); "" }
            cmd.startsWith("list") -> (if (global) TavernVariableStore.getGlobal() else TavernVariableStore.getChat(chatKey)).toString()
            else -> unsupported()
        }
    }
    override fun insertMessage(role: MessageRole, text: String, name: String?, at: Int?): String = prepare(text)
    override fun trigger(): String = unsupported()
    override fun continueGen(prompt: String): String = prepare(prompt)
    override fun impersonate(prompt: String): String = prepare(prompt)
    override fun sysgen(prompt: String, name: String?, at: Int?, trim: Boolean): String = prepare(prompt)
    override fun gen(prompt: String, asRole: String, lock: Boolean, length: Int, name: String?, trim: Boolean): String = prepare(prompt)
    override fun persona(name: String, mode: String): String = unsupported()
    override fun renameChar(name: String): String = unsupported()
    override fun js(code: String): String {
        if (!authorized()) return unsupported()
        TavernRuntimeManager.runScript(code)
        return ""
    }
    override fun tavern(sub: String): String = context.getString(R.string.tavern_title)
    override fun echo(text: String, title: String?): String = text.also { output.value = it }
    override fun hideMessages(value: String, unhide: Boolean, nameFilter: String?): String {
        if (!authorized() || nameFilter != null) return unsupported()
        val nodes = conversation().messageNodes
        val bounds = value.split('-', limit = 2).mapNotNull { it.toIntOrNull() }
        if (bounds.isEmpty() || bounds.size > 2) return unsupported()
        val start = bounds[0].coerceAtLeast(0)
        val end = bounds.getOrElse(1) { start }.coerceAtMost(nodes.lastIndex)
        val data = buildJsonArray { if (start <= end) for (index in start..end) add(buildJsonObject {
            put("message_id", index); put("is_system", !unhide)
        }) }.toString()
        propose(data, false)
        return context.getString(R.string.tavern_action_pending)
    }
    override fun swipe(direction: String, await: Boolean): String {
        val nodes = conversation().messageNodes
        val node = nodes.lastOrNull() ?: return unsupported()
        val next = when (direction.lowercase()) {
            "left", "prev", "previous" -> node.selectIndex - 1
            "right", "next" -> node.selectIndex + 1
            else -> direction.toIntOrNull() ?: return unsupported()
        }
        if (next !in node.messages.indices) return unsupported()
        propose(buildJsonArray { add(buildJsonObject { put("message_id", nodes.lastIndex); put("swipe_id", next) }) }.toString(), false)
        return context.getString(R.string.tavern_action_pending)
    }
    override fun setInput(text: String): String = prepare(text)
    override fun getMessages(spec: String, includeNames: Boolean): String =
        if (authorized()) buildTavernChatJson(conversation(), null) else "[]"
    override fun executeJsSlashCommand(name: String, namedArgs: Map<String, String>, unnamedArgs: String, pipe: String): String? {
        if (!authorized()) return unsupported()
        return runBlocking { TavernRuntimeManager.executeJsSlashCommand(name, namedArgs, unnamedArgs, pipe) }
    }
    override fun expandMacros(text: String): String =
        if (authorized()) TavernRuntimeManager.evaluateMacrosFromJs(text) else text
    override fun injectPrompt(id: String, content: String, position: String, depth: Int, role: String, scan: Boolean, once: Boolean): String {
        if (!authorized()) return unsupported()
        InjectedPromptStore.inject(chatKey, listOf(InjectedPromptStore.InjectedPrompt(id, position, depth, role, content, scan, once)))
        return id
    }
    override fun listInjects(): String = InjectedPromptStore.rawSnapshot(chatKey).joinToString("\n") { it.id }
    override fun flushInjects(id: String): String {
        if (id.isBlank()) InjectedPromptStore.clear(chatKey) else InjectedPromptStore.uninject(chatKey, listOf(id))
        return ""
    }
}
