package me.rerere.rikkahub.ui.pages.character

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import me.rerere.hugeicons.HugeIcons
import me.rerere.hugeicons.stroke.Add01
import me.rerere.hugeicons.stroke.Brain02
import me.rerere.hugeicons.stroke.Cancel01
import me.rerere.hugeicons.stroke.Delete01
import me.rerere.hugeicons.stroke.Moon02
import me.rerere.hugeicons.stroke.Settings03
import me.rerere.rikkahub.R
import me.rerere.rikkahub.Screen
import me.rerere.rikkahub.data.ai.MemoryConsolidationScheduler
import me.rerere.rikkahub.data.ai.MemoryConsolidationStatus
import me.rerere.rikkahub.data.datastore.SettingsStore
import me.rerere.rikkahub.data.model.Character
import me.rerere.rikkahub.data.repository.MemoryRepository
import me.rerere.rikkahub.data.repository.MemoryWriteResult
import me.rerere.rikkahub.data.repository.memoryId
import me.rerere.rikkahub.ui.components.ai.ExtensionEmptyState
import me.rerere.rikkahub.ui.components.nav.BackButton
import me.rerere.rikkahub.ui.components.ui.CardGroup
import me.rerere.rikkahub.ui.components.ui.CardGroupIcon
import me.rerere.rikkahub.ui.components.ui.PagerTab
import me.rerere.rikkahub.ui.components.ui.PagerTabs
import me.rerere.rikkahub.ui.components.ui.switchItem
import me.rerere.rikkahub.ui.context.LocalNavController
import me.rerere.rikkahub.ui.context.LocalSettings
import me.rerere.rikkahub.ui.pages.assistant.detail.ItemizedMemoryTab
import me.rerere.rikkahub.ui.pages.assistant.detail.MemoryFilesTab
import me.rerere.rikkahub.ui.theme.CustomColors
import me.rerere.ui.components.RikkaConfirmDialog
import org.koin.compose.koinInject
import kotlin.uuid.Uuid

private enum class CharacterMemoryTab(
    override val icon: ImageVector,
    @param:StringRes private val labelRes: Int,
) : PagerTab {
    MEMORY(HugeIcons.Brain02, R.string.assistant_page_tab_memory),
    DREAMING(HugeIcons.Moon02, R.string.memory_dream_title),
    SETTINGS(HugeIcons.Settings03, R.string.settings);

    override val label: String
        @Composable get() = stringResource(labelRes)
}

@Composable
internal fun CharacterMemoryPage(id: String) {
    val settings = LocalSettings.current
    val nav = LocalNavController.current
    val owner = remember(id) { Uuid.parseOrNull(id) }
    val character = settings.characters.firstOrNull { it.id == owner }
    if (character == null) {
        Scaffold(topBar = {
            LargeFlexibleTopAppBar(
                title = { Text(stringResource(R.string.character_deleted)) },
                navigationIcon = { BackButton() },
                colors = CustomColors.topBarColors,
            )
        }) { padding -> Box(Modifier.fillMaxSize().padding(padding)) }
        return
    }

    val store: SettingsStore = koinInject()
    val memory: MemoryRepository = koinInject()
    val consolidation: MemoryConsolidationScheduler = koinInject()
    val scopeKey = character.id.toString()
    val rowFlow = remember(memory, scopeKey) { memory.getRowMemoriesFlow(scopeKey) }
    val fileFlow = remember(memory, scopeKey) { memory.getFilesFlow(scopeKey) }
    val statusFlow = remember(consolidation, scopeKey) { consolidation.statusOf(scopeKey) }
    val rows by rowFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val files by fileFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val status by statusFlow.collectAsStateWithLifecycle(initialValue = MemoryConsolidationStatus())
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState { CharacterMemoryTab.entries.size }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    var selectedIds by remember(scopeKey) { mutableStateOf(emptySet<Int>()) }
    var pendingDeleteIds by remember(scopeKey) { mutableStateOf<Set<Int>?>(null) }
    var error by remember(scopeKey) { mutableStateOf<String?>(null) }
    val missingMessage = stringResource(R.string.memory_file_page_missing)
    val retryMessage = stringResource(R.string.error_title_operation) + " · " +
        stringResource(R.string.assistant_page_memory_dream_retry)

    fun runOperation(block: suspend () -> Unit) {
        scope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = e.localizedMessage ?: e.javaClass.simpleName
            }
        }
    }

    fun updateCharacter(transform: (Character) -> Character) = runOperation {
        store.update { current ->
            current.copy(characters = current.characters.map {
                if (it.id == owner) transform(it).copy(updatedAt = System.currentTimeMillis()) else it
            })
        }
    }

    BackHandler(enabled = selectedIds.isNotEmpty()) { selectedIds = emptySet() }
    LaunchedEffect(rows) {
        selectedIds = selectedIds.intersect(rows.mapTo(mutableSetOf()) { it.id })
    }
    LaunchedEffect(pagerState.currentPage, character.enableMemory) {
        if (!character.enableMemory || pagerState.currentPage != CharacterMemoryTab.MEMORY.ordinal) {
            selectedIds = emptySet()
        }
    }

    Scaffold(
        topBar = {
            if (selectedIds.isNotEmpty() && pagerState.currentPage == CharacterMemoryTab.MEMORY.ordinal) {
                val allIds = rows.mapTo(mutableSetOf()) { it.id }
                TopAppBar(
                    title = { Text(stringResource(R.string.assistant_page_memory_selected_count, selectedIds.size)) },
                    navigationIcon = {
                        IconButton(onClick = { selectedIds = emptySet() }) {
                            Icon(HugeIcons.Cancel01, contentDescription = stringResource(R.string.cancel))
                        }
                    },
                    actions = {
                        TextButton(onClick = { selectedIds = if (selectedIds.containsAll(allIds)) emptySet() else allIds }) {
                            Text(stringResource(if (selectedIds.containsAll(allIds)) {
                                R.string.media_creation_page_deselect_all
                            } else R.string.memory_picker_select_all))
                        }
                        IconButton(onClick = { pendingDeleteIds = selectedIds }) {
                            Icon(HugeIcons.Delete01, contentDescription = stringResource(R.string.delete))
                        }
                    },
                    colors = CustomColors.topBarColors,
                )
            } else {
                LargeFlexibleTopAppBar(
                    title = { Text(stringResource(R.string.character_memory_title)) },
                    navigationIcon = { BackButton() },
                    actions = {
                        if (character.enableMemory && pagerState.currentPage == CharacterMemoryTab.DREAMING.ordinal) {
                            IconButton(onClick = { nav.navigate(Screen.MemoryFile(scopeKey)) }) {
                                Icon(HugeIcons.Add01, contentDescription = stringResource(R.string.add))
                            }
                        }
                    },
                    scrollBehavior = scrollBehavior,
                    colors = CustomColors.topBarColors,
                )
            }
        },
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = CustomColors.topBarColors.containerColor,
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)) {
            PagerTabs(
                pagerState = pagerState,
                tabs = CharacterMemoryTab.entries,
                modifier = Modifier.padding(bottom = 4.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
            )
            HorizontalPager(state = pagerState, modifier = Modifier.fillMaxWidth().weight(1f)) { page ->
                val tab = CharacterMemoryTab.entries[page]
                if (!character.enableMemory && tab != CharacterMemoryTab.SETTINGS) {
                    ExtensionEmptyState(
                        message = stringResource(R.string.assistant_page_tab_memory),
                        description = stringResource(R.string.assistant_page_memory_empty_disabled_hint),
                        buttonText = stringResource(R.string.settings),
                        onAction = { scope.launch { pagerState.animateScrollToPage(CharacterMemoryTab.SETTINGS.ordinal) } },
                        icon = tab.icon,
                    )
                    return@HorizontalPager
                }
                when (tab) {
                    CharacterMemoryTab.MEMORY -> ItemizedMemoryTab(
                        memoryScope = scopeKey,
                        memories = rows,
                        selectedIds = selectedIds,
                        onSelectedIdsChange = { selectedIds = it },
                        onAdd = { content -> runOperation { memory.addRowMemory(scopeKey, content) } },
                        onUpdate = { row -> runOperation { memory.updateRowMemory(scopeKey, row.id, row.content) } },
                        onRequestDelete = { pendingDeleteIds = it },
                    )
                    CharacterMemoryTab.DREAMING -> MemoryFilesTab(
                        memories = files,
                        consolidation = status.takeIf { character.enableMemory },
                        onOrganizeMemory = { consolidation.organize(scopeKey) },
                        onOpenMemory = { nav.navigate(Screen.MemoryFile(scopeKey, it)) },
                        onDeleteMemory = { file -> runOperation {
                            when (val result = memory.deleteFile(scopeKey, file.path, file.version)) {
                                is MemoryWriteResult.Success -> Unit
                                is MemoryWriteResult.Conflict -> error = if (result.current == null) missingMessage else retryMessage
                                is MemoryWriteResult.Rejected -> error = result.reason
                            }
                        } },
                        onOpenSettings = { scope.launch { pagerState.animateScrollToPage(CharacterMemoryTab.SETTINGS.ordinal) } },
                    )
                    CharacterMemoryTab.SETTINGS -> CharacterMemorySettingsTab(
                        character = character,
                        assistantBuckets = (settings.assistants.map { it.memoryId to it.name } +
                            settings.memoryGroups.map { MemoryRepository.scopeOf(it.id) to it.name }).distinctBy { it.first },
                        onUpdate = ::updateCharacter,
                    )
                }
            }
        }
    }

    RikkaConfirmDialog(
        show = pendingDeleteIds != null,
        title = stringResource(R.string.confirm_delete),
        confirmText = stringResource(R.string.confirm),
        dismissText = stringResource(R.string.cancel),
        onConfirm = {
            pendingDeleteIds?.let { ids -> runOperation {
                memory.deleteRowMemories(scopeKey, ids.toList())
                selectedIds = selectedIds - ids
            } }
            pendingDeleteIds = null
        },
        onDismiss = { pendingDeleteIds = null },
    ) {
        Text(stringResource(R.string.assistant_page_memory_delete_selected_confirm, pendingDeleteIds?.size ?: 0))
    }
    error?.let { message ->
        AlertDialog(
            onDismissRequest = { error = null },
            title = { Text(stringResource(R.string.error_title_operation)) },
            text = { Text(message) },
            confirmButton = { TextButton(onClick = { error = null }) { Text(stringResource(R.string.confirm)) } },
        )
    }
}

@Composable
private fun CharacterMemorySettingsTab(
    character: Character,
    assistantBuckets: List<Pair<String, String>>,
    onUpdate: ((Character) -> Character) -> Unit,
) {
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            CardGroup {
                switchItem(
                    checked = character.enableMemory,
                    onCheckedChange = { value -> onUpdate { it.copy(enableMemory = value) } },
                    supportingContent = { Text(stringResource(R.string.assistant_page_memory_desc)) },
                    headlineContent = { Text(stringResource(R.string.assistant_page_memory)) },
                )
                switchItem(
                    checked = character.autoConsolidateMemory,
                    enabled = character.enableMemory,
                    onCheckedChange = { value -> onUpdate { it.copy(autoConsolidateMemory = value) } },
                    supportingContent = { Text(stringResource(R.string.assistant_page_memory_auto_dream_desc)) },
                    headlineContent = { Text(stringResource(R.string.assistant_page_memory_auto_dream)) },
                )
            }
        }
        item {
            CardGroup(title = { Text(stringResource(R.string.character_reference_memory)) }) {
                assistantBuckets.forEach { (bucket, label) ->
                    item(
                        onClick = { onUpdate { current -> current.copy(
                            referencedMemoryScopes = if (bucket in current.referencedMemoryScopes) {
                                current.referencedMemoryScopes - bucket
                            } else current.referencedMemoryScopes + bucket,
                        ) } },
                        leadingContent = { CardGroupIcon(HugeIcons.Brain02) },
                        headlineContent = { Text(label.ifBlank { bucket }) },
                        trailingContent = {
                            Checkbox(checked = bucket in character.referencedMemoryScopes, onCheckedChange = null)
                        },
                    )
                }
            }
        }
    }
}
