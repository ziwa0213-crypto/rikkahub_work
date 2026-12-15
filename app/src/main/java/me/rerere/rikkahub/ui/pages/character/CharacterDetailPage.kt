package me.rerere.rikkahub.ui.pages.character

import android.util.Log

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import me.rerere.hugeicons.HugeIcons
import me.rerere.hugeicons.stroke.Brain02
import me.rerere.hugeicons.stroke.Tools
import me.rerere.rikkahub.R
import me.rerere.rikkahub.Screen
import me.rerere.rikkahub.data.datastore.SettingsStore
import me.rerere.rikkahub.data.model.*
import me.rerere.rikkahub.data.repository.*
import me.rerere.rikkahub.service.ChatService
import me.rerere.rikkahub.service.character.PresenceRuntimeStore
import me.rerere.rikkahub.ui.components.ai.McpPicker
import me.rerere.rikkahub.ui.components.nav.BackButton
import me.rerere.rikkahub.ui.components.ui.CardGroup
import me.rerere.rikkahub.ui.components.ui.CardGroupIcon
import me.rerere.rikkahub.ui.components.ui.CharacterExtensionTabs
import me.rerere.rikkahub.ui.components.ui.ExtensionSelector
import me.rerere.rikkahub.ui.context.LocalNavController
import me.rerere.rikkahub.ui.context.LocalSettings
import me.rerere.rikkahub.ui.pages.assistant.detail.*
import me.rerere.workspace.WorkspaceShellStatus
import org.koin.compose.koinInject
import kotlin.uuid.Uuid
import me.rerere.ui.components.RikkaConfirmDialog

@Composable
internal fun CharacterDetailPage(id: String) {
    val settings = LocalSettings.current
    val nav = LocalNavController.current
    val context = LocalContext.current
    val nameRequired by rememberUpdatedState(stringResource(R.string.character_name_required))
    val store: SettingsStore = koinInject()
    val conversations: ConversationRepository = koinInject()
    val chatService: ChatService = koinInject()
    val workspaces: WorkspaceRepository = koinInject()
    val scope = rememberCoroutineScope()
    val owner = Uuid.parse(id)
    val character = settings.findCharacter(owner)
    val allWorkspaces by remember(workspaces) { workspaces.listFlow() }.collectAsState(initial = emptyList())
    val workspace = allWorkspaces.firstOrNull { it.id == character?.workspaceId?.toString() && WorkspaceOwnerScope.CHARACTER.includes(it) }
    var tab by rememberSaveable(owner) { mutableIntStateOf(0) }
    var error by remember { mutableStateOf<String?>(null) }
    var installing by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    var showVoiceSettings by remember { mutableStateOf(false) }
    fun update(block: (Character) -> Character) {
        scope.launch { store.update { latest -> latest.copy(characters = latest.characters.map {
            if (it.id == owner) block(it).copy(updatedAt = System.currentTimeMillis()) else it
        }) } }
    }
    LaunchedEffect(owner, character?.workspaceId, character?.workspaceInitialized) {
        if (character != null && !character.workspaceInitialized) {
            try {
                val prepared = CharacterWorkspaceProvisioner.ensureWorkspace(workspaces, owner, character.workspaceId)
                CharacterWorkspaceProvisioner.provision(context, workspaces, prepared)
                update { if (it.workspaceId == character.workspaceId) it.copy(
                    workspaceId = Uuid.parse(prepared.id), workspaceInitialized = true,
                ) else it }
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { error = e.localizedMessage ?: e.javaClass.simpleName }
        }
    }
    val sections = listOf(R.string.character_card, R.string.assistant_page_tab_basic, R.string.assistant_page_tab_prompt,
        R.string.assistant_page_tab_request, R.string.assistant_page_tab_mcp,
        R.string.assistant_page_tab_extensions, R.string.character_advanced_options)
    // A previously saved eighth tab now opens Advanced options instead of an invalid index.
    val selectedTab = tab.coerceIn(sections.indices)
    Scaffold(topBar = { TopAppBar(title = { Text(character?.name?.ifBlank { stringResource(R.string.group_mode_role) }
        ?: stringResource(R.string.character_deleted)) }, navigationIcon = { BackButton() }, actions = {
            if (character != null) TextButton(onClick = {
                scope.launch {
                    try {
                        // Finish already-applied live edits before leaving; this is not a separate save transaction.
                        store.update { it }
                        if (store.settingsFlow.value.findCharacter(owner)?.name.isNullOrBlank()) {
                            error = nameRequired
                        } else nav.popBackStack()
                    } catch (e: CancellationException) { throw e }
                    catch (e: Exception) { error = e.localizedMessage ?: e.javaClass.simpleName }
                }
            }) { Text(stringResource(R.string.done)) }
        }) }) { padding ->
        if (character == null) return@Scaffold
        val assistant = character.toAssistant(settings)
        val editor = assistant.copy(systemPrompt = character.characterSystemPrompt, presetMessages = character.presetMessages)
        fun applyAssistant(new: Assistant) {
            scope.launch {
                try {
                    store.update { latest ->
                        latest.copy(characters = latest.characters.map { current ->
                            if (current.id == owner) current.withAssistantEdit(editor, new, latest)
                                .copy(updatedAt = System.currentTimeMillis()) else current
                        })
                    }
                } catch (e: CancellationException) { throw e }
                catch (e: Exception) { error = e.localizedMessage ?: e.javaClass.simpleName }
            }
        }
        Column(Modifier.fillMaxSize().padding(padding)) {
            PrimaryScrollableTabRow(selectedTabIndex = selectedTab) {
                sections.forEachIndexed { i, res -> Tab(selected = selectedTab == i, onClick = { tab = i }, text = { Text(stringResource(res)) }) }
            }
            error?.let { message -> Text(message, Modifier.padding(8.dp), color = MaterialTheme.colorScheme.error) }
            when (selectedTab) {
                0 -> CharacterCardTab(character, ::update,
                    installEnabled = workspace?.shellStatus == WorkspaceShellStatus.READY.name,
                    installing = installing, onInstall = {
                        val workspaceId = workspace?.id ?: return@CharacterCardTab
                        scope.launch {
                            installing = true
                            try {
                                CharacterWorkspaceProvisioner.prepareInstall(context, workspaces, workspaceId)
                                nav.navigate(Screen.WorkspaceTerminal(workspaceId, CharacterWorkspaceProvisioner.COMMAND))
                            } catch (e: CancellationException) { throw e }
                            catch (e: Exception) { error = e.localizedMessage ?: e.javaClass.simpleName }
                            finally { installing = false }
                        }
                    }, onDelete = { deleting = true })
                1 -> AssistantBasicContent(PaddingValues(), editor, settings.providers, emptyList(), allWorkspaces, ::applyAssistant,
                    ownerScope = WorkspaceOwnerScope.CHARACTER)
                2 -> CharacterPromptModulesContent(character, Modifier.fillMaxSize())
                3 -> AssistantRequestContent(PaddingValues(), editor, ::applyAssistant)
                4 -> McpPicker(assistant = editor, servers = settings.mcpServers, onUpdateAssistant = ::applyAssistant)
                5 -> ExtensionSelector(modifier = Modifier.weight(1f).padding(12.dp), assistant = editor, settings = settings,
                    allowedTabs = CharacterExtensionTabs, onUpdate = ::applyAssistant,
                    onNavigateToQuickMessages = { nav.navigate(Screen.QuickMessages) }, onNavigateToPrompts = { nav.navigate(Screen.Prompts) },
                    onNavigateToSkills = { nav.navigate(Screen.Skills) }, onNavigateToLorebooks = { nav.navigate(Screen.CharacterLorebooks) })
                6 -> {
                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
                        CardGroup {
                            if (settings.experimentalVoiceCall) item(
                                onClick = { showVoiceSettings = true },
                                headlineContent = { Text(stringResource(R.string.voice_call_title)) },
                                supportingContent = { Text(stringResource(R.string.voice_call_settings)) },
                            )
                            item(
                                onClick = { nav.navigate(Screen.CharacterMemory(id)) },
                                leadingContent = { CardGroupIcon(HugeIcons.Brain02) },
                                supportingContent = { Text(stringResource(R.string.character_memory_page_desc)) },
                                headlineContent = { Text(stringResource(R.string.character_memory_title)) },
                            )
                            item(
                                onClick = { nav.navigate(Screen.CharacterPresence(id)) },
                                leadingContent = { CardGroupIcon(HugeIcons.Brain02) },
                                supportingContent = { Text(stringResource(R.string.character_presence_desc)) },
                                headlineContent = { Text(stringResource(R.string.character_presence_title)) },
                            )
                            item(
                                onClick = { nav.navigate(Screen.CharacterLocalTools(id)) },
                                leadingContent = { CardGroupIcon(HugeIcons.Tools) },
                                supportingContent = { Text(stringResource(R.string.character_local_tools_desc)) },
                                headlineContent = { Text(stringResource(R.string.assistant_page_tab_local_tools)) },
                            )
                        }
                    }
                }
            }
        }
    }
    if (showVoiceSettings && character != null) {
        me.rerere.rikkahub.ui.pages.chat.VoiceCallSettingsSheet(character, settings,
            update = { change -> update(change) }, onDismiss = { showVoiceSettings = false })
    }
    RikkaConfirmDialog(show = deleting && character != null, onDismiss = { deleting = false },
        title = stringResource(R.string.confirm_delete), confirmText = stringResource(R.string.delete),
        dismissText = stringResource(R.string.cancel), onConfirm = {
            deleting = false
            scope.launch {
                try {
                    cleanupCharacterConversations(
                        ownerIds = setOf(owner),
                        clearSessions = { chatService.deleteConversationsOfAssistant(it) },
                        deletePersisted = { conversations.deleteConversationsOfOwner(it) },
                        onComplete = {
                            store.update { it.copy(characters = it.characters.filterNot { c -> c.id == owner },
                                deletedCharacterIds = it.deletedCharacterIds + owner, characterId = it.characterId?.takeUnless { it == owner }) }
                        },
                    )
                    try {
                        PresenceRuntimeStore.clear(context, owner)
                    } catch (error: CancellationException) {
                        throw error
                    } catch (error: Exception) {
                        Log.w("CharacterPresence", "Failed to clear deleted character runtime", error)
                    }
                    nav.popBackStack()
                } catch (e: CancellationException) { throw e }
                catch (e: Exception) { error = e.localizedMessage ?: e.javaClass.simpleName }
            }
        }) { Text(stringResource(R.string.character_delete_explanation)) }
}

@Composable
internal fun CharacterField(label: Int, value: String, update: (String) -> Unit) {
    OutlinedTextField(value = value, onValueChange = update, modifier = Modifier.fillMaxWidth(), label = { Text(stringResource(label)) })
}
