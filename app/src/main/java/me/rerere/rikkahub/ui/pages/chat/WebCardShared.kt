package me.rerere.rikkahub.ui.pages.chat

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import me.rerere.ai.ui.UIMessagePart
import me.rerere.rikkahub.R
import me.rerere.rikkahub.data.datastore.Settings
import me.rerere.rikkahub.data.datastore.tavernActive
import me.rerere.rikkahub.data.model.Assistant
import me.rerere.rikkahub.data.model.Conversation
import me.rerere.rikkahub.data.model.isGroupChat
import me.rerere.rikkahub.data.model.isPulseChat
import me.rerere.rikkahub.data.st.extensions.*
import me.rerere.rikkahub.data.st.runtime.*
import me.rerere.rikkahub.data.st.script.StSlashExecutor
import me.rerere.rikkahub.data.skills.SkillManager
import me.rerere.rikkahub.data.skills.CommandFile
import me.rerere.rikkahub.data.skills.listCommands
import org.koin.compose.koinInject

internal val LocalTavernConversation = staticCompositionLocalOf<String?> { null }

@Composable
internal fun rememberTavernHost(vm: ChatVM, conversation: Conversation, settings: Settings, assistant: Assistant): ChatSlashHost? {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val scope = rememberCoroutineScope()
    val latestConversation by rememberUpdatedState(conversation)
    val latestSettings by rememberUpdatedState(settings)
    val latestAssistant by rememberUpdatedState(assistant)
    val enabled = settings.tavernActive && !conversation.isGroupChat() && !conversation.isPulseChat()
    var running by remember(conversation.id) { mutableStateOf(false) }
    val host = remember(vm, conversation.id) {
        ChatSlashHost(context, { latestConversation }, {
            running && latestSettings.tavernActive && latestConversation.assistantId == latestAssistant.id
        })
    }
    LaunchedEffect(enabled, assistant, settings.tavernSelectedPreset, settings.tavernPresets, settings.tavernGlobalScripts,
        settings.tavernGlobalScriptsEnabled, settings.tavernPresetScripts, settings.tavernThirdPartyDisabled) {
        if (!enabled) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            val extensions = withContext(Dispatchers.IO) {
                TavernVariableStore.ensureInitialized(context)
                TavernVariableStore.importLegacy(settings.stVariables["global"].orEmpty(),
                    mapOf(conversation.id.toString() to settings.stVariables["conversation:${conversation.id}"].orEmpty()))
                listExtensions(context)
            }
            running = true
            val lease = java.util.concurrent.atomic.AtomicBoolean(true)
            val boundSettings = settings.copy(lorebooks = settings.lorebooks.filter { it.id in assistant.lorebookIds })
            val runtimeHost = TavernRuntimeManager.Host(
                conversationId = conversation.id.toString(),
                assistant = assistant,
                authorized = { lease.get() && running && latestSettings.tavernActive && latestConversation.id == conversation.id &&
                    latestConversation.assistantId == assistant.id && latestAssistant.id == assistant.id },
                chatJson = { buildTavernChatJson(latestConversation, latestSettings) },
                scripts = buildTavernScriptsJson(assistant, settings),
                lorebook = { name -> buildLorebookJson(assistant, name, boundSettings) },
                character = buildCharacterJson(assistant),
                worldNames = buildWorldNamesJson(boundSettings, assistant),
                extensions = buildRuntimeExtensionsJson(extensions, settings.tavernThirdPartyDisabled),
                extensionFolders = extensions.filter { it.folder !in settings.tavernThirdPartyDisabled }.map { it.folder }.toSet(),
                extensionSettings = { latestSettings.tavernExtensionSettings },
                saveExtensionSettings = { text -> scope.launch {
                    if (lease.get() && running && latestSettings.tavernActive && Json.parseToJsonElement(text) is JsonObject)
                        vm.updateSettings { it.copy(tavernExtensionSettings = text) }
                } },
                slash = { text -> if (running) StSlashExecutor.execute(text, host) else "" },
                proposeMessage = { text -> host.propose(text, true) },
                proposeChanges = { text -> host.propose(text, false) },
                nodeEnabled = { latestSettings.experimentalNodeService },
                messageIds = { latestConversation.messageNodes.map { it.id.toString() } },
                initialVariables = withContext(Dispatchers.Default) {
                    me.rerere.rikkahub.ui.components.richtext.MvuStore.wrap(
                        me.rerere.rikkahub.ui.components.richtext.MvuStore.fromLorebook(
                            boundSettings.lorebooks.asSequence().flatMap { it.entries.asSequence() }.map { it.name to it.content },
                            settings.displaySetting.userNickname.ifBlank { "user" },
                        )
                    ) ?: JsonObject(emptyMap())
                },
            )
            try {
                TavernRuntimeManager.attach(context, runtimeHost)
                awaitCancellation()
            } finally {
                lease.set(false)
                running = false
                host.proposal.value = null
                TavernRuntimeManager.detach(runtimeHost)
            }
        }
    }
    LaunchedEffect(conversation.messageNodes) {
        if (running) TavernRuntimeManager.fireConversationEvent(conversation.id.toString(), "chat_changed")
    }
    return host.takeIf { enabled }
}

@Composable
internal fun TavernControls(host: ChatSlashHost, vm: ChatVM, assistant: Assistant) {
    val proposal by host.proposal.collectAsStateWithLifecycle()
    val output by host.output.collectAsStateWithLifecycle()
    val buttons by TavernRuntimeManager.scriptButtonsFlow.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val skillManager: SkillManager = koinInject()
    var commands by remember { mutableStateOf<Map<String, CommandFile>>(emptyMap()) }
    LaunchedEffect(assistant.enabledSkills) {
        commands = withContext(Dispatchers.IO) {
            skillManager.listSkills().filter { it.name in assistant.enabledSkills }.flatMap { skill ->
                listCommands(skill.skillDir).map { (skill.name + ":" + it.name) to it }
            }.toMap()
        }
    }
    // Input and approval UI remains native even in frontend-card mode.
    Column(Modifier.fillMaxWidth()) {
        buttons.take(24).forEach { button ->
            TextButton(onClick = { TavernRuntimeManager.fireScriptButton(button) }) { Text(button.name) }
        }
    }
    proposal?.let { pending ->
        var applying by remember(pending) { mutableStateOf(false) }
        AlertDialog(onDismissRequest = { if (!applying) host.proposal.value = null },
            title = { Text(stringResource(R.string.tavern_confirm_action)) },
            text = { Text(pending.text.take(6000)) },
            dismissButton = { TextButton(enabled = !applying, onClick = { host.proposal.value = null }) { Text(stringResource(android.R.string.cancel)) } },
            confirmButton = { TextButton(enabled = !applying, onClick = {
                applying = true
                scope.launch {
                    try {
                        if (pending.input != null) { vm.inputState.exitEditing(); vm.inputState.setMessageText(pending.input) }
                        if (pending.expected != null && pending.updates != null) {
                            if (!vm.applyTavernChanges(pending.expected, pending.updates))
                                host.output.value = vm.contextString(R.string.tavern_action_stale)
                        }
                    } catch (e: CancellationException) { throw e } catch (_: Exception) {
                        host.output.value = vm.contextString(R.string.tavern_action_stale)
                    } finally { host.proposal.value = null }
                }
            }) { Text(stringResource(android.R.string.ok)) } })
    }
    output?.let { text ->
        AlertDialog(onDismissRequest = { host.output.value = null }, text = { Text(text.take(12000)) },
            confirmButton = { TextButton(onClick = { host.output.value = null }) { Text(stringResource(android.R.string.ok)) } })
    }
    // Read command files off-main; dispatch remains a user input, with original approval policy.
    DisposableEffect(host, commands) {
        tavernCommands[host] = commands
        onDispose { tavernCommands.remove(host) }
    }
}

private val tavernCommands = java.util.concurrent.ConcurrentHashMap<ChatSlashHost, Map<String, CommandFile>>()

internal suspend fun executeTavernInput(host: ChatSlashHost, parts: List<UIMessagePart>): Boolean {
    if (parts.size != 1) return false
    val text = (parts.singleOrNull() as? UIMessagePart.Text)?.text ?: return false
    if (!text.startsWith("/") || text.startsWith("//")) return false
    val command = text.substringAfter('/').substringBefore(' ').trim()
    val argument = text.substringAfter(' ', "")
    if (command == "frontend-card") { host.frontend.value = !host.frontend.value; return true }
    if (command == "help") {
        host.output.value = "/help\n/frontend-card\n/setvar key=value\n/getvar key\n/setinput text\n" +
            tavernCommands[host].orEmpty().entries.joinToString("\n") { "/" + it.key + " — " + it.value.description }
        return true
    }
    tavernCommands[host]?.get(command)?.let { file ->
        host.propose(file.content.replace("\$ARGUMENTS", argument), true)
        return true
    }
    val result = withContext(Dispatchers.IO) { StSlashExecutor.execute(text, host) }
    if (result.isNotBlank()) host.output.value = result
    return true
}
