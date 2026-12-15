package me.rerere.rikkahub.ui.pages.home

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import me.rerere.rikkahub.data.datastore.SettingsStore
import me.rerere.rikkahub.data.model.Character
import me.rerere.rikkahub.data.model.Group
import me.rerere.rikkahub.data.repository.ConversationRepository
import me.rerere.rikkahub.data.repository.PulseRepository
import me.rerere.rikkahub.ui.pages.character.CharacterPickerSheet
import me.rerere.rikkahub.ui.pages.group.rememberGroupVM
import org.koin.compose.koinInject
import me.rerere.rikkahub.data.datastore.UiMode
import me.rerere.rikkahub.ui.components.group.rememberModeSwitchAction
import me.rerere.rikkahub.ui.components.group.icon
import me.rerere.rikkahub.ui.components.group.label
import me.rerere.hugeicons.stroke.Tick01
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.compose.collectAsLazyPagingItems
import me.rerere.hugeicons.HugeIcons
import me.rerere.hugeicons.stroke.BubbleChat
import me.rerere.hugeicons.stroke.LookTop
import me.rerere.hugeicons.stroke.MessageAdd01
import me.rerere.hugeicons.stroke.Search01
import me.rerere.hugeicons.stroke.UserSettings01
import me.rerere.rikkahub.R
import me.rerere.rikkahub.Screen
import me.rerere.rikkahub.data.datastore.Settings
import me.rerere.rikkahub.ui.components.ui.UIAvatar
import me.rerere.rikkahub.ui.context.LocalNavController
import me.rerere.rikkahub.ui.context.LocalSettings
import me.rerere.rikkahub.utils.navigateToChatPage
import me.rerere.rikkahub.utils.plus
import org.koin.androidx.compose.koinViewModel

private enum class HomeTab(@StringRes val labelRes: Int, val icon: ImageVector) {
    Conversations(R.string.home_page_tab_conversations, HugeIcons.BubbleChat),
    Assistants(R.string.home_page_tab_assistants, HugeIcons.LookTop),
}

// 内容底部给悬浮工具栏留出的高度，最后一行不会被挡住
private val ToolbarClearance = 96.dp

@Composable
fun HomePage(vm: HomeVM = koinViewModel()) {
    val navController = LocalNavController.current
    val settings = LocalSettings.current
    var tab by rememberSaveable(settings.uiMode) { mutableStateOf(HomeTab.Conversations) }
    var showAssistantPicker by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val store = koinInject<SettingsStore>()
    val conversations = koinInject<ConversationRepository>()
    val pulse = koinInject<PulseRepository>()
    val groups = rememberGroupVM()
    LaunchedEffect(settings.uiMode) { showAssistantPicker = false }
    fun openCharacter(character: Character, fresh: Boolean) { scope.launch {
        val current = store.awaitLoaded().characters.firstOrNull { it.id == character.id } ?: return@launch
        store.update { it.copy(uiMode = UiMode.ROLE, characterId = current.id) }
        val recent = if (fresh) null else conversations.getConversationsOfAssistant(current.id).first().firstOrNull()?.id
        navigateToChatPage(navController, chatId = recent ?: kotlin.uuid.Uuid.random())
    } }
    fun openGroup(group: Group, fresh: Boolean) {
        groups.selectGroup(group.id)
        val recent = group.conversationIds.lastOrNull().takeUnless { fresh }
        if (recent == null) groups.createConversation(group.id) { navigateToChatPage(navController, it) }
        else { groups.selectConversation(group.id, recent); navigateToChatPage(navController, recent) }
    }
    val ownersLabel = when (settings.uiMode) {
        UiMode.ROLE -> R.string.character_settings_title
        UiMode.GROUP -> R.string.group_mode_group
        else -> R.string.home_page_tab_assistants
    }
    val generatingIds by vm.generatingIds.collectAsStateWithLifecycle()
    // 宽屏并排时高亮右侧正在显示的会话
    val selectedId = if (isHomeTwoPane()) navController.currentChat?.id else null

    // 每个 tab 各自记住滚动位置
    val conversationListState = rememberLazyListState()
    val assistantGridState = rememberLazyGridState()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            Column(modifier = Modifier.statusBarsPadding()) {
                HomeSearchBar(
                    settings = settings,
                    onSearch = { navController.navigate(Screen.MessageSearch) },
                    onProfile = { navController.navigate(Screen.Profile) },
                )
                SectionHeader(
                    title = stringResource(if (tab == HomeTab.Assistants) ownersLabel else tab.labelRes),
                    actions = {
                        // 新建、排序、删除助手都在原来的助手管理页
                        if (tab == HomeTab.Assistants) {
                            IconButton(onClick = { navController.navigate(when (settings.uiMode) {
                                UiMode.ROLE -> Screen.CharacterList
                                UiMode.GROUP -> Screen.Groups
                                else -> Screen.Assistant
                            }) }) {
                                Icon(HugeIcons.UserSettings01, stringResource(ownersLabel))
                            }
                        }
                    },
                )
            }
        },
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize()) {
            val contentPadding = innerPadding + PaddingValues(bottom = ToolbarClearance)
            val enterSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
            val exitSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
            AnimatedContent(
                targetState = tab,
                transitionSpec = { fadeIn(enterSpec) togetherWith fadeOut(exitSpec) },
                label = "home_tab",
            ) { current ->
                when (current) {
                    HomeTab.Conversations -> ConversationsTab(
                        conversations = vm.conversations.collectAsLazyPagingItems(),
                        generatingIds = generatingIds,
                        selectedId = selectedId,
                        settings = settings,
                        listState = conversationListState,
                        contentPadding = contentPadding,
                        onClick = { navigateToChatPage(navController, chatId = it.id) },
                        onTogglePinned = vm::togglePinned,
                        onRegenerateTitle = vm::regenerateTitle,
                        onDelete = vm::deleteConversation,
                    )

                    HomeTab.Assistants -> if (settings.uiMode == UiMode.ROLE || settings.uiMode == UiMode.GROUP) {
                        HomeOwnersTab(settings, contentPadding,
                            onCharacter = { openCharacter(it, false) }, onGroup = { openGroup(it, false) })
                    } else AssistantsTab(
                        settings = settings,
                        gridState = assistantGridState,
                        contentPadding = contentPadding,
                        onStartChat = { assistant ->
                            navigateToChatPage(navController, assistantId = assistant.id)
                        },
                        onEdit = { assistant ->
                            navController.navigate(Screen.AssistantDetail(id = assistant.id.toString()))
                        },
                    )
                }
            }

            HomeToolbar(
                selected = tab,
                generatingCount = generatingIds.size,
                showOwners = settings.uiMode != UiMode.PULSE,
                ownersLabel = ownersLabel,
                onSelect = { tab = it },
                // 会话不按助手区分，新建前先选助手；只有一个助手时不用选
                onNewChat = {
                    val only = settings.assistants.singleOrNull().takeIf { settings.uiMode == UiMode.CHAT }
                    if (settings.uiMode == UiMode.PULSE) {
                        scope.launch { navigateToChatPage(navController, pulse.ensurePulseConversation()) }
                    } else if (only != null) {
                        navigateToChatPage(navController, assistantId = only.id)
                    } else {
                        showAssistantPicker = true
                    }
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = innerPadding.calculateBottomPadding() + FloatingToolbarDefaults.ScreenOffset),
            )
        }
    }

    if (showAssistantPicker) {
        when (settings.uiMode) {
            UiMode.ROLE -> CharacterPickerSheet(settings, settings.characterId,
                onSelect = { showAssistantPicker = false; openCharacter(it, true) },
                onDismiss = { showAssistantPicker = false })
            UiMode.GROUP -> androidx.compose.material3.ModalBottomSheet(onDismissRequest = { showAssistantPicker = false }) {
                HomeOwnersTab(settings, PaddingValues(16.dp), onCharacter = {}, onGroup = {
                    showAssistantPicker = false; openGroup(it, true)
                })
            }
            UiMode.PULSE -> Unit
            UiMode.CHAT -> NewChatAssistantSheet(
            settings = settings,
            onSelect = { assistant ->
                showAssistantPicker = false
                navigateToChatPage(navController, assistantId = assistant.id)
            },
            onDismiss = { showAssistantPicker = false },
        )
        }
    }
}

// 顶部的搜索栏：点击进入消息搜索页，右侧头像进入个人页
@Composable
private fun HomeSearchBar(
    settings: Settings,
    onSearch: () -> Unit,
    onProfile: () -> Unit,
) {
    val switchMode = rememberModeSwitchAction()
    var showModes by remember { mutableStateOf(false) }
    val nickname = settings.displaySetting.userNickname.ifBlank { stringResource(R.string.user_default_name) }
    Surface(
        onClick = onSearch,
        shape = SearchBarDefaults.inputFieldShape,
        color = SearchBarDefaults.colors().containerColor,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .height(SearchBarDefaults.InputFieldHeight),
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = HugeIcons.Search01,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.width(16.dp))
            Text(
                text = stringResource(R.string.chat_page_search_chats),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Box {
                UIAvatar(
                    name = nickname,
                    value = settings.displaySetting.userAvatar,
                    onClick = onProfile,
                    onLongClick = { showModes = true },
                    modifier = Modifier.size(36.dp),
                )
                DropdownMenu(expanded = showModes, onDismissRequest = { showModes = false }) {
                    UiMode.entries.forEach { mode ->
                        DropdownMenuItem(
                            text = { Text(stringResource(mode.label())) },
                            leadingIcon = { Icon(mode.icon(), null) },
                            trailingIcon = { if (mode == settings.uiMode) Icon(HugeIcons.Tick01, null) },
                            onClick = { showModes = false; switchMode(mode) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    actions: @Composable () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .padding(start = 16.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLargeEmphasized,
            modifier = Modifier.weight(1f),
        )
        actions()
    }
}

// 悬浮工具栏：只放 tab 图标，选中的图标底下是圆形高亮；新会话 FAB 挨在右边
@Composable
private fun HomeToolbar(
    selected: HomeTab,
    generatingCount: Int,
    onSelect: (HomeTab) -> Unit,
    onNewChat: () -> Unit,
    showOwners: Boolean,
    ownersLabel: Int,
    modifier: Modifier = Modifier,
) {
    HorizontalFloatingToolbar(
        expanded = true,
        modifier = modifier,
        // 默认的 surfaceContainer 在深色模式下和背景几乎分不开，提高一档；
        // 颜色从弱到强：工具栏中性色 → 选中 tab 用 primaryContainer → FAB 用 primary
        colors = FloatingToolbarDefaults.standardFloatingToolbarColors(
            toolbarContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            fabContainerColor = MaterialTheme.colorScheme.primary,
            fabContentColor = MaterialTheme.colorScheme.onPrimary,
        ),
        floatingActionButton = {
            FloatingToolbarDefaults.StandardFloatingActionButton(
                onClick = onNewChat,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ) {
                Icon(HugeIcons.MessageAdd01, stringResource(R.string.history_page_new_conversation))
            }
        },
    ) {
        HomeTab.entries.filter { showOwners || it == HomeTab.Conversations }.forEach { item ->
            IconToggleButton(
                checked = item == selected,
                onCheckedChange = { onSelect(item) },
                shapes = IconButtonDefaults.toggleableShapes(shape = CircleShape, checkedShape = CircleShape),
                colors = IconButtonDefaults.iconToggleButtonColors(
                    checkedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    checkedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
                modifier = Modifier.size(48.dp),
            ) {
                // 有会话正在回复时，会话图标上显示个数，相当于 IM 的未读角标
                BadgedBox(
                    badge = {
                        if (item == HomeTab.Conversations && generatingCount > 0) {
                            Badge { Text(generatingCount.toString()) }
                        }
                    },
                ) {
                    Icon(item.icon, contentDescription = stringResource(if (item == HomeTab.Assistants) ownersLabel else item.labelRes))
                }
            }
        }
    }
}
