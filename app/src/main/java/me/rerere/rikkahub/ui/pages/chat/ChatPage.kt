package me.rerere.rikkahub.ui.pages.chat

import me.rerere.ai.ui.UIMessage
import me.rerere.rikkahub.ui.pages.home.isHomeTwoPane
import me.rerere.rikkahub.ui.pages.home.visibleInImHome

import android.net.Uri
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PermanentNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.adaptive.currentWindowDpSize
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import me.rerere.ui.components.RikkaConfirmDialog
import me.rerere.ui.toast.ToastType
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import me.rerere.ai.provider.Model
import me.rerere.ai.ui.UIMessageAnnotation
import me.rerere.ai.ui.UIMessagePart
import me.rerere.ai.ui.isEmptyInputMessage
import me.rerere.ai.provider.ProviderSetting
import me.rerere.hugeicons.HugeIcons
import me.rerere.hugeicons.stroke.ArrowLeft01
import me.rerere.hugeicons.stroke.Delete01
import me.rerere.hugeicons.stroke.Book02
import me.rerere.hugeicons.stroke.Cancel01
import me.rerere.hugeicons.stroke.LeftToRightListBullet
import me.rerere.hugeicons.stroke.Menu03
import me.rerere.hugeicons.stroke.MessageAdd01
import me.rerere.hugeicons.stroke.MoreVertical
import me.rerere.hugeicons.stroke.Share04
import me.rerere.rikkahub.R
import me.rerere.rikkahub.Screen
import me.rerere.rikkahub.data.datastore.ChatScrollMode
import me.rerere.rikkahub.data.datastore.Settings
import me.rerere.rikkahub.data.datastore.UiMode
import me.rerere.rikkahub.data.datastore.findProvider
import me.rerere.rikkahub.data.datastore.getSelectedASRProvider
import me.rerere.rikkahub.data.ai.mcp.McpManager
import me.rerere.rikkahub.data.files.FilesManager
import me.rerere.rikkahub.data.model.Assistant
import me.rerere.rikkahub.data.model.Conversation
import me.rerere.rikkahub.data.model.Group
import me.rerere.rikkahub.data.model.enabledMembers
import me.rerere.rikkahub.data.model.isGroupChat
import me.rerere.rikkahub.data.model.isPulseChat
import me.rerere.rikkahub.data.model.isCharacterChat
import me.rerere.rikkahub.data.model.isDeletedCharacterChat
import me.rerere.rikkahub.data.model.uiModeForChatPage
import me.rerere.rikkahub.data.model.toInputAssistant
import me.rerere.rikkahub.data.repository.WorkspaceRepository
import me.rerere.rikkahub.service.BackgroundShellStatus
import me.rerere.rikkahub.service.ChatError
import me.rerere.rikkahub.service.SessionActivity
import me.rerere.rikkahub.ui.components.ai.BackgroundTasksSheet
import me.rerere.rikkahub.ui.components.ai.ChatAttachmentPickerActions
import me.rerere.rikkahub.ui.components.ai.ChatInput
import me.rerere.rikkahub.ui.components.ai.LiquidGlassChatHost
import me.rerere.rikkahub.ui.components.ai.LiquidGlassCircuitBreaker
import me.rerere.rikkahub.ui.components.ai.LiquidGlassInputBounds
import me.rerere.rikkahub.ui.components.ai.LiquidGlassRegion
import me.rerere.rikkahub.ui.components.ai.shouldUseNativeLiquidGlass
import me.rerere.rikkahub.ui.components.ai.ChatTopBarCapsule
import me.rerere.rikkahub.ui.components.ai.FilesPicker
import me.rerere.rikkahub.ui.components.ai.SearchMode
import me.rerere.rikkahub.ui.components.ai.completion.WorkspaceCompletionProvider
import me.rerere.rikkahub.ui.components.ai.rememberChatAttachmentPickerActions
import me.rerere.rikkahub.ui.context.LocalNavController
import me.rerere.rikkahub.ui.context.LocalWorkspaceId
import me.rerere.rikkahub.ui.context.LocalToaster
import me.rerere.rikkahub.ui.context.Navigator
import me.rerere.rikkahub.ui.hooks.ChatInputState
import me.rerere.rikkahub.ui.hooks.EditStateContent
import me.rerere.rikkahub.ui.hooks.useEditState
import me.rerere.rikkahub.ui.pages.group.GroupChatContent
import me.rerere.rikkahub.ui.pages.group.GroupChatTopBar
import me.rerere.rikkahub.ui.pages.group.GroupVM
import me.rerere.rikkahub.ui.pages.group.rememberGroupVM
import me.rerere.rikkahub.ui.pages.pulse.rememberPulseWorkspaceSetup
import me.rerere.rikkahub.utils.base64Decode
import me.rerere.rikkahub.utils.navigateToChatPage
import me.rerere.rikkahub.utils.navigateToNewChatPage
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject
import org.koin.core.parameter.parametersOf
import kotlin.uuid.Uuid

@Composable
fun ChatPage(id: Uuid, text: String?, files: List<Uri>, nodeId: Uuid? = null, assistantId: Uuid? = null) {
    val vm: ChatVM = koinViewModel(
        parameters = {
            parametersOf(id.toString(), assistantId?.toString())
        }
    )
    val navController = LocalNavController.current
    val scope = rememberCoroutineScope()

    val setting by vm.settings.collectAsStateWithLifecycle()
    val conversation by vm.conversation.collectAsStateWithLifecycle()
    val conversationLoaded by vm.conversationLoaded.collectAsStateWithLifecycle()
    val loadingJob by vm.conversationJob.collectAsStateWithLifecycle()
    val processingStatus by vm.processingStatus.collectAsStateWithLifecycle()
    val currentChatModel by vm.currentChatModel.collectAsStateWithLifecycle()
    val assistant by vm.assistant.collectAsStateWithLifecycle()
    val errors by vm.errors.collectAsStateWithLifecycle()

    // 新会话发出第一条消息前，跟随抽屉当前选中的文件夹（#2133）
    val drawerVm: ChatDrawerVM = koinViewModel(viewModelStoreOwner = LocalContext.current as ComponentActivity)
    val selectedFolderId by drawerVm.selectedFolderId.collectAsStateWithLifecycle()
    // IM 模式没有抽屉，新会话不归入任何文件夹
    val imMode = navController.isImMode
    LaunchedEffect(selectedFolderId, imMode) {
        vm.updateDraftFolder(if (imMode) null else selectedFolderId)
    }

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val softwareKeyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    // Handle back press when drawer is open
    // IM 模式不显示抽屉：从打开的抽屉进设置再开启 IM 模式时，恢复出的抽屉状态仍是打开的，不能拦截返回
    BackHandler(enabled = !imMode && drawerState.isOpen) {
        scope.launch {
            drawerState.close()
        }
    }

    // Clear input focus so popup transitions cannot reopen the keyboard.
    LaunchedEffect(drawerState.isOpen) {
        if (drawerState.isOpen) {
            focusManager.clearFocus(force = true)
            softwareKeyboardController?.hide()
        }
    }

    val windowAdaptiveInfo = currentWindowDpSize()
    val isBigScreen =
        windowAdaptiveInfo.width > windowAdaptiveInfo.height && windowAdaptiveInfo.width >= 1100.dp

    // 进入大屏（永久抽屉）模式时重置抽屉状态为关闭，
    // 避免从横屏旋转回竖屏后，模态抽屉残留为打开状态且无法关闭（#1304）
    LaunchedEffect(isBigScreen) {
        if (isBigScreen && drawerState.isOpen) {
            drawerState.close()
        }
    }

    val startVoiceMode = rememberVoiceModeStarter(vm, setting)

    val inputState = vm.inputState
    var pendingFiles by remember(files) { mutableStateOf(files) }

    // 处理传入的 files 和 text 参数，和草稿的先后由 VM 决定
    LaunchedEffect(files, text, conversationLoaded, setting.init) {
        if (conversationLoaded && !setting.init && !conversation.isGroupChat()) {
            vm.applyIncomingContent(files, text?.base64Decode())
        }
    }

    val chatListState = rememberLazyListState()
    LaunchedEffect(nodeId, conversation.messageNodes.size) {
        if (!vm.chatListInitialized && conversation.messageNodes.isNotEmpty()) {
            if (nodeId != null) {
                val index = conversation.messageNodes.indexOfFirst { it.id == nodeId }
                if (index >= 0) {
                    chatListState.scrollToItem(index)
                }
            } else {
                chatListState.requestScrollToItem(conversation.currentMessages.size + 5)
            }
            vm.chatListInitialized = true
        }
    }

    // 模式跟随会话身份；不监听 uiMode，避免旧会话覆盖用户刚发起的模式切换。
    val roleMode = conversation.isCharacterChat(setting)
    val workConversation = conversation.visibleInImHome(setting)
    // History/search can open non-work conversations even though the IM home itself filters them.
    LaunchedEffect(conversation.id, conversationLoaded, setting.init, imMode, workConversation) {
        if (conversationLoaded && !setting.init && imMode && !workConversation) {
            navController.currentChat?.takeIf { it.id == conversation.id.toString() }
                ?.let(navController::clearAndNavigate)
        }
    }
    LaunchedEffect(conversation.id, conversation.isGroupChat(), roleMode, conversationLoaded) {
        if (!conversationLoaded || setting.init) return@LaunchedEffect
        val target = conversation.uiModeForChatPage(setting)
        if (setting.uiMode != target || (roleMode && !conversation.isDeletedCharacterChat(setting) && setting.characterId != conversation.assistantId)) {
            vm.updateSettings { current ->
                current.copy(uiMode = target, characterId = if (roleMode && !conversation.isDeletedCharacterChat(current)) conversation.assistantId else current.characterId)
            }
        }
    }

    if (conversation.isGroupChat()) {
        GroupChatHost(
            conversation = conversation,
            settings = setting,
            drawerState = drawerState,
            bigScreen = isBigScreen,
            chatVm = vm,
            initialFiles = if (conversationLoaded && !setting.init) pendingFiles else emptyList(),
            onInitialFilesConsumed = { pendingFiles = emptyList() },
        )
        return
    }

    VoiceCallHost(vm, setting, assistant) {
    when {
        // IM 模式下聊天页是从 Home 推进来的二级页面，不带抽屉；宽屏时它在首页右侧，不需要返回按钮
        imMode -> {
            ChatPageContent(
                onStartVoiceMode = startVoiceMode,
                initialFiles = vm.incomingFiles,
                onInitialFilesConsumed = vm::consumeIncomingFiles,
                inputState = inputState,
                loadingJob = loadingJob,
                processingStatus = processingStatus,
                setting = setting,
                conversation = conversation,
                drawerState = drawerState,
                navController = navController,
                vm = vm,
                chatListState = chatListState,
                assistant = assistant,
                currentChatModel = currentChatModel,
                bigScreen = isHomeTwoPane(),
                imMode = true,
                errors = errors,
                onDismissError = { vm.dismissError(it) },
                onClearAllErrors = { vm.clearAllErrors() },
            )
        }

        isBigScreen -> {
            PermanentNavigationDrawer(
                drawerContent = {
                    ChatDrawerContent(
                        navController = navController,
                        current = conversation,
                        vm = vm,
                        settings = setting
                    )
                }
            ) {
                ChatPageContent(
                    onStartVoiceMode = startVoiceMode,
                    initialFiles = vm.incomingFiles,
                    onInitialFilesConsumed = vm::consumeIncomingFiles,
                    inputState = inputState,
                    loadingJob = loadingJob,
                    processingStatus = processingStatus,
                    setting = setting,
                    conversation = conversation,
                    drawerState = drawerState,
                    navController = navController,
                    vm = vm,
                    chatListState = chatListState,
                    assistant = assistant,
                    currentChatModel = currentChatModel,
                    bigScreen = true,
                    errors = errors,
                    onDismissError = { vm.dismissError(it) },
                    onClearAllErrors = { vm.clearAllErrors() },
                )
            }
        }

        else -> {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ChatDrawerContent(
                        navController = navController,
                        current = conversation,
                        vm = vm,
                        settings = setting
                    )
                }
            ) {
                ChatPageContent(
                    onStartVoiceMode = startVoiceMode,
                    initialFiles = vm.incomingFiles,
                    onInitialFilesConsumed = vm::consumeIncomingFiles,
                    inputState = inputState,
                    loadingJob = loadingJob,
                    processingStatus = processingStatus,
                    setting = setting,
                    conversation = conversation,
                    drawerState = drawerState,
                    navController = navController,
                    vm = vm,
                    chatListState = chatListState,
                    assistant = assistant,
                    currentChatModel = currentChatModel,
                    bigScreen = false,
                    errors = errors,
                    onDismissError = { vm.dismissError(it) },
                    onClearAllErrors = { vm.clearAllErrors() },
                )
            }
            BackHandler(drawerState.isOpen) {
                scope.launch { drawerState.close() }
            }
        }
    }
    }
}

@Composable
private fun GroupChatHost(
    conversation: Conversation,
    settings: Settings,
    drawerState: DrawerState,
    bigScreen: Boolean,
    chatVm: ChatVM,
    initialFiles: List<Uri>,
    onInitialFilesConsumed: () -> Unit,
) {
    val groupVm: GroupVM = rememberGroupVM()
    val group = settings.groups.firstOrNull { conversation.id in it.conversationIds }
    val groupAssistant = remember(group) { group?.toInputAssistant() ?: Assistant() }
    val groupConversation by groupVm.conversation.collectAsStateWithLifecycle()
    val conversationJob by groupVm.conversationJob.collectAsStateWithLifecycle()
    val messageQueue by groupVm.messageQueue.collectAsStateWithLifecycle()
    val contextUsage by groupVm.contextUsage.collectAsStateWithLifecycle()
    val activeConversation = groupConversation ?: conversation
    val navController = LocalNavController.current
    val workspaceRepository: WorkspaceRepository = koinInject()
    val mcpManager: McpManager = koinInject()
    val hazeState = rememberHazeState()
    val scope = rememberCoroutineScope()

    var showFilesSheet by remember { mutableStateOf(false) }
    var showCompressDialog by remember { mutableStateOf(false) }
    var blocked by remember { mutableStateOf(false) }
    var pendingQuote by remember { mutableStateOf<UIMessageAnnotation.GroupQuote?>(null) }
    var inputPanelBounds by remember { mutableStateOf<LiquidGlassInputBounds?>(null) }
    var inputHeightPx by remember { mutableStateOf(0) }
    var topBarHeightPx by remember { mutableIntStateOf(0) }
    var groupTopStart by remember { mutableStateOf<LiquidGlassInputBounds?>(null) }
    var groupTopEnd by remember { mutableStateOf<LiquidGlassInputBounds?>(null) }
    var groupTopStartAlpha by remember { mutableFloatStateOf(0f) }
    var groupTopEndAlpha by remember { mutableFloatStateOf(0f) }
    val groupListState = rememberLazyListState()
    val groupScrollAnchor = remember(activeConversation.id, settings.displaySetting.chatScrollMode) {
        ChatScrollAnchorState(followReply = settings.displaySetting.chatScrollMode == ChatScrollMode.FOLLOW_REPLY)
    }
    val density = LocalDensity.current

    LaunchedEffect(group?.id, conversation.id) {
        group?.let {
            groupVm.selectGroup(it.id)
            groupVm.selectConversation(it.id, conversation.id)
        }
    }

    val completionProviders = remember(group?.workspaceId, activeConversation.workspaceCwd, workspaceRepository) {
        group?.workspaceId?.let { workspaceId ->
            listOf(
                WorkspaceCompletionProvider(
                    workspaceId = workspaceId.toString(),
                    repository = workspaceRepository,
                    currentCwd = activeConversation.workspaceCwd,
                )
            )
        }.orEmpty()
    }
    val attachmentPickerActions = rememberChatAttachmentPickerActions(
        inputState = groupVm.inputState,
        setting = settings,
        onAttachmentAdded = { showFilesSheet = false },
        workspaceId = group?.workspaceId?.toString(),
        provider = null, model = null,
        onBindWorkspace = { group?.let { navController.navigate(Screen.GroupConfig(it.id.toString())) } },
        initialUris = initialFiles, onInitialUrisConsumed = onInitialFilesConsumed,
    )

    val liquidUnavailable by LiquidGlassCircuitBreaker.unavailable.collectAsStateWithLifecycle()
    val useLiquidHost = shouldUseNativeLiquidGlass(
        apiLevel = Build.VERSION.SDK_INT,
        setting = settings.displaySetting,
        unavailable = liquidUnavailable,
    )

    val inputContent: @Composable (Boolean) -> Unit = { drawLiquidGlass ->
        ChatInput(
            state = groupVm.inputState,
            loading = conversationJob != null,
            settings = settings,
            assistant = groupAssistant,
            chatModel = null,
            groupMode = true,
            reasoningAvailable = group != null,
            hazeState = hazeState,
            completionProviders = completionProviders,
            onUpdateChatModel = {},
            onUpdateAssistant = { updated ->
                group?.let { current ->
                    groupVm.updateGroup(current.id) {
                        it.copy(
                            reasoningLevel = updated.reasoningLevel,
                            toolApprovalMode = updated.toolApprovalMode,
                        )
                    }
                }
            },
            onMoreClick = { showFilesSheet = true },
            onCancelClick = { groupVm.stopGeneration() },
            onSendClick = {
                val parts = groupVm.inputState.getContents()
                if (parts.isEmptyInputMessage()) return@ChatInput
                if (groupVm.inputState.isEditing()) {
                    groupVm.inputState.editingMessage?.let { groupVm.editMessage(parts, it) }
                } else {
                    if (group == null || group.enabledMembers(settings).isEmpty()) {
                        blocked = true
                        return@ChatInput
                    }
                    groupScrollAnchor.anchorNextUserMessage(activeConversation.messageNodes)
                    groupVm.sendMessage(group.id, parts, quote = pendingQuote)
                    pendingQuote = null
                }
                groupVm.inputState.clearInput()
            },
            onLongSendClick = {
                val parts = groupVm.inputState.getContents()
                if (parts.isEmptyInputMessage()) return@ChatInput
                if (groupVm.inputState.isEditing()) {
                    groupVm.inputState.editingMessage?.let { groupVm.editMessage(parts, it) }
                } else {
                    if (group == null || group.enabledMembers(settings).isEmpty()) {
                        blocked = true
                        return@ChatInput
                    }
                    groupScrollAnchor.anchorNextUserMessage(activeConversation.messageNodes)
                    groupVm.sendMessage(group.id, parts, answer = false, quote = pendingQuote)
                    pendingQuote = null
                }
                groupVm.inputState.clearInput()
            },
            messageQueue = messageQueue,
            onRemoveQueuedMessage = { groupVm.removeQueuedMessage(it) },
            onBeginEditQueuedMessage = { groupVm.beginEditQueuedMessage(it) },
            onFinishEditQueuedMessage = { id, parts -> groupVm.finishEditQueuedMessage(id, parts) },
            onResumeInbox = { groupVm.resumeInbox() },
            forceLiquidGlass = drawLiquidGlass,
            onInputHeightChanged = { height -> inputHeightPx = height },
            onInputPanelBoundsChanged = if (drawLiquidGlass) { { x, y, size ->
                inputPanelBounds = LiquidGlassInputBounds(x, y, size.width, size.height)
            } } else null,
        )
    }

    val groupPage: @Composable () -> Unit = {
        CompositionLocalProvider(LocalWorkspaceId provides group?.workspaceId?.toString()) {
            Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
                if (useLiquidHost) {
                    LiquidGlassChatHost(
                        sourceContent = {
                            GroupChatContent(
                                drawerState = drawerState,
                                bigScreen = bigScreen,
                                settings = settings,
                                hazeState = hazeState,
                                useLiquidHost = true,
                                inputHeightPx = inputHeightPx,
                                onDrawInput = {},
                                blocked = blocked,
                                onBlockedChange = { blocked = it },
                                vm = groupVm,
                                scrollAnchor = groupScrollAnchor,
                                onQuote = { pendingQuote = it },
                                onMention = { groupVm.inputState.appendText("@$it ") },
                                listState = groupListState,
                                onToggleFavorite = if (activeConversation.id == conversation.id) chatVm::toggleMessageFavorite else null,
                                topBar = { Spacer(Modifier.height(with(density) { topBarHeightPx.toDp() })) },
                            )
                        },
                        inputContent = {
                            Box(Modifier.fillMaxSize()) {
                                Column(Modifier.align(Alignment.TopCenter).onSizeChanged { topBarHeightPx = it.height }) {
                                    GroupChatTopBar(
                                        drawerState = drawerState, bigScreen = bigScreen, settings = settings,
                                        hazeState = hazeState, showBackground = groupListState.canScrollBackward,
                                        vm = groupVm, forceLiquidGlass = true,
                                        onTopStartGlassChanged = { bounds, alpha ->
                                            groupTopStart = bounds
                                            groupTopStartAlpha = alpha
                                        },
                                        onTopEndGlassChanged = { bounds, alpha ->
                                            groupTopEnd = bounds
                                            groupTopEndAlpha = alpha
                                        },
                                    )
                                }
                                Box(Modifier.align(Alignment.BottomCenter)) { inputContent(true) }
                            }
                        },
                        regions = buildList {
                            inputPanelBounds?.let {
                                add(LiquidGlassRegion(
                                    key = "input",
                                    bounds = it,
                                    cornerRadiusPx = with(density) { 28.dp.toPx() },
                                    tintColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                ))
                            }
                            if (groupTopStartAlpha > 0.01f) groupTopStart?.let {
                                add(LiquidGlassRegion("groupTopStart", it, it.height / 2f,
                                    MaterialTheme.colorScheme.surfaceContainerLow, groupTopStartAlpha,
                                    refractionScale = 0.60f, tintAlpha = 0.16f, blurRadiusDp = 2f))
                            }
                            if (groupTopEndAlpha > 0.01f) groupTopEnd?.let {
                                add(LiquidGlassRegion("groupTopEnd", it, it.height / 2f,
                                    MaterialTheme.colorScheme.surfaceContainerLow, groupTopEndAlpha,
                                    refractionScale = 0.60f, tintAlpha = 0.16f, blurRadiusDp = 2f))
                            }
                        },
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    GroupChatContent(
                        drawerState = drawerState,
                        bigScreen = bigScreen,
                        settings = settings,
                        hazeState = hazeState,
                        useLiquidHost = false,
                        inputHeightPx = 0,
                        onDrawInput = { inputContent(false) },
                        blocked = blocked,
                        onBlockedChange = { blocked = it },
                        vm = groupVm,
                        scrollAnchor = groupScrollAnchor,
                        onQuote = { pendingQuote = it },
                        onMention = { groupVm.inputState.appendText("@$it ") },
                        listState = groupListState,
                        onToggleFavorite = if (activeConversation.id == conversation.id) chatVm::toggleMessageFavorite else null,
                    )
                }

                if (showFilesSheet && group != null) {
                    GroupChatFilesPickerSheet(
                        conversation = activeConversation,
                        group = group,
                        assistant = groupAssistant,
                        settings = settings,
                        groupVm = groupVm,
                        mcpManager = mcpManager,
                        contextUsage = contextUsage,
                        inputState = groupVm.inputState,
                        attachmentPickerActions = attachmentPickerActions,
                        showCompressDialog = showCompressDialog,
                        onShowCompressDialogChange = { showCompressDialog = it },
                        onDismiss = {
                            showCompressDialog = false
                            showFilesSheet = false
                        },
                    )
                }
            }
        }
    }
    if (bigScreen) {
        androidx.compose.material3.PermanentNavigationDrawer(
            drawerContent = {
                ChatDrawerContent(
                    navController = navController,
                    current = conversation,
                    vm = chatVm,
                    settings = settings,
                )
            },
        ) {
            groupPage()
        }
    } else {
        androidx.compose.material3.ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
                ChatDrawerContent(
                    navController = navController,
                    current = conversation,
                    vm = chatVm,
                    settings = settings,
                )
            },
        ) {
            groupPage()
        }
        BackHandler(drawerState.isOpen) {
            scope.launch { drawerState.close() }
        }
    }
}

@Composable
private fun GroupChatFilesPickerSheet(
    conversation: Conversation,
    group: Group,
    assistant: Assistant,
    settings: Settings,
    groupVm: GroupVM,
    mcpManager: McpManager,
    contextUsage: me.rerere.rikkahub.data.model.ContextUsage?,
    inputState: ChatInputState,
    attachmentPickerActions: ChatAttachmentPickerActions,
    showCompressDialog: Boolean,
    onShowCompressDialogChange: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    ModalBottomSheet(
        sheetState = sheetState,
        onDismissRequest = onDismiss,
    ) {
        FilesPicker(
            conversation = conversation,
            state = inputState,
            assistant = assistant,
            chatModel = null,
            mcpManager = mcpManager,
            onCompressContext = { prompt, keep ->
                groupVm.handleCompressContext(prompt, 2000, keep)
            },
            onGroupCompressContext = { prompt, target, keep ->
                groupVm.handleCompressContext(prompt, target, keep)
            },
            onUpdateAssistant = {},
            onUpdateWorkspaceCwd = {},
            onUpdateSearchMode = { mode ->
                groupVm.updateGroup(group.id) { it.copy(enableWebSearch = mode != SearchMode.OFF) }
            },
            onUpdateSearchService = groupVm::updateSearchService,
            showCompressDialog = showCompressDialog,
            onShowCompressDialogChange = onShowCompressDialogChange,
            onDismiss = onDismiss,
            onTakePic = attachmentPickerActions.onTakePicture,
            onPickImage = attachmentPickerActions.onPickImage,
            onPickVideo = attachmentPickerActions.onPickVideo,
            onPickAudio = attachmentPickerActions.onPickAudio,
            onPickFile = attachmentPickerActions.onPickFile,
            onSketch = attachmentPickerActions.onSketch,
            groupContextUsage = contextUsage,
            groupCompressKeepRecent = settings.lastCompressKeepRecentMessages,
            groupMode = true,
            groupWorkspaceId = group.workspaceId,
            onUpdateGroupWorkspace = { workspaceId ->
                groupVm.updateGroup(group.id) { it.copy(workspaceId = workspaceId) }
            },
            onUpdateGroupCwd = { cwd ->
                groupVm.updateWorkspaceCwd(group.id, conversation.id, cwd)
            },
            groupMcpServerIds = group.mcpServers,
            onUpdateGroupMcpServers = { ids ->
                groupVm.updateGroup(group.id) { it.copy(mcpServers = ids) }
            },
            groupModeInjectionIds = group.modeInjectionIds,
            onUpdateGroupModeInjectionIds = { ids ->
                groupVm.updateGroup(group.id) { it.copy(modeInjectionIds = ids) }
            },
            groupEnabledSkills = group.enabledSkills,
            onUpdateGroupEnabledSkills = { skills ->
                groupVm.updateGroup(group.id) { it.copy(enabledSkills = skills) }
            },
        )
    }
}

@Composable
private fun ChatPageContent(
    onStartVoiceMode: () -> Unit,
    initialFiles: List<Uri>,
    onInitialFilesConsumed: () -> Unit,
    inputState: ChatInputState,
    loadingJob: Job?,
    processingStatus: String? = null,
    setting: Settings,
    bigScreen: Boolean,
    imMode: Boolean = false,
    conversation: Conversation,
    drawerState: DrawerState,
    navController: Navigator,
    vm: ChatVM,
    chatListState: LazyListState,
    assistant: Assistant,
    currentChatModel: Model?,
    errors: List<ChatError>,
    onDismissError: (Uuid) -> Unit,
    onClearAllErrors: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val toaster = LocalToaster.current
    val workspaceRepository: WorkspaceRepository = koinInject()
    val roleMode = conversation.isCharacterChat(setting)
    val deletedRole = conversation.isDeletedCharacterChat(setting)
    val pulseWorkspaceSetup = if (conversation.isPulseChat()) rememberPulseWorkspaceSetup(setting.pulse) else null
    val sessionActivity by vm.sessionActivity.collectAsStateWithLifecycle()
    val tavernHost = rememberTavernHost(vm, conversation, setting, assistant)
    val frontendMode by (tavernHost?.frontend ?: remember { kotlinx.coroutines.flow.MutableStateFlow(false) }).collectAsStateWithLifecycle()


    var previewMode by rememberSaveable { mutableStateOf(false) }
    val selectionState = rememberChatSelectionState()
    var showDeleteConfirm by remember { mutableStateOf(false) }
    val hazeState = rememberHazeState()
    var showFilesSheet by remember { mutableStateOf(false) }
    val attachmentPickerActions = rememberChatAttachmentPickerActions(
        inputState = inputState,
        setting = setting,
        onAttachmentAdded = { showFilesSheet = false },
        workspaceId = assistant.workspaceId?.toString(),
        provider = currentChatModel?.findProvider(setting.providers), model = currentChatModel,
        onBindWorkspace = {
            navController.navigate(when {
                conversation.isPulseChat() -> Screen.PulseSettings()
                roleMode -> Screen.CharacterDetail(assistant.id.toString())
                else -> Screen.AssistantBasic(assistant.id.toString())
            })
        },
        initialUris = if (deletedRole) emptyList() else initialFiles, onInitialUrisConsumed = onInitialFilesConsumed,
    )
    val completionProviders = remember(assistant.workspaceId, conversation.workspaceCwd, workspaceRepository) {
        assistant.workspaceId?.let { workspaceId ->
            listOf(
                WorkspaceCompletionProvider(
                    workspaceId = workspaceId.toString(),
                    repository = workspaceRepository,
                    currentCwd = conversation.workspaceCwd,
                )
            )
        }.orEmpty()
    }

    pulseWorkspaceSetup?.overlays?.invoke()
    if (!conversation.isPulseChat()) TTSAutoPlay(vm = vm, setting = setting, conversation = conversation)

    // 群聊禁用概览手势；普通聊天和脉搏保留各自的顶栏操作。
    val previewListState = rememberLazyListState()
    val chatScrollAnchor = remember(conversation.id, setting.displaySetting.chatScrollMode) {
        ChatScrollAnchorState(followReply = setting.displaySetting.chatScrollMode == ChatScrollMode.FOLLOW_REPLY)
    }
    val listScrolledUnderTopBar by remember(chatListState, previewListState) {
        derivedStateOf {
            if (previewMode) previewListState.canScrollBackward else chatListState.canScrollBackward
        }
    }
    BackHandler(previewMode) { previewMode = false }

    val liquidUnavailable by LiquidGlassCircuitBreaker.unavailable.collectAsStateWithLifecycle()
    val useLiquidHost = shouldUseNativeLiquidGlass(
        apiLevel = Build.VERSION.SDK_INT,
        setting = setting.displaySetting,
        unavailable = liquidUnavailable,
    )
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    var inputPanelBounds by remember { mutableStateOf<LiquidGlassInputBounds?>(null) }
    var inputHeightPx by remember { mutableStateOf(0) }
    var topStartBounds by remember { mutableStateOf<LiquidGlassInputBounds?>(null) }
    var topEndBounds by remember { mutableStateOf<LiquidGlassInputBounds?>(null) }
    var topStartAlpha by remember { mutableFloatStateOf(0f) }
    var topEndAlpha by remember { mutableFloatStateOf(0f) }
    var topBarHeightPx by remember { mutableIntStateOf(0) }
    val backgroundTasks by vm.backgroundTasks.collectAsStateWithLifecycle()
    var showBackgroundTasks by remember { mutableStateOf(false) }

    LaunchedEffect(bigScreen) {
        if (bigScreen) {
            topStartBounds = null
            topStartAlpha = 0f
        }
    }

    val baseInputContent: @Composable (Boolean) -> Unit = { drawLiquidGlass ->
        val messageQueue by vm.messageQueue.collectAsStateWithLifecycle()
        val voiceState by vm.voiceSession.state.collectAsStateWithLifecycle()
        if (deletedRole) {
            Surface(Modifier.fillMaxWidth().onSizeChanged { inputHeightPx = it.height }) {
                Text(stringResource(R.string.character_deleted), Modifier.padding(16.dp))
            }
        } else ChatInput(
            onStartVoiceMode = onStartVoiceMode,
            voiceState = voiceState,
            onStopVoiceMode = vm.voiceSession::stop,
            state = inputState,
            messageQueue = messageQueue,
            onRemoveQueuedMessage = vm::removeQueuedMessage,
            onBeginEditQueuedMessage = vm::beginEditQueuedMessage,
            onFinishEditQueuedMessage = vm::finishEditQueuedMessage,
            onResumeInbox = vm::resumeInbox,
            runningBackgroundTasks = backgroundTasks.count { it.status == BackgroundShellStatus.RUNNING },
            onShowBackgroundTasks = { showBackgroundTasks = true },
            loading = loadingJob != null,
            settings = setting,
            assistant = assistant,
            chatModel = currentChatModel,
            pulseMode = conversation.isPulseChat(),
            hazeState = hazeState,
            completionProviders = completionProviders,
            onCancelClick = {
                vm.stopGeneration()
            },
            onSendClick = {
                if (currentChatModel == null) {
                    toaster.show("请先选择模型", type = ToastType.Error)
                    return@ChatInput
                }
                if (inputState.isEditing()) {
                    vm.handleMessageEdit(
                        parts = inputState.getContents(),
                        messageId = inputState.editingMessage!!,
                    )
                } else {
                    val contents = inputState.getContents()
                    if (tavernHost != null) {
                        inputState.clearInput()
                        scope.launch {
                            if (!executeTavernInput(tavernHost, contents)) {
                                chatScrollAnchor.anchorNextUserMessage(conversation.messageNodes)
                                vm.handleMessageSend(contents.map { if (it is UIMessagePart.Text && it.text.startsWith("//")) it.copy(text = it.text.drop(1)) else it })
                            }
                        }
                    } else {
                        chatScrollAnchor.anchorNextUserMessage(conversation.messageNodes)
                        vm.handleMessageSend(contents)
                    }
                }
                inputState.clearInput()
            },
            onLongSendClick = {
                if (inputState.isEditing()) {
                    vm.handleMessageEdit(
                        parts = inputState.getContents(),
                        messageId = inputState.editingMessage!!,
                    )
                } else {
                    chatScrollAnchor.anchorNextUserMessage(conversation.messageNodes)
                    vm.handleMessageSend(content = inputState.getContents(), answer = false)
                }
                inputState.clearInput()
            },
            onUpdateChatModel = vm::setChatModel,
            onUpdateAssistant = vm::updateAssistant,
            forceLiquidGlass = drawLiquidGlass,
            onInputHeightChanged = { height ->
                if (tavernHost == null && inputHeightPx != height) inputHeightPx = height
            },
            onInputPanelBoundsChanged = if (drawLiquidGlass) { { x, y, size ->
                val bounds = LiquidGlassInputBounds(x, y, size.width, size.height)
                if (inputPanelBounds != bounds) inputPanelBounds = bounds
            } } else null,
            onMoreClick = {
                showFilesSheet = true
            },
        )
    }

    val inputContent: @Composable (Boolean) -> Unit = { glass ->
        if (tavernHost != null) {
            Column(Modifier.fillMaxWidth().onSizeChanged { inputHeightPx = it.height }) {
                TavernControls(tavernHost, vm, assistant)
                baseInputContent(glass)
            }
        } else baseInputContent(glass)
    }

    val topBar: @Composable () -> Unit = {
                Column {
                TopBar(
                    settings = setting,
                    assistant = assistant,
                    chatModel = currentChatModel,
                    conversation = conversation,
                    bigScreen = bigScreen,
                    drawerState = drawerState,
                    onBack = if (imMode && !bigScreen) navController::popBackStack else null,
                    hazeState = hazeState,
                    showCapsuleBackground = listScrolledUnderTopBar,
                    forceLiquidGlass = useLiquidHost,
                    previewMode = previewMode,
                    onTogglePreview = { previewMode = !previewMode },
                    onTopStartGlassChanged = { bounds, alpha ->
                        if (topStartBounds != bounds) topStartBounds = bounds
                        if (topStartAlpha != alpha) topStartAlpha = alpha
                    },
                    onTopEndGlassChanged = { bounds, alpha ->
                        if (topEndBounds != bounds) topEndBounds = bounds
                        if (topEndAlpha != alpha) topEndAlpha = alpha
                    },
                    onNewChat = { navigateToNewChatPage(navController, setting) },
                    onShowOverview = {
                        selectionState.selecting = false
                        previewMode = true
                    },
                    onExport = {
                        // 跟消息上的分享一样进入多选，默认全选，用户可以再挑
                        previewMode = false
                        selectionState.start(conversation.messageNodes.map { it.id })
                    },
                    onDelete = {
                        showDeleteConfirm = true
                    },
                    onUpdateTitle = {
                        vm.updateTitle(it)
                    }
                )
                if (conversation.isPulseChat()) {
                    me.rerere.rikkahub.ui.pages.pulse.PulseStatusRow(setting.pulse, compact = true) {
                        navController.navigate(Screen.PulseSettings(1))
                    }
                }
                }
    }
    val body: @Composable () -> Unit = {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AssistantBackground(assistant = assistant, modifier = Modifier.hazeSource(hazeState))
        Scaffold(
            topBar = {
                if (useLiquidHost) {
                    // Reserve space without putting interactive controls into the sampled background.
                    Spacer(Modifier.height(with(density) { topBarHeightPx.toDp() }))
                } else topBar()
            },
            bottomBar = {
                if (!useLiquidHost) inputContent(false)
            },
            containerColor = Color.Transparent,
        ) { innerPadding ->
            val showFrontend = frontendMode && tavernHost != null && !previewMode && !selectionState.selecting &&
                errors.isEmpty() && conversation.currentMessages.none { message -> message.parts.any { it is UIMessagePart.Tool } }
            if (showFrontend) {
                WebChatSurface(conversation, innerPadding) { tavernHost?.frontend?.value = false }
            } else CompositionLocalProvider(LocalTavernConversation provides tavernHost?.chatKey) { ChatList(
                innerPadding = if (useLiquidHost) PaddingValues(
                    start = innerPadding.calculateStartPadding(layoutDirection),
                    top = innerPadding.calculateTopPadding(),
                    end = innerPadding.calculateEndPadding(layoutDirection),
                    bottom = maxOf(innerPadding.calculateBottomPadding(), with(density) { inputHeightPx.toDp() }),
                ) else innerPadding,
                conversation = conversation,
                state = chatListState,
                previewListState = previewListState,
                selectionState = selectionState,
                scrollAnchor = chatScrollAnchor,
                loading = loadingJob != null,
                compressing = sessionActivity == SessionActivity.Compressing,
                processingStatus = processingStatus,
                previewMode = previewMode,
                onPreviewModeChange = { previewMode = it },
                settings = setting,
                hazeState = hazeState,
                errors = errors,
                onDismissError = onDismissError,
                onClearAllErrors = onClearAllErrors,
                pulseHeader = pulseWorkspaceSetup?.header,
                onRegenerate = {
                    chatScrollAnchor.anchorTurnOf(conversation.messageNodes, it.id)
                    vm.regenerateAtMessage(it)
                },
                onEdit = {
                    inputState.editingMessage = it.id
                    inputState.setContents(it.parts)
                },
                onForkMessage = {
                    scope.launch {
                        val fork = vm.forkMessage(message = it)
                        navigateToChatPage(navController, chatId = fork.id)
                    }
                },
                onDelete = {
                    if (loadingJob != null) {
                        vm.showDeleteBlockedWhileGeneratingError()
                    } else {
                        vm.deleteMessage(it)
                    }
                },
                onUpdateMessage = { newNode ->
                    vm.selectMessageNode(newNode.id, newNode.selectIndex)
                },
                onClickSuggestion = { suggestion ->
                    inputState.exitEditing()
                    inputState.setMessageText(suggestion)
                },
                onTranslate = { message, locale ->
                    vm.translateMessage(message, locale)
                },
                onClearTranslation = { message ->
                    vm.clearTranslationField(message.id)
                },
                onJumpToMessage = { index ->
                    previewMode = false
                    scope.launch {
                        chatListState.requestScrollToItem(index)
                    }
                },
                onToolApproval = { toolCallId, approved, reason ->
                    vm.handleToolApproval(toolCallId, approved, reason)
                },
                onToolAnswer = { toolCallId, answer ->
                    vm.handleToolAnswer(toolCallId, answer)
                },
                onToggleFavorite = { node ->
                    vm.toggleMessageFavorite(node)
                },
                onConversationSystemPromptChange = { newPrompt ->
                    vm.updateConversationSystemPrompt(newPrompt)
                },
            ) }
        }

        }
    }
    // The assistant is already resolved from the conversation snapshot (or live Pulse config).
    CompositionLocalProvider(LocalWorkspaceId provides assistant.workspaceId?.toString()) {
        Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
            if (useLiquidHost) {
                val regions = buildList {
                    inputPanelBounds?.let {
                        add(
                            LiquidGlassRegion(
                                key = "input",
                                bounds = it,
                                cornerRadiusPx = with(density) { 28.dp.toPx() },
                                tintColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            )
                        )
                    }
                    if (topStartAlpha > 0.01f) topStartBounds?.let {
                        add(LiquidGlassRegion("topStart", it, it.height / 2f, MaterialTheme.colorScheme.surfaceContainerLow, topStartAlpha,
                            refractionScale = 0.60f, tintAlpha = 0.16f, blurRadiusDp = 2f))
                    }
                    if (topEndAlpha > 0.01f) topEndBounds?.let {
                        add(LiquidGlassRegion("topEnd", it, it.height / 2f, MaterialTheme.colorScheme.surfaceContainerLow, topEndAlpha,
                            refractionScale = 0.60f, tintAlpha = 0.16f, blurRadiusDp = 2f))
                    }
                }
                LiquidGlassChatHost(
                    sourceContent = body,
                    inputContent = {
                        Box(Modifier.fillMaxSize()) {
                            Column(Modifier.align(Alignment.TopCenter).onSizeChanged { topBarHeightPx = it.height }) { topBar() }
                            Box(Modifier.align(Alignment.BottomCenter)) {
                                inputContent(true)
                            }
                        }
                    },
                    regions = regions,
                    modifier = Modifier.fillMaxSize(),
                )
            } else body()
            if (showBackgroundTasks) {
                BackgroundTasksSheet(
                    tasks = backgroundTasks,
                    onStop = vm::stopBackgroundTask,
                    onDismiss = { showBackgroundTasks = false },
                )
            }
            RikkaConfirmDialog(
                show = showDeleteConfirm,
                title = stringResource(R.string.confirm_delete),
                confirmText = stringResource(R.string.delete),
                dismissText = stringResource(R.string.cancel),
                onConfirm = {
                    showDeleteConfirm = false
                    scope.launch {
                        vm.deleteConversation(conversation).join()
                        if (imMode) navController.popBackStack()
                        else navigateToNewChatPage(navController, vm.settings.value)
                    }
                },
                onDismiss = { showDeleteConfirm = false },
                text = { Text(stringResource(R.string.chat_page_delete_conversation_confirm)) },
            )
            if (showFilesSheet) {
                ChatFilesPickerSheet(
                    inputState = inputState,
                    setting = setting,
                    conversation = conversation,
                    assistant = assistant,
                    chatModel = currentChatModel,
                    vm = vm,
                    attachmentPickerActions = attachmentPickerActions,
                    onStartVoiceMode = onStartVoiceMode,
                    onDismiss = { showFilesSheet = false },
                )
            }
        }
    }
}

@Composable
private fun ChatFilesPickerSheet(
    inputState: ChatInputState,
    setting: Settings,
    conversation: Conversation,
    assistant: Assistant,
    chatModel: Model?,
    vm: ChatVM,
    attachmentPickerActions: ChatAttachmentPickerActions,
    onStartVoiceMode: () -> Unit,
    onDismiss: () -> Unit,
) {
    val voiceState by vm.voiceSession.state.collectAsStateWithLifecycle()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var showCompressDialog by remember { mutableStateOf(false) }

    fun dismissAll() {
        showCompressDialog = false
        onDismiss()
    }

    val filesSheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )
    ModalBottomSheet(
        sheetState = filesSheetState,
        onDismissRequest = { dismissAll() },
    ) {
        FilesPicker(
            conversation = conversation,
            state = inputState,
            assistant = assistant,
            chatModel = chatModel,
            mcpManager = vm.mcpManager,
            onCompressContext = { prompt, keep -> vm.handleCompressContext(prompt, keep) },
            chatCompressKeepRecent = setting.lastCompressKeepRecentMessages,
            onUpdateAssistant = vm::updateAssistant,
            onUpdateWorkspaceCwd = vm::updateWorkspaceCwd,
            onUpdateSearchMode = { mode ->
                vm.updateSearch(
                    enableWebSearch = mode == SearchMode.LOCAL,
                    builtInSearch = mode == SearchMode.BUILT_IN,
                )
            },
            onUpdateSearchService = { index ->
                vm.updateSettings { it.copy(searchServiceSelected = index) }
            },
            showCompressDialog = showCompressDialog,
            onShowCompressDialogChange = { showCompressDialog = it },
            onDismiss = { dismissAll() },
            onTakePic = attachmentPickerActions.onTakePicture,
            onPickImage = attachmentPickerActions.onPickImage,
            onPickVideo = attachmentPickerActions.onPickVideo,
            onPickAudio = attachmentPickerActions.onPickAudio,
            onPickFile = attachmentPickerActions.onPickFile,
            onSketch = attachmentPickerActions.onSketch,
            pulseMode = conversation.isPulseChat(),
            onStartVoiceCall = LocalStartVoiceCall.current?.let { start -> {
                dismissAll()
                focusManager.clearFocus(force = true)
                keyboardController?.hide()
                start()
            } },
            onStartVoiceMode = if (
                setting.getSelectedASRProvider()?.supportsServerVadVoiceMode == true &&
                voiceState.phase == VoicePhase.Off
            ) {
                {
                    dismissAll()
                    focusManager.clearFocus(force = true)
                    keyboardController?.hide()
                    onStartVoiceMode()
                }
            } else null,
        )
    }
}

@Composable
private fun TopBar(
    settings: Settings,
    assistant: Assistant,
    chatModel: Model?,
    conversation: Conversation,
    drawerState: DrawerState,
    bigScreen: Boolean,
    onBack: (() -> Unit)?,
    hazeState: HazeState,
    showCapsuleBackground: Boolean,
    forceLiquidGlass: Boolean,
    previewMode: Boolean,
    onTogglePreview: () -> Unit,
    onTopStartGlassChanged: (LiquidGlassInputBounds?, Float) -> Unit,
    onTopEndGlassChanged: (LiquidGlassInputBounds?, Float) -> Unit,
    onNewChat: () -> Unit,
    onShowOverview: () -> Unit,
    onExport: () -> Unit,
    onDelete: () -> Unit,
    onUpdateTitle: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    val toaster = LocalToaster.current
    val navController = LocalNavController.current
    val titleState = useEditState<String> {
        onUpdateTitle(it)
    }

    TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
        navigationIcon = {
            if (onBack != null) {
                ChatTopBarCapsule(
                    hazeState = hazeState,
                    displaySetting = settings.displaySetting,
                    showBackground = showCapsuleBackground,
                    modifier = Modifier.padding(start = 8.dp, end = 4.dp),
                ) {
                    IconButton(onClick = onBack) {
                        Icon(HugeIcons.ArrowLeft01, stringResource(R.string.back))
                    }
                }
            } else if (!bigScreen) {
                ChatTopBarCapsule(
                    hazeState = hazeState,
                    displaySetting = settings.displaySetting,
                    showBackground = showCapsuleBackground,
                    forceLiquidGlass = forceLiquidGlass,
                    onGlassBoundsChanged = onTopStartGlassChanged,
                    modifier = Modifier.padding(start = 8.dp, end = 4.dp),
                ) {
                    IconButton(
                        onClick = {
                            scope.launch { drawerState.open() }
                        }
                    ) {
                        Icon(HugeIcons.Menu03, stringResource(R.string.chat_page_open_conversation_list))
                    }
                }
            }
        },
        title = {
            val editTitleWarning = stringResource(R.string.chat_page_edit_title_warning)
            Surface(
                onClick = {
                    if (conversation.isPulseChat()) {
                        return@Surface
                    } else if (conversation.messageNodes.isNotEmpty()) {
                        titleState.open(conversation.title)
                    } else {
                        toaster.show(editTitleWarning, type = ToastType.Warning)
                    }
                },
                color = Color.Transparent,
            ) {
                Column {
                    val provider = chatModel?.findProvider(providers = settings.providers, checkOverwrite = false)
                    Text(
                        text = if (conversation.isPulseChat()) stringResource(R.string.group_mode_pulse)
                            else conversation.title.ifBlank { stringResource(R.string.chat_page_new_chat) } +
                                if (conversation.isDeletedCharacterChat(settings)) " " + stringResource(R.string.character_deleted_suffix) else "",
                        maxLines = 1,
                        style = MaterialTheme.typography.bodyMedium,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (chatModel != null && provider != null) {
                        Text(
                            text = if (conversation.isPulseChat()) "${chatModel.displayName} (${provider.name})"
                                else "${assistant.name.ifBlank { stringResource(R.string.assistant_page_default_assistant) }} / ${chatModel.displayName} (${provider.name})",
                            overflow = TextOverflow.Ellipsis,
                            maxLines = 1,
                            color = LocalContentColor.current.copy(0.65f),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 8.sp,
                            )
                        )
                    } else if (conversation.isPulseChat()) {
                        Text(stringResource(R.string.pulse_subtitle_unknown_model), color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        },
        actions = {
            ChatTopBarCapsule(
                hazeState = hazeState,
                displaySetting = settings.displaySetting,
                showBackground = showCapsuleBackground,
                forceLiquidGlass = forceLiquidGlass,
                onGlassBoundsChanged = onTopEndGlassChanged,
                modifier = Modifier.padding(start = 4.dp, end = 8.dp),
            ) {
            if (conversation.isPulseChat()) {
                IconButton(onClick = { navController.navigate(Screen.PulseMemory) }) {
                    Icon(HugeIcons.Book02, stringResource(R.string.pulse_memory_title))
                }
                IconButton(
                    onClick = onTogglePreview,
                ) {
                    Icon(
                        if (previewMode) HugeIcons.Cancel01 else HugeIcons.LeftToRightListBullet,
                        "Chat Options",
                    )
                }
            } else {
                    IconButton(onClick = onNewChat) {
                        Icon(HugeIcons.MessageAdd01, stringResource(R.string.chat_page_new_conversation))
                    }
                    ChatPageMenu(
                        enabled = conversation.messageNodes.isNotEmpty(),
                        onShowOverview = onShowOverview,
                        onExport = onExport,
                        onDelete = onDelete,
                    )
            }
            }
        },
    )
    titleState.EditStateContent { title, onUpdate ->
        AlertDialog(
            onDismissRequest = {
                titleState.dismiss()
            },
            title = {
                Text(stringResource(R.string.chat_page_edit_title))
            },
            text = {
                OutlinedTextField(
                    value = title,
                    onValueChange = onUpdate,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        titleState.confirm()
                    }
                ) {
                    Text(stringResource(R.string.chat_page_save))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        titleState.dismiss()
                    }
                ) {
                    Text(stringResource(R.string.chat_page_cancel))
                }
            }
        )
    }
}

// 顶栏右侧的会话菜单；空对话没有内容可概览、导出或删除，菜单项全部置灰
@Composable
private fun ChatPageMenu(
    enabled: Boolean,
    onShowOverview: () -> Unit,
    onExport: () -> Unit,
    onDelete: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }

    @Composable
    fun MenuItem(
        text: String,
        icon: ImageVector,
        index: Int,
        count: Int,
        destructive: Boolean = false,
        onClick: () -> Unit,
    ) {
        DropdownMenuItem(
            text = { Text(text) },
            onClick = {
                expanded = false
                onClick()
            },
            shape = MenuDefaults.itemShape(index = index, count = count).shape,
            leadingIcon = { Icon(icon, contentDescription = null) },
            enabled = enabled,
            colors = if (destructive) {
                val errorColor = MaterialTheme.colorScheme.error
                MenuDefaults.itemColors(textColor = errorColor, leadingIconColor = errorColor)
            } else {
                MenuDefaults.itemColors()
            },
        )
    }

    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(HugeIcons.MoreVertical, stringResource(R.string.more_options))
        }
        DropdownMenuPopup(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            DropdownMenuGroup(shapes = MenuDefaults.groupShape(index = 0, count = 2)) {
                MenuItem(
                    text = stringResource(R.string.chat_page_conversation_map),
                    icon = HugeIcons.LeftToRightListBullet,
                    index = 0,
                    count = 2,
                    onClick = onShowOverview,
                )
                MenuItem(
                    text = stringResource(R.string.export_title),
                    icon = HugeIcons.Share04,
                    index = 1,
                    count = 2,
                    onClick = onExport,
                )
            }
            Spacer(Modifier.height(MenuDefaults.GroupSpacing))
            DropdownMenuGroup(shapes = MenuDefaults.groupShape(index = 1, count = 2)) {
                MenuItem(
                    text = stringResource(R.string.delete),
                    icon = HugeIcons.Delete01,
                    index = 0,
                    count = 1,
                    destructive = true,
                    onClick = onDelete,
                )
            }
        }
    }
}
