package me.rerere.rikkahub

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.adaptive.navigation.BackNavigationBehavior
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.compose.material3.adaptive.navigation3.rememberListDetailSceneStrategy
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import coil3.ImageLoader
import coil3.annotation.ExperimentalCoilApi
import coil3.compose.setSingletonImageLoaderFactory
import coil3.gif.AnimatedImageDecoder
import coil3.gif.GifDecoder
import coil3.network.cachecontrol.CacheControlCacheStrategy
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.crossfade
import coil3.svg.SvgDecoder
import me.rerere.ui.toast.Toaster
import me.rerere.ui.toast.rememberToasterState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.produceState
import me.rerere.rikkahub.data.datastore.CharacterRollback
import me.rerere.rikkahub.data.datastore.CharacterMigrationState
import me.rerere.rikkahub.data.datastore.shouldOfferCharacterMigration
import me.rerere.rikkahub.data.model.findCharacter
import me.rerere.rikkahub.data.model.launchMode
import me.rerere.rikkahub.data.model.newChatConversation
import me.rerere.rikkahub.data.model.toAssistant
import me.rerere.rikkahub.data.model.uiModeForChatPage
import me.rerere.rikkahub.ui.pages.character.DefaultModeDialog
import me.rerere.rikkahub.ui.pages.character.CharacterMigrationDialog
import androidx.compose.runtime.saveable.rememberSaveable
import kotlinx.serialization.Serializable
import me.rerere.rikkahub.data.datastore.SettingsStore
import me.rerere.rikkahub.data.datastore.UiMode
import me.rerere.rikkahub.ui.pages.character.CharacterPage
import me.rerere.rikkahub.ui.pages.character.CharacterStyleNotesPage
import me.rerere.rikkahub.ui.pages.character.CharacterMemoryPage
import me.rerere.rikkahub.ui.pages.character.CharacterLocalToolsPage
import me.rerere.rikkahub.ui.pages.character.CharacterPresencePage
import me.rerere.rikkahub.ui.pages.character.CharacterDetailPage
import me.rerere.rikkahub.ui.pages.character.CharacterLorebookEntriesPage
import me.rerere.rikkahub.ui.pages.character.CharacterRegexScriptsPage
import me.rerere.rikkahub.ui.pages.character.CharacterPromptModulePage
import me.rerere.rikkahub.ui.pages.character.CharacterLorebookPage
import me.rerere.rikkahub.ui.pages.character.CharacterTransferPage
import me.rerere.rikkahub.data.db.DatabaseMigrationTracker
import me.rerere.rikkahub.data.db.MigrationState
import me.rerere.rikkahub.data.event.AppEvent
import me.rerere.rikkahub.data.event.AppEventBus
import me.rerere.rikkahub.data.repository.MediaCreationRepository
import me.rerere.rikkahub.data.repository.ConversationRepository
import me.rerere.rikkahub.data.model.workAssistantSelection
import me.rerere.rikkahub.service.MediaCreationForegroundService
import me.rerere.rikkahub.ui.activity.SafeModeActivity
import me.rerere.rikkahub.ui.components.ui.TTSController
import me.rerere.rikkahub.ui.context.LocalASRState
import me.rerere.rikkahub.ui.context.LocalNavController
import me.rerere.rikkahub.ui.context.LocalSettings
import me.rerere.rikkahub.ui.context.LocalSharedTransitionScope
import me.rerere.rikkahub.ui.context.LocalTTSState
import me.rerere.rikkahub.ui.context.LocalToaster
import me.rerere.rikkahub.ui.context.Navigator
import me.rerere.rikkahub.ui.hooks.readBooleanPreference
import me.rerere.rikkahub.ui.hooks.readStringPreference
import me.rerere.rikkahub.ui.hooks.rememberCustomAsrState
import me.rerere.rikkahub.ui.hooks.rememberCustomTtsState
import me.rerere.rikkahub.ui.pages.assistant.AssistantPage
import me.rerere.rikkahub.ui.pages.group.GroupMemberPage
import me.rerere.rikkahub.ui.pages.group.GroupConfigPage
import me.rerere.rikkahub.ui.pages.group.GroupPage
import me.rerere.rikkahub.ui.pages.group.selectedGroup
import me.rerere.rikkahub.ui.pages.group.detail.GroupExtensionsPage
import me.rerere.rikkahub.ui.pages.group.detail.GroupLocalToolPage
import me.rerere.rikkahub.ui.pages.group.detail.GroupMcpPage
import me.rerere.rikkahub.ui.pages.group.detail.GroupMemoryPage
import me.rerere.rikkahub.ui.pages.group.detail.GroupRequestPage
import me.rerere.rikkahub.ui.pages.assistant.detail.AssistantBasicPage
import me.rerere.rikkahub.ui.pages.assistant.detail.AssistantDetailPage
import me.rerere.rikkahub.ui.pages.assistant.detail.AssistantExtensionsPage
import me.rerere.rikkahub.ui.pages.assistant.detail.AssistantLocalToolPage
import me.rerere.rikkahub.ui.pages.assistant.detail.AssistantMcpPage
import me.rerere.rikkahub.ui.pages.assistant.detail.AssistantMemoryPage
import me.rerere.rikkahub.ui.pages.assistant.detail.AssistantPromptPage
import me.rerere.rikkahub.ui.pages.assistant.detail.AssistantRequestPage
import me.rerere.rikkahub.ui.pages.backup.BackupPage
import me.rerere.rikkahub.ui.pages.browser.BrowserPage
import me.rerere.rikkahub.ui.pages.chat.ChatPage
import me.rerere.rikkahub.ui.pages.debug.DebugPage
import me.rerere.rikkahub.ui.pages.extensions.ExtensionsPage
import me.rerere.rikkahub.ui.pages.extensions.PromptPage
import me.rerere.rikkahub.ui.pages.extensions.QuickMessagesPage
import me.rerere.rikkahub.ui.pages.extensions.skills.SkillDetailPage
import me.rerere.rikkahub.ui.pages.memory.MemoryFilePage
import me.rerere.rikkahub.ui.pages.pulse.PulseMemoryPage
import me.rerere.rikkahub.ui.pages.extensions.skills.SkillsPage
import me.rerere.rikkahub.ui.pages.extensions.workspace.WorkspacePage
import me.rerere.rikkahub.ui.pages.extensions.workspace.WorkspaceDetailPage
import me.rerere.rikkahub.ui.pages.extensions.workspace.WorkspaceFileEditorPage
import me.rerere.rikkahub.ui.pages.extensions.workspace.WorkspaceSshEditorPage
import me.rerere.rikkahub.ui.pages.extensions.workspace.WorkspaceTerminalPage
import me.rerere.workspace.WorkspaceStorageArea
import me.rerere.rikkahub.ui.pages.favorite.FavoritePage
import me.rerere.rikkahub.ui.pages.history.HistoryPage
import me.rerere.rikkahub.ui.pages.imggen.ImageGenPage
import me.rerere.rikkahub.ui.pages.log.LogPage
import me.rerere.rikkahub.ui.pages.mediacreation.MediaCreationPage
import me.rerere.rikkahub.ui.pages.mediacreation.MediaCreationSessionsPage
import me.rerere.rikkahub.ui.pages.search.SearchPage
import me.rerere.rikkahub.ui.pages.home.HomeDetailPlaceholder
import me.rerere.rikkahub.ui.pages.home.HomePage
import me.rerere.rikkahub.ui.pages.home.homePaneDirective
import me.rerere.rikkahub.ui.pages.home.ProfilePage
import me.rerere.rikkahub.ui.pages.setting.SettingAboutPage
import me.rerere.rikkahub.ui.pages.setting.SettingPreferencesPage
import me.rerere.rikkahub.ui.pages.setting.SettingPreferencesThemePage
import me.rerere.rikkahub.ui.pages.setting.SettingPreferencesNotificationPage
import me.rerere.rikkahub.ui.pages.setting.SettingPreferencesGeneralPage
import me.rerere.rikkahub.ui.pages.setting.SettingPreferencesNetworkPage
import me.rerere.rikkahub.ui.pages.setting.SettingPreferencesUIPage
import me.rerere.rikkahub.ui.pages.setting.SettingThemePage
import me.rerere.rikkahub.ui.pages.setting.SettingFilesPage
import me.rerere.rikkahub.ui.pages.setting.SettingMcpDetailPage
import me.rerere.rikkahub.ui.pages.setting.SettingMcpPage
import me.rerere.rikkahub.ui.pages.setting.SettingDonatePage
import me.rerere.rikkahub.ui.pages.setting.SettingModelPage
import me.rerere.rikkahub.ui.pages.setting.SettingPage
import me.rerere.rikkahub.ui.pages.setting.SettingProviderDetailPage
import me.rerere.rikkahub.ui.pages.setting.SettingProviderPage
import me.rerere.rikkahub.ui.pages.setting.SettingSearchDetailPage
import me.rerere.rikkahub.ui.pages.setting.SettingSearchPage
import me.rerere.rikkahub.ui.pages.setting.SettingBrowserPage
import me.rerere.rikkahub.ui.pages.setting.SettingBrowserCookiesPage
import me.rerere.rikkahub.ui.pages.setting.SettingMediaPage
import me.rerere.rikkahub.ui.pages.setting.SettingMediaProviderDetailPage
import me.rerere.rikkahub.ui.pages.setting.SettingSpeechPage
import me.rerere.rikkahub.ui.pages.setting.ShizukuPage
import me.rerere.rikkahub.ui.pages.setting.SettingWebPage
import me.rerere.rikkahub.ui.pages.quickstart.QuickStartPage
import me.rerere.rikkahub.ui.pages.share.handler.ShareHandlerPage
import me.rerere.rikkahub.ui.pages.stats.StatsPage
import me.rerere.rikkahub.ui.pages.translator.TranslatorPage
import me.rerere.rikkahub.ui.pages.webview.WebViewPage
import me.rerere.rikkahub.ui.theme.RikkahubTheme
import me.rerere.rikkahub.utils.CrashHandler
import me.rerere.rikkahub.utils.openUsageAccessSettings
import me.rerere.rikkahub.service.pulse.ACTION_PULSE_BATTERY_SETTINGS
import me.rerere.rikkahub.service.pulse.launchBatterySettings
import okhttp3.OkHttpClient
import org.koin.android.ext.android.inject
import org.koin.compose.koinInject
import kotlin.uuid.Uuid

private const val TAG = "RouteActivity"
private const val ACTION_TRANSLATE = "me.rerere.rikkahub.action.TRANSLATE"
private const val ACTION_MEDIA_CREATION = "me.rerere.rikkahub.action.MEDIA_CREATION"
private const val ACTION_OPEN_PULSE = "me.rerere.rikkahub.action.OPEN_PULSE"
private const val ACTION_OPEN_PULSE_LOGS = "me.rerere.rikkahub.action.OPEN_PULSE_LOGS"
private const val ACTION_OPEN_PULSE_REPORT = "me.rerere.rikkahub.action.OPEN_PULSE_REPORT"
private const val EXTRA_CONVERSATION_ID = "conversationId"
private const val EXTRA_PULSE_WORKSPACE_ID = "pulseWorkspaceId"
private const val EXTRA_PULSE_REPORT_PATH = "pulseReportPath"

/** 打开指定会话的聊天页 */
fun conversationIntent(context: Context, conversationId: String): Intent =
    Intent(context, RouteActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        putExtra(EXTRA_CONVERSATION_ID, conversationId)
    }

fun pulseLogsIntent(context: Context): Intent = Intent(context, RouteActivity::class.java).apply {
    action = ACTION_OPEN_PULSE_LOGS
    flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
}

fun pulseReportIntent(context: Context, workspaceId: String, path: String): Intent =
    Intent(context, RouteActivity::class.java).apply {
        action = ACTION_OPEN_PULSE_REPORT
        flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        putExtra(EXTRA_PULSE_WORKSPACE_ID, workspaceId)
        putExtra(EXTRA_PULSE_REPORT_PATH, path)
        data = android.net.Uri.Builder().scheme("rikkahub").authority("pulse-report")
            .appendPath(workspaceId).appendPath(path).build()
    }

fun pulseIntent(context: Context): Intent = Intent(context, RouteActivity::class.java).apply {
    action = ACTION_OPEN_PULSE
    flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
}

class RouteActivity : ComponentActivity() {
    private val okHttpClient by inject<OkHttpClient>()
    private val settingsStore by inject<SettingsStore>()
    private val conversationRepository by inject<ConversationRepository>()
    private val mediaCreationRepository by inject<MediaCreationRepository>()
    private var navStack: MutableList<NavKey>? = null
    private val pendingIntents = ArrayDeque<Intent>()

    // Volume key listener registry — last registered handler wins
    internal val volumeKeyListeners = mutableListOf<(isVolumeUp: Boolean) -> Boolean>()

    @SuppressLint("RestrictedApi")
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN) {
            val isVolumeUp = when (event.keyCode) {
                KeyEvent.KEYCODE_VOLUME_UP -> true
                KeyEvent.KEYCODE_VOLUME_DOWN -> false
                else -> return super.dispatchKeyEvent(event)
            }
            if (volumeKeyListeners.lastOrNull()?.invoke(isVolumeUp) == true) return true
        }
        return super.dispatchKeyEvent(event)
    }

    @OptIn(ExperimentalCoilApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        disableNavigationBarContrast()
        super.onCreate(savedInstanceState)
        if (CrashHandler.hasCrashed(this)) {
            startActivity(Intent(this, SafeModeActivity::class.java))
            finish()
            return
        }
        if (savedInstanceState == null) {
            handleIntent(intent)
        }
        setContent {
            RikkahubTheme {
                setSingletonImageLoaderFactory { context ->
                    ImageLoader.Builder(context)
                        .crossfade(true)
                        .components {
                            add(
                                OkHttpNetworkFetcherFactory(
                                    callFactory = { okHttpClient },
                                    cacheStrategy = { CacheControlCacheStrategy() },
                                )
                            )
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                                add(AnimatedImageDecoder.Factory())
                            } else {
                                add(GifDecoder.Factory())
                            }
                            add(SvgDecoder.Factory(scaleToDensity = true))
                        }
                        .build()
                }
                AppRoutes()
            }
        }
    }

    private fun disableNavigationBarContrast() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent) {
        if (intent.action == ACTION_PULSE_BATTERY_SETTINGS) {
            launchBatterySettings(this)
            return
        }
        val backStack = navStack ?: run {
            // Compose 尚未创建导航栈，待就绪后处理。
            pendingIntents.addLast(intent)
            return
        }
        lifecycleScope.launch {
            val launch = destinationForIntent(intent) ?: return@launch
            synchronizeLaunchMode(launch.second)
            val navigator = Navigator(backStack)
            when {
                navigator.isImMode && launch.first is Screen.Chat && launch.second == UiMode.CHAT ->
                    navigator.navigateToChat(launch.first as Screen.Chat)
                navigator.isImMode && launch.second != null && launch.second != UiMode.CHAT ->
                    navigator.clearAndNavigate(launch.first)
                backStack.lastOrNull() != launch.first -> backStack.add(launch.first)
            }
        }
    }

    private suspend fun synchronizeLaunchMode(mode: UiMode?) {
        if (mode == null) return
        settingsStore.update { it.copy(uiMode = mode) }
        settingsStore.settingsFlow.first { !it.init && it.uiMode == mode }
    }

    /** External destinations take precedence over the startup preference, including shortcuts and shares. */
    private suspend fun destinationForIntent(intent: Intent): Pair<Screen, UiMode?>? {
        val destination = when (intent.action) {
            ACTION_OPEN_PULSE -> Screen.Pulse
            ACTION_OPEN_PULSE_LOGS -> Screen.PulseSettings(logs = true)
            ACTION_OPEN_PULSE_REPORT -> {
                val workspaceId = intent.getStringExtra(EXTRA_PULSE_WORKSPACE_ID)
                val path = intent.getStringExtra(EXTRA_PULSE_REPORT_PATH)
                if (workspaceId != null && path != null && path.startsWith("reports/")) {
                    Screen.WorkspaceFileEditor(workspaceId, WorkspaceStorageArea.FILES.name, path)
                } else Screen.PulseSettings(logs = true)
            }
            ACTION_TRANSLATE -> Screen.Translator
            ACTION_MEDIA_CREATION -> Screen.MediaCreation(mediaCreationRepository.newSession().id.toString())
            Intent.ACTION_SEND -> Screen.ShareHandler(
                text = intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty(),
                streamUri = intent.getStringExtra(Intent.EXTRA_STREAM),
            )
            Intent.ACTION_PROCESS_TEXT -> Screen.ShareHandler(
                text = intent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)?.toString().orEmpty(),
            )
            else -> mediaCreationDestination(intent)
                ?: intent.getStringExtra(EXTRA_CONVERSATION_ID)?.let { Screen.Chat(it) }
        } ?: return null
        val mode = when {
            intent.action in setOf(ACTION_OPEN_PULSE, ACTION_OPEN_PULSE_LOGS, ACTION_OPEN_PULSE_REPORT) -> UiMode.PULSE
            destination is Screen.Chat -> intent.getStringExtra(EXTRA_CONVERSATION_ID)
                ?.let { Uuid.parseOrNull(it) }?.let { conversationRepository.getConversationSummaryById(it) }
                ?.uiModeForChatPage(settingsStore.awaitLoaded())
            else -> null
        }
        return destination to mode
    }

    // 快捷方式没有指定会话，打开一个空会话
    private fun openNewMediaCreation(backStack: MutableList<NavKey>) {
        lifecycleScope.launch {
            val destination = Screen.MediaCreation(mediaCreationRepository.newSession().id.toString())
            if (backStack.lastOrNull() != destination) backStack.add(destination)
        }
    }

    // 媒体创作的通知带着会话 ID，点击后直接打开那个会话
    private fun mediaCreationDestination(intent: Intent): Screen? {
        val sessionId = intent.getStringExtra(MediaCreationForegroundService.EXTRA_MEDIA_SESSION_ID) ?: return null
        return runCatching { Uuid.parse(sessionId) }.getOrNull()?.let { Screen.MediaCreation(it.toString()) }
    }

    @OptIn(ExperimentalComposeUiApi::class)
    @Composable
    fun AppRoutes() {
        val toastState = rememberToasterState()
        val settings by settingsStore.settingsFlow.collectAsStateWithLifecycle()
        val tts = rememberCustomTtsState()
        val asr = rememberCustomAsrState()
        val eventBus = koinInject<AppEventBus>()
        LaunchedEffect(tts) {
            eventBus.events.collect { event ->
                when (event) {
                    is AppEvent.Speak -> tts.speak(event.text)
                    is AppEvent.OpenUsageAccessSettings -> this@RouteActivity.openUsageAccessSettings()
                    is AppEvent.OpenBrowser -> Unit // 浏览器导航由下方拥有 backStack 的 collector 处理
                    is AppEvent.ChatGenerationUpdate -> Unit // 由 ChatNotificationManager 消费
                    is AppEvent.ChatGenerationEnded -> Unit // 由 ChatNotificationManager 消费
                }
            }
        }
        val migrationState by DatabaseMigrationTracker.state.collectAsStateWithLifecycle()

        var rollbackAttempt by remember { mutableStateOf(0) }
        val rollbackResult by produceState<Result<Unit>?>(null, settings.init, rollbackAttempt) {
            value = null
            if (settings.init) return@produceState
            value = try {
                CharacterRollback.runIfNeeded(settingsStore, applicationContext)
                // A retry must also persist an earlier update that failed after changing memory state.
                settingsStore.update { it }
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("CharacterRollback", "Rollback failed", e)
                Result.failure(e)
            }
        }
        if (settings.init || rollbackResult?.isSuccess != true) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                rollbackResult?.exceptionOrNull()?.let { failure ->
                    Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(stringResource(R.string.error_title_operation))
                        Text(failure.localizedMessage ?: failure.javaClass.simpleName)
                        TextButton(onClick = { rollbackAttempt++ }) {
                            Text(stringResource(R.string.assistant_page_memory_dream_retry))
                        }
                    }
                }
            }
            return
        }

        val startupImMode = remember { readBooleanPreference(IM_MODE_PREFERENCE, false) }
        var startScreen by remember { mutableStateOf<Screen?>(null) }
        var startupTransfer by remember { mutableStateOf(false) }
        val startupIntent = remember { pendingIntents.removeFirstOrNull() }
        var externalResolved by remember { mutableStateOf(false) }
        var startupDestination by remember { mutableStateOf<Pair<Screen, UiMode?>?>(null) }
        val startupScope = rememberCoroutineScope()
        val launches by produceState<Int?>(null) {
            if ((application as RikkaHubApp).launchCountUpdated.await()) value = settingsStore.launchCountFlow.first()
        }
        LaunchedEffect(Unit) {
            // Resolving a media shortcut can create a session. Never restart it when the
            // user confirms the preference while that suspending work is still running.
            startupDestination = startupIntent?.let { destinationForIntent(it) }
            externalResolved = true
        }
        LaunchedEffect(settings.defaultModeChosen, externalResolved) {
            if (!externalResolved) return@LaunchedEffect
            if (startScreen != null) return@LaunchedEffect
            val loaded = settingsStore.awaitLoaded()
            val external = startupDestination
            if (external != null) {
                synchronizeLaunchMode(external.second)
                startScreen = external.first
                return@LaunchedEffect
            }
            if (!loaded.defaultModeChosen) return@LaunchedEffect
            if (startupImMode) {
                synchronizeLaunchMode(loaded.uiMode)
                startScreen = Screen.Home
                return@LaunchedEffect
            }
            val mode = loaded.launchMode()
            synchronizeLaunchMode(mode)
            startScreen = when (mode) {
                UiMode.ROLE -> {
                    val roleSettings = loaded.copy(uiMode = UiMode.ROLE)
                    val owner = roleSettings.findCharacter(roleSettings.characterId)?.toAssistant(roleSettings)
                    if (owner == null) {
                        Screen.CharacterList
                    } else {
                        val recentId = if (readBooleanPreference("create_new_conversation_on_start", true)) null
                        else readStringPreference("lastConversationId")?.let { Uuid.parseOrNull(it) }
                        val recent = recentId
                            ?.let { conversationRepository.getConversationSummaryById(it) }
                            ?.takeIf { it.assistantId == owner.id }
                        if (recent != null) {
                            Screen.Chat(recent.id.toString())
                        } else {
                            // 与工作模式一致：先进空的新对话，发第一条消息时才落库
                            Screen.Chat(Uuid.random().toString())
                        }
                    }
                }
                else -> {
                    val recentId = if (readBooleanPreference("create_new_conversation_on_start", true)) null
                    else readStringPreference("lastConversationId")?.let { Uuid.parseOrNull(it) }
                    // An old saved ID can have changed owners during migration.
                    val recent = recentId?.let { conversationRepository.getConversationSummaryById(it) }
                    Screen.Chat((recent?.takeIf { it.workAssistantSelection(loaded) != null }?.id ?: Uuid.random()).toString())
                }
            }
        }

        // The preference dialog blocks normal startup. External routes remain available underneath it.
        when {
            !settings.defaultModeChosen -> DefaultModeDialog { choice ->
                startupScope.launch {
                    settingsStore.update {
                        it.copy(defaultMode = choice, defaultModeChosen = true,
                            uiMode = if (startupIntent == null && startScreen == null) choice else it.uiMode)
                    }
                }
            }
            startScreen != null && launches?.let { settings.shouldOfferCharacterMigration(it) } == true -> CharacterMigrationDialog(
                onDecline = { startupScope.launch {
                    settingsStore.update { it.copy(characterMigrationState = CharacterMigrationState.DECLINED,
                        characterMigrationPrompted = true, lastRunVersionCode = BuildConfig.VERSION_CODE.toInt()) }
                } },
                onTransfer = { startupScope.launch {
                    settingsStore.update { it.copy(characterMigrationPrompted = true, lastRunVersionCode = BuildConfig.VERSION_CODE.toInt()) }
                    startupTransfer = true
                } },
            )
        }

        val initialScreen = startScreen ?: run {
            Box(modifier = Modifier.fillMaxSize())
            return
        }
        val imRoot = startupImMode
        val initialStack = if (imRoot && initialScreen != Screen.Home) {
            arrayOf<NavKey>(Screen.Home, initialScreen)
        } else arrayOf<NavKey>(initialScreen)
        val backStack = rememberNavBackStack(*initialStack)
        val imMode by remember(backStack) { derivedStateOf { backStack.firstOrNull() == Screen.Home } }
        val listDetailStrategy = rememberListDetailSceneStrategy<NavKey>(
            backNavigationBehavior = BackNavigationBehavior.PopLatest,
            directive = homePaneDirective(),
        )
        LaunchedEffect(startupTransfer) {
            if (startupTransfer) {
                backStack.add(Screen.CharacterTransfer)
                startupTransfer = false
            }
        }
        LaunchedEffect(Unit) {
            eventBus.events.collect { event ->
                if (event is AppEvent.OpenBrowser) {
                    val destination = Screen.Browser(
                        conversationId = event.conversationId.toString(),
                        url = event.url,
                    )
                    // Multiple tool calls may arrive before the first WebView attaches.
                    // Never stack a second browser destination while one is pending/open.
                    if (backStack.none { it is Screen.Browser }) {
                        backStack.add(destination)
                    }
                }
            }
        }
        SideEffect {
            navStack = backStack
            while (pendingIntents.isNotEmpty()) {
                handleIntent(pendingIntents.removeFirst())
            }
        }

        SharedTransitionLayout {
            CompositionLocalProvider(
                LocalNavController provides Navigator(backStack),
                LocalSharedTransitionScope provides this,
                LocalSettings provides settings,
                LocalToaster provides toastState,
                LocalTTSState provides tts,
                LocalASRState provides asr,
            ) {
                TTSController()
                val nav = LocalNavController.current
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .semantics { testTagsAsResourceId = true }
                        .background(MaterialTheme.colorScheme.background)
                ) {
                    NavDisplay(
                        backStack = backStack,
                        entryDecorators = listOf(
                            rememberSaveableStateHolderNavEntryDecorator(),
                            rememberViewModelStoreNavEntryDecorator(),
                        ),
                        modifier = Modifier.fillMaxSize(),
                        sceneStrategies = listOf(listDetailStrategy),
                        // 同一帧内连续两次返回时 NavDisplay 的返回状态还没更新，会多回调一次，不加判断会把栈弹空
                        onBack = { if (backStack.size > 1) backStack.removeLastOrNull() },
                        transitionSpec = {
                            if (backStack.size == 1) fadeIn() togetherWith fadeOut()
                            else {
                                slideInHorizontally { it } togetherWith
                                    slideOutHorizontally { -it / 2 } + scaleOut(targetScale = 0.7f) + fadeOut()
                            }
                        },
                        popTransitionSpec = {
                            slideInHorizontally { -it / 2 } + scaleIn(initialScale = 0.7f) + fadeIn() togetherWith
                                slideOutHorizontally { it }
                        },
                        predictivePopTransitionSpec = {
                            slideInHorizontally { -it / 2 } + scaleIn(initialScale = 0.7f) + fadeIn() togetherWith
                                slideOutHorizontally { it }
                        },
                        entryProvider = entryProvider {
                            entry<Screen.Pulse> {
                                me.rerere.rikkahub.ui.pages.pulse.PulseEntryPage()
                            }
                            entry<Screen.PulseSettings> { screen ->
                                me.rerere.rikkahub.ui.pages.pulse.PulseSettingsPage(screen.initialTab, screen.logs)
                            }
                            entry<Screen.PulseBackgroundSettings> {
                                me.rerere.rikkahub.ui.pages.pulse.PulseBackgroundSettingsPage()
                            }
                            entry<Screen.Chat>(
                                // 经典模式下聊天页是栈底，切换会话用淡入淡出；
                                // IM 模式下它是从 Home 推进来的二级页面，宽屏时作为 Home 右侧的详情栏
                                metadata = if (imMode) {
                                    ListDetailSceneStrategy.detailPane()
                                } else {
                                    NavDisplay.transitionSpec { fadeIn() togetherWith fadeOut() } +
                                        NavDisplay.popTransitionSpec { fadeIn() togetherWith fadeOut() }
                                }
                            ) { key ->
                                ChatPage(
                                    id = Uuid.parse(key.id),
                                    text = key.text,
                                    files = key.files.map { it.toUri() },
                                    nodeId = key.nodeId?.let { Uuid.parse(it) },
                                    assistantId = key.assistantId?.let { Uuid.parse(it) },
                                )
                            }

                            entry<Screen.Home>(
                                metadata = ListDetailSceneStrategy.listPane(
                                    detailPlaceholder = { HomeDetailPlaceholder() },
                                ),
                            ) {
                                HomePage()
                            }

                            entry<Screen.Profile> {
                                ProfilePage()
                            }

                            entry<Screen.ShareHandler> { key ->
                                ShareHandlerPage(
                                    text = key.text,
                                    image = key.streamUri
                                )
                            }

                            entry<Screen.History> {
                                HistoryPage()
                            }

                            entry<Screen.Favorite> {
                                FavoritePage()
                            }

                            entry<Screen.CharacterList> { CharacterPage() }
                            entry<Screen.CharacterDetail> { key -> CharacterDetailPage(key.id) }
                            entry<Screen.CharacterPresence> { key -> CharacterPresencePage(key.id) }
                            entry<Screen.CharacterMemory> { key -> CharacterMemoryPage(key.id) }
                            entry<Screen.CharacterLocalTools> { key -> CharacterLocalToolsPage(key.id) }
                            entry<Screen.CharacterStyleNotes> { key -> CharacterStyleNotesPage(key.id) }
                            entry<Screen.CharacterPromptModule> { key ->
                                CharacterPromptModulePage(key.characterId, key.kind, key.moduleId, key.createNew)
                            }
                            entry<Screen.CharacterLorebooks> { CharacterLorebookPage() }
                            entry<Screen.CharacterLorebookEntries> { key -> CharacterLorebookEntriesPage(key.bookId) }
                            entry<Screen.CharacterRegexScripts> { key -> CharacterRegexScriptsPage(key.characterId) }
                            entry<Screen.CharacterTransfer> { CharacterTransferPage() }
                            entry<Screen.Assistant> {
                                AssistantPage()
                            }

                            entry<Screen.GroupMembers> {
                                GroupMemberPage()
                            }

                            entry<Screen.Groups> {
                                GroupPage()
                            }

                            entry<Screen.GroupConfig> { key ->
                                GroupConfigPage(key.groupId)
                            }

                            entry<Screen.GroupMcp> { key ->
                                GroupMcpPage(key.groupId)
                            }

                            entry<Screen.GroupLocalTool> { key ->
                                GroupLocalToolPage(key.groupId)
                            }

                            entry<Screen.GroupExtensions> { key ->
                                GroupExtensionsPage(key.groupId)
                            }

                            entry<Screen.GroupRequest> { key ->
                                GroupRequestPage(key.groupId)
                            }

                            entry<Screen.GroupMemory> { key ->
                                GroupMemoryPage(key.groupId, key.conversationId)
                            }


                            entry<Screen.AssistantDetail> { key ->
                                AssistantDetailPage(key.id)
                            }

                            entry<Screen.AssistantBasic> { key ->
                                AssistantBasicPage(key.id)
                            }

                            entry<Screen.AssistantPrompt> { key ->
                                AssistantPromptPage(key.id)
                            }

                            entry<Screen.AssistantMemory> { key ->
                                AssistantMemoryPage(key.id)
                            }

                            entry<Screen.MemoryFile> { key ->
                                MemoryFilePage(memoryId = key.memoryId, path = key.path)
                            }

                            entry<Screen.PulseMemory> { PulseMemoryPage() }

                            entry<Screen.AssistantRequest> { key ->
                                AssistantRequestPage(key.id)
                            }

                            entry<Screen.AssistantMcp> { key ->
                                AssistantMcpPage(key.id)
                            }

                            entry<Screen.AssistantLocalTool> { key ->
                                AssistantLocalToolPage(key.id)
                            }

                            entry<Screen.AssistantInjections> { key ->
                                AssistantExtensionsPage(key.id)
                            }

                            entry<Screen.Translator> {
                                TranslatorPage()
                            }

                            entry<Screen.Setting> {
                                SettingPage()
                            }

                            entry<Screen.Backup> {
                                BackupPage()
                            }

                            entry<Screen.ImageGen> {
                                ImageGenPage()
                            }

                            entry<Screen.MediaCreationSessions> {
                                MediaCreationSessionsPage()
                            }

                            // 从会话列表展开（容器变换），页面本身只做淡入淡出，避免和平移打架
                            entry<Screen.MediaCreation>(
                                metadata = NavDisplay.transitionSpec { fadeIn() togetherWith fadeOut() }
                                    + NavDisplay.popTransitionSpec { fadeIn() togetherWith fadeOut() }
                                    + NavDisplay.predictivePopTransitionSpec { fadeIn() togetherWith fadeOut() }
                            ) { key ->
                                MediaCreationPage(key.id)
                            }

                            entry<Screen.WebView> { key ->
                                WebViewPage(key.url, key.contentId)
                            }

                            entry<Screen.Browser> { key ->
                                BrowserPage(
                                    conversationId = Uuid.parse(key.conversationId),
                                    initialUrl = key.url,
                                    standalone = key.standalone,
                                )
                            }

                            entry<Screen.SettingBrowser> {
                                SettingBrowserPage()
                            }

                            entry<Screen.SettingBrowserCookies> {
                                SettingBrowserCookiesPage()
                            }

                            entry<Screen.SettingTheme> {
                                SettingThemePage()
                            }

                            entry<Screen.SettingPreferences> {
                                SettingPreferencesPage()
                            }

                            entry<Screen.SettingPreferencesTheme> {
                                SettingPreferencesThemePage()
                            }

                            entry<Screen.SettingPreferencesNotification> {
                                SettingPreferencesNotificationPage()
                            }

                            entry<Screen.SettingPreferencesGeneral> {
                                SettingPreferencesGeneralPage()
                            }

                            entry<Screen.SettingPreferencesUI> {
                                SettingPreferencesUIPage()
                            }

                            entry<Screen.SettingPreferencesNetwork> {
                                SettingPreferencesNetworkPage()
                            }

                            entry<Screen.SettingProvider> {
                                SettingProviderPage()
                            }

                            entry<Screen.SettingProviderDetail> { key ->
                                val id = Uuid.parse(key.providerId)
                                SettingProviderDetailPage(id = id, initialTab = key.tab, focusModelId = key.focusModelId)
                            }

                            entry<Screen.SettingModels> {
                                SettingModelPage()
                            }

                            entry<Screen.SettingAbout> {
                                SettingAboutPage()
                            }

                            entry<Screen.SettingSearch> {
                                SettingSearchPage()
                            }

                            entry<Screen.SettingSearchDetail> { key ->
                                val id = Uuid.parse(key.serviceId)
                                SettingSearchDetailPage(id)
                            }

                            entry<Screen.SettingSpeech> {
                                SettingSpeechPage()
                            }

                            entry<Screen.SettingMedia> {
                                SettingMediaPage()
                            }

                            entry<Screen.SettingMediaProviderDetail> { key ->
                                SettingMediaProviderDetailPage(id = Uuid.parse(key.providerId))
                            }

                            entry<Screen.SettingMcp> {
                                SettingMcpPage()
                            }

                            entry<Screen.SettingMcpDetail> { key ->
                                SettingMcpDetailPage(id = Uuid.parse(key.serverId))
                            }

                            entry<Screen.SettingDonate> {
                                SettingDonatePage()
                            }

                            entry<Screen.QuickStart> {
                                QuickStartPage()
                            }
                            entry<Screen.SettingFiles> {
                                SettingFilesPage()
                            }

                            entry<Screen.PluginManage> { me.rerere.rikkahub.plugin.ui.PluginManagePage() }
                            entry<Screen.PluginDetail> { me.rerere.rikkahub.plugin.ui.PluginDetailPage(it.id) }
                            entry<Screen.PluginFolders> { me.rerere.rikkahub.plugin.ui.PluginFolderPage() }
                            entry<Screen.PluginMiniApp> { me.rerere.rikkahub.plugin.ui.PluginMiniAppPage(it.id, it.key) }
                            entry<Screen.Tavern> { me.rerere.rikkahub.ui.pages.setting.SettingTavernPage() }
                            entry<Screen.NodeService> { me.rerere.rikkahub.ui.pages.setting.NodeServicePage() }
                            entry<Screen.Shizuku> { ShizukuPage() }
                            entry<Screen.SettingWeb> {
                                SettingWebPage()
                            }

                            entry<Screen.Debug> {
                                DebugPage()
                            }

                            entry<Screen.Log> {
                                LogPage()
                            }

                            entry<Screen.Extensions> {
                                ExtensionsPage()
                            }

                            entry<Screen.QuickMessages> {
                                QuickMessagesPage()
                            }

                            entry<Screen.Prompts> {
                                PromptPage()
                            }

                            entry<Screen.Skills> {
                                SkillsPage()
                            }

                            entry<Screen.Workspaces> { key ->
                                WorkspacePage(scope = key.scope)
                            }

                            entry<Screen.WorkspaceDetail> { key ->
                                WorkspaceDetailPage(key.id)
                            }

                            entry<Screen.WorkspaceTerminal> { key ->
                                WorkspaceTerminalPage(key.id, initialCommand = key.runCommand)
                            }

                            entry<Screen.WorkspaceSshEditor> { key ->
                                WorkspaceSshEditorPage(key.id)
                            }

                            entry<Screen.WorkspaceFileEditor> { key ->
                                WorkspaceFileEditorPage(
                                    id = key.id,
                                    area = WorkspaceStorageArea.valueOf(key.area),
                                    path = key.path,
                                )
                            }

                            entry<Screen.SkillDetail> { key ->
                                SkillDetailPage(skillName = key.skillName)
                            }

                            entry<Screen.MessageSearch> {
                                SearchPage()
                            }

                            entry<Screen.Stats> {
                                StatsPage()
                            }
                        }
                    )
                    TTSController(modifier = Modifier.matchParentSize())
                    if (BuildConfig.DEBUG) {
                        Text(
                            text = "[开发模式]",
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 4.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error.copy(alpha = 0.7f)
                        )
                    }
                    AnimatedVisibility(
                        visible = migrationState is MigrationState.Migrating,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        val state = migrationState as? MigrationState.Migrating
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                CircularProgressIndicator()
                                Text(
                                    text = stringResource(R.string.db_migrating),
                                    style = MaterialTheme.typography.bodyLarge
                                )
                                if (state != null) {
                                    Text(
                                        text = "v${state.from} → v${state.to}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                    Toaster(
                        state = toastState,
                        modifier = Modifier.align(Alignment.TopCenter),
                    )
                }
            }
        }
    }
}

const val IM_MODE_PREFERENCE = "im_mode"

sealed interface Screen : NavKey {
    /** IM 模式的首页（会话 / 助手 tab），只在 IM 模式下作为栈底出现 */
    @Serializable
    data object Home : Screen

    /** IM 模式下的个人页：资料、更新/备份提醒和原来抽屉里的各个入口 */
    @Serializable
    data object Profile : Screen

    @Serializable
    data object Pulse : Screen

    @Serializable
    data class PulseSettings(val initialTab: Int = 0, val logs: Boolean = false) : Screen

    @Serializable
    data object PulseBackgroundSettings : Screen

    @Serializable
    data class Chat(
        val id: String,
        val text: String? = null,
        val files: List<String> = emptyList(),
        val nodeId: String? = null,
        // 会话还不存在时用哪个助手新建；为空则用当前助手，会话已存在时忽略
        val assistantId: String? = null,
    ) : Screen

    @Serializable
    data class ShareHandler(val text: String, val streamUri: String? = null) : Screen

    @Serializable
    data object History : Screen

    @Serializable
    data object Favorite : Screen

    @Serializable
    data object Assistant : Screen

    @Serializable data object CharacterList : Screen
    @Serializable data class CharacterDetail(val id: String) : Screen
    @Serializable data class CharacterPresence(val id: String) : Screen
    @Serializable data class CharacterMemory(val id: String) : Screen
    @Serializable data class CharacterLocalTools(val id: String) : Screen
    @Serializable data class CharacterStyleNotes(val id: String) : Screen
    @Serializable data class CharacterPromptModule(
        val characterId: String,
        val kind: String,
        val moduleId: String? = null,
        val createNew: Boolean = false,
    ) : Screen
    @Serializable data object CharacterLorebooks : Screen
    @Serializable data class CharacterLorebookEntries(val bookId: String) : Screen
    @Serializable data class CharacterRegexScripts(val characterId: String? = null) : Screen
    @Serializable data object CharacterTransfer : Screen

    @Serializable
    data object GroupMembers : Screen

    @Serializable
    data object Groups : Screen

    @Serializable
    data class GroupConfig(val groupId: String) : Screen

    @Serializable
    data class GroupMcp(val groupId: String) : Screen

    @Serializable
    data class GroupLocalTool(val groupId: String) : Screen

    @Serializable
    data class GroupExtensions(val groupId: String) : Screen

    @Serializable
    data class GroupMemory(val groupId: String, val conversationId: String) : Screen

    @Serializable
    data class GroupRequest(val groupId: String) : Screen

    @Serializable
    data class AssistantDetail(val id: String) : Screen

    @Serializable
    data class AssistantBasic(val id: String) : Screen

    @Serializable
    data class AssistantPrompt(val id: String) : Screen

    @Serializable
    data class AssistantMemory(val id: String) : Screen

    @Serializable
    data object PulseMemory : Screen

    /** 记忆库 [memoryId] 里的一个文件，[path] 为 null 时新建 */
    @Serializable
    data class MemoryFile(val memoryId: String, val path: String? = null) : Screen

    @Serializable
    data class AssistantRequest(val id: String) : Screen

    @Serializable
    data class AssistantMcp(val id: String) : Screen

    @Serializable
    data class AssistantLocalTool(val id: String) : Screen

    @Serializable
    data class AssistantInjections(val id: String) : Screen

    @Serializable
    data object Translator : Screen

    @Serializable
    data object Setting : Screen

    @Serializable
    data object Backup : Screen

    @Serializable
    data object ImageGen : Screen

    @Serializable
    data object MediaCreationSessions : Screen

    @Serializable
    data class MediaCreation(val id: String) : Screen

    @Serializable
    data class WebView(val url: String = "", val contentId: String = "") : Screen

    @Serializable
    data class Browser(val conversationId: String, val url: String, val standalone: Boolean = false) : Screen

    @Serializable
    data object SettingBrowser : Screen

    @Serializable
    data object SettingBrowserCookies : Screen

    @Serializable
    data object SettingTheme : Screen

    @Serializable
    data object SettingPreferences : Screen

    @Serializable
    data object SettingPreferencesTheme : Screen

    @Serializable
    data object SettingPreferencesNotification : Screen

    @Serializable
    data object SettingPreferencesGeneral : Screen

    @Serializable
    data object SettingPreferencesUI : Screen

    @Serializable
    data object SettingPreferencesNetwork : Screen

    @Serializable
    data object SettingProvider : Screen

    @Serializable
    data class SettingProviderDetail(val providerId: String, val tab: String? = null, val focusModelId: String? = null) : Screen

    @Serializable
    data object SettingModels : Screen


    @Serializable
    data object SettingAbout : Screen

    @Serializable
    data object SettingSearch : Screen

    @Serializable
    data class SettingSearchDetail(val serviceId: String) : Screen

    @Serializable
    data object SettingSpeech : Screen

    @Serializable
    data object SettingMedia : Screen

    @Serializable
    data class SettingMediaProviderDetail(val providerId: String) : Screen

    @Serializable
    data object SettingMcp : Screen

    @Serializable
    data class SettingMcpDetail(val serverId: String) : Screen

    @Serializable
    data object SettingDonate : Screen

    @Serializable
    data object QuickStart : Screen

    @Serializable
    data object SettingFiles : Screen

    @Serializable
    data object PluginManage : Screen

    @Serializable
    data class PluginDetail(val id: String) : Screen

    @Serializable
    data object PluginFolders : Screen

    @Serializable
    data class PluginMiniApp(val id: String, val key: String) : Screen

    @Serializable
    data object Tavern : Screen

    @Serializable
    data object NodeService : Screen

    @Serializable
    data object Shizuku : Screen

    @Serializable
    data object SettingWeb : Screen

    @Serializable
    data object Debug : Screen

    @Serializable
    data object Log : Screen

    @Serializable
    data object Extensions : Screen

    @Serializable
    data object QuickMessages : Screen

    @Serializable
    data object Prompts : Screen

    @Serializable
    data object Skills : Screen

    @Serializable
    data class Workspaces(val scope: String? = null) : Screen

    @Serializable
    data class WorkspaceDetail(val id: String) : Screen

    @Serializable
    data class WorkspaceTerminal(val id: String, val runCommand: String? = null) : Screen

    /** [id] 为 null 时新建 */
    @Serializable
    data class WorkspaceSshEditor(val id: String? = null) : Screen

    @Serializable
    data class WorkspaceFileEditor(val id: String, val area: String, val path: String) : Screen

    @Serializable
    data class SkillDetail(val skillName: String) : Screen

    @Serializable
    data object MessageSearch : Screen

    @Serializable
    data object Stats : Screen
}
