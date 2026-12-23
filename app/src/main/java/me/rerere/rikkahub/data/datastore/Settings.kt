package me.rerere.rikkahub.data.datastore

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient
import kotlinx.serialization.json.JsonElement
import me.rerere.ai.core.ReasoningLevel
import me.rerere.ai.provider.ProviderSetting
import me.rerere.asr.ASRProviderSetting
import me.rerere.mediagen.provider.MediaGenerationProviderSetting
import me.rerere.rikkahub.data.ai.mcp.McpServerConfig
import me.rerere.rikkahub.data.ai.prompts.DEFAULT_COMPRESS_PROMPT
import me.rerere.rikkahub.data.ai.prompts.DEFAULT_GROUP_COMPRESS_PROMPT
import me.rerere.rikkahub.data.ai.prompts.DEFAULT_OCR_PROMPT
import me.rerere.rikkahub.data.ai.prompts.DEFAULT_SUGGESTION_PROMPT
import me.rerere.rikkahub.data.ai.prompts.DEFAULT_TITLE_PROMPT
import me.rerere.rikkahub.data.ai.prompts.DEFAULT_TRANSLATION_PROMPT
import me.rerere.rikkahub.data.model.Assistant
import me.rerere.rikkahub.data.model.Avatar
import me.rerere.rikkahub.data.model.Character
import me.rerere.rikkahub.data.model.CharacterPersona
import me.rerere.rikkahub.data.model.DEFAULT_STYLE_PACKS
import me.rerere.rikkahub.data.model.Group
import me.rerere.rikkahub.data.model.GroupMember
import me.rerere.rikkahub.data.model.Lorebook
import me.rerere.rikkahub.data.model.MemoryGroup
import me.rerere.rikkahub.data.model.PromptInjection
import me.rerere.rikkahub.data.model.QuickMessage
import me.rerere.rikkahub.data.model.StylePack
import me.rerere.rikkahub.data.model.Tag
import me.rerere.rikkahub.data.st.regex.RegexScript
import me.rerere.rikkahub.data.sync.s3.S3Config
import me.rerere.rikkahub.ui.theme.CustomTheme
import me.rerere.rikkahub.ui.theme.PresetThemes
import me.rerere.search.SearchCommonOptions
import me.rerere.search.SearchServiceOptions
import me.rerere.tts.provider.TTSProviderSetting
import kotlin.uuid.Uuid

@Serializable
data class Settings(
    @Transient
    val init: Boolean = false,
    val dynamicColor: Boolean = true,
    val themeId: String = PresetThemes[0].id,
    val customThemes: List<CustomTheme> = emptyList(),
    val developerMode: Boolean = false,
    /** Legacy serialized field retained for backup compatibility; no longer gates role mode. */
    val experimentalCharacterMode: Boolean = false,
    /** 实验性：DeepSeek 网页版登录供应商。关闭时入口隐藏，登录数据保留。 */
    val experimentalDeepSeekWeb: Boolean = false,
    val experimentalPresenceNextCheck: Boolean = false,
    val experimentalVoiceCall: Boolean = false,
    val experimentalTavernRuntime: Boolean = false,
    val experimentalPluginSystem: Boolean = false,
    val experimentalNodeService: Boolean = false,
    val experimentalMingli: Boolean = false,
    val enableTavernMode: Boolean = false,
    val tavernModeKeepTools: Boolean = false,
    val tavernPresets: Map<String, JsonElement> = emptyMap(),
    val tavernGlobalScripts: String = "[]",
    val tavernGlobalScriptsEnabled: Boolean = true,
    val tavernPresetScripts: String = "{}",
    val tavernThirdPartyDisabled: Set<String> = emptySet(),
    val tavernExtensionSettings: String = "{}",
    val tavernSelectedPreset: String = "",
    val presenceToolsMigrated: Boolean = false,
    val displaySetting: DisplaySetting = DisplaySetting(),
    val networkSetting: NetworkSetting = NetworkSetting(),
    val favoriteModels: List<Uuid> = emptyList(),
    val chatModelId: Uuid = Uuid.random(),
    /** Last confirmed message count to retain when opening the compression dialog. */
    val lastCompressKeepRecentMessages: Int = 32,
    val fastModelId: Uuid = Uuid.random(),
    val fastModelReasoningLevel: ReasoningLevel = ReasoningLevel.AUTO,
    // 记忆整理用的模型，没设置时用快速模型
    val memoryModelId: Uuid? = null,
    val memoryModelReasoningLevel: ReasoningLevel = ReasoningLevel.AUTO,
    val imageGenerationModelId: Uuid = Uuid.random(),
    val enableAutoTitle: Boolean = true,
    val titlePrompt: String = DEFAULT_TITLE_PROMPT,
    val translateModeId: Uuid = Uuid.random(),
    val translatePrompt: String = DEFAULT_TRANSLATION_PROMPT,
    val translateThinkingBudget: Int = 0,
    // 翻译页的目标语言，存 BCP 47 语言标签
    val translateTargetLanguage: String = "zh-CN",
    val enableSuggestion: Boolean = true,
    val suggestionPrompt: String = DEFAULT_SUGGESTION_PROMPT,
    // 回复结束后上下文占用达到聊天模型上下文窗口的 autoCompressThreshold 时自动压缩历史
    val enableAutoCompress: Boolean = true,
    val autoCompressThreshold: Float = 0.8f,
    val ocrModelId: Uuid = Uuid.random(),
    val ocrPrompt: String = DEFAULT_OCR_PROMPT,
    val assistantId: Uuid = DEFAULT_ASSISTANT_ID,
    @Serializable(with = ProviderListCompatSerializer::class)
    val providers: List<ProviderSetting> = DEFAULT_PROVIDERS,
    val assistants: List<Assistant> = DEFAULT_ASSISTANTS,
    val assistantTags: List<Tag> = emptyList(),
    val searchServices: List<SearchServiceOptions> = listOf(SearchServiceOptions.DEFAULT),
    val searchCommonOptions: SearchCommonOptions = SearchCommonOptions(),
    val searchServiceSelected: Int = 0,
    val mcpServers: List<McpServerConfig> = emptyList(),
    val webDavConfig: WebDavConfig = WebDavConfig(),
    val s3Config: S3Config = S3Config(),
    // RemoteFileStore 上传临时素材用的桶，和备份的 s3Config 互不影响；items 字段在这里不使用
    val uploadS3Config: S3Config = S3Config(),
    val mediaGenerationProviders: List<MediaGenerationProviderSetting> = emptyList(),
    val ttsProviders: List<TTSProviderSetting> = DEFAULT_TTS_PROVIDERS,
    val selectedTTSProviderId: Uuid = DEFAULT_SYSTEM_TTS_ID,
    val defaultTTSPlaybackSpeed: Float = 1.0f,
    val asrProviders: List<ASRProviderSetting> = emptyList(),
    val selectedASRProviderId: Uuid? = null,
    val modeInjections: List<PromptInjection.ModeInjection> = DEFAULT_MODE_INJECTIONS,
    val lorebooks: List<Lorebook> = emptyList(),
    val quickMessages: List<QuickMessage> = emptyList(),
    val webServerEnabled: Boolean = false,
    val webServerPort: Int = 8080,
    val webServerJwtEnabled: Boolean = false,
    val webServerAccessPassword: String = "",
    val webServerLocalhostOnly: Boolean = false,
    val backupReminderConfig: BackupReminderConfig = BackupReminderConfig(),
    val sponsorAlertDismissedAt: Int = 0,
    val compressModelId: Uuid = Uuid.random(),
    val compressPrompt: String = DEFAULT_COMPRESS_PROMPT,
    val groupCompressPrompt: String = DEFAULT_GROUP_COMPRESS_PROMPT,
    val memoryGroups: List<MemoryGroup> = emptyList(),
    val loadingAnimationHintDismissed: Boolean = false,
    val browserDesktopMode: Boolean = false,
    val browserToolsDisabled: List<String> = emptyList(),
    val browserToolTimeoutMs: Long = 30_000L,
    val browserTaskTimeoutMs: Long = 300_000L,
    val browserVisitedHosts: List<String> = emptyList(),
    val launchCount: Int = 0,
    val uiMode: UiMode = UiMode.CHAT,
    val defaultMode: UiMode = UiMode.CHAT,
    val defaultModeChosen: Boolean = false,
    val stVariables: Map<String, Map<String, String>> = emptyMap(),
    val stRegexScripts: List<RegexScript> = emptyList(),
    /** 0 selects the default budget of 8000 characters. */
    val stWorldbookBudgetChars: Int = 0,
    val characterId: Uuid? = null,
    val characters: List<Character> = emptyList(),
    val deletedCharacterIds: Set<Uuid> = emptySet(),
    val characterPersonas: List<CharacterPersona> = emptyList(),
    /** Character scopes whose legacy row memories have been moved into /memory.md. */
    val characterMemoryFileMigrated: Set<String> = emptySet(),
    val stylePacks: List<StylePack> = DEFAULT_STYLE_PACKS,
    val characterMigrationState: CharacterMigrationState = CharacterMigrationState.NOT_ASKED,
    val characterMigrationPrompted: Boolean = false,
    val lastRunVersionCode: Int = 0,
    val characterRollbackVersion: Int = 0,
    val groupMembers: List<GroupMember> = emptyList(),
    val groups: List<Group> = emptyList(),
    val groupTags: List<Tag> = emptyList(),
    val pulse: PulseConfig = PulseConfig(),
    val shizukuCapabilities: Set<String> = emptySet(),
) {
    companion object {
        // 构造一个用于初始化的settings, 但它不能用于保存，防止使用初始值存储
        fun dummy() = Settings(init = true)
    }
}

@Serializable
enum class UiMode { CHAT, ROLE, GROUP, PULSE }

internal fun uiModeOf(raw: String?): UiMode = when (raw) {
    null, "" -> UiMode.CHAT
    else -> UiMode.entries.firstOrNull { it.name == raw } ?: UiMode.CHAT
}

@Serializable
enum class CharacterMigrationState { NOT_ASKED, DECLINED, DONE }

@Serializable
data class NetworkSetting(
    val userAgent: String = "",
    val proxyUrl: String = "",
    val proxyUsername: String = "",
    val proxyPassword: String = "",
    val enableAutoRetry: Boolean = true,
)

@Serializable
enum class ChatFontFamily {
    @SerialName("default")
    DEFAULT,

    @SerialName("serif")
    SERIF,

    @SerialName("monospace")
    MONOSPACE,

    @SerialName("custom")
    CUSTOM,
}

// 发送消息后聊天列表怎么滚
@Serializable
enum class ChatScrollMode {
    // 用户消息停在顶部，回复在下方展开
    @SerialName("pin_message")
    PIN_MESSAGE,

    // 滚到底部并跟随回复输出
    @SerialName("follow_reply")
    FOLLOW_REPLY,
}

@Serializable
enum class BackgroundEffectType {
    // Native qmdeve glass on API 33+, with a blur fallback on older devices.
    @SerialName("liquid")
    LIQUID,

    @SerialName("blur")
    BLUR,

    // Legacy value retained for decoding; treated as LIQUID, never offered separately.
    @SerialName("glass")
    GLASS,
}

@Serializable
enum class ConversationSortOrder {
    @SerialName("update_time")
    UPDATE_TIME,

    @SerialName("create_time")
    CREATE_TIME,
}

@Serializable
enum class ChainOfThoughtStyle {
    // 卡片包裹，步骤之间用时间线串起来
    @SerialName("card")
    CARD,

    // 无容器，步骤以图标 + 文字平铺在消息流里
    @SerialName("text")
    TEXT,
}

@Serializable
data class DisplaySetting(
    val userAvatar: Avatar = Avatar.Dummy,
    val userNickname: String = "",
    val showUserAvatar: Boolean = true,
    val showAssistantBubble: Boolean = false,
    val splitAssistantBubbleByParagraph: Boolean = false,
    val bubbleOpacity: Float = 1.0f,
    val showModelIcon: Boolean = false,
    val showModelName: Boolean = false,
    val showDateTimeInMessage: Boolean = false,
    val showTokenUsage: Boolean = true,
    val showThinkingContent: Boolean = true,
    val autoCloseThinking: Boolean = true,
    val chainOfThoughtStyle: ChainOfThoughtStyle = ChainOfThoughtStyle.CARD,
    val updateCheckDisabledUntilEpochMillis: Long = 0L,
    val showMessageJumper: Boolean = true,
    val messageJumperOnLeft: Boolean = false,
    val fontSizeRatio: Float = 1.0f,
    val enableMessageGenerationHapticEffect: Boolean = false,
    val skipCropImage: Boolean = true,
    val enableNotificationOnMessageGeneration: Boolean = false,
    val enableLiveUpdateNotification: Boolean = false,
    val enableFloatingChatWindow: Boolean = false,
    val codeBlockAutoWrap: Boolean = false,
    val codeBlockAutoCollapse: Boolean = false,
    val showLineNumbers: Boolean = false,
    val ttsOnlyReadQuoted: Boolean = false,
    val ttsOnlyReadOutsideBrackets: Boolean = false,
    val autoPlayTTSAfterGeneration: Boolean = false,
    val voiceModeListenWhileReplying: Boolean = true,
    val pasteLongTextAsFile: Boolean = false,
    val pasteLongTextThreshold: Int = 1000,
    val sendOnEnter: Boolean = false,
    val chatScrollMode: ChatScrollMode = ChatScrollMode.FOLLOW_REPLY,
    val swipeToConversationMap: Boolean = true,
    val enableLatexRendering: Boolean = true,
    val enableQuoteHighlight: Boolean = false,
    val enableBlurEffect: Boolean = false,
    val backgroundEffectType: BackgroundEffectType = BackgroundEffectType.BLUR,
    val chatFontFamily: ChatFontFamily = ChatFontFamily.DEFAULT,
    val chatCustomFontPath: String = "",
    val chatCustomFontName: String = "",
    val enableVolumeKeyScroll: Boolean = false,
    val volumeKeyScrollRatio: Float = 1.0f,
    val conversationSortOrder: ConversationSortOrder = ConversationSortOrder.UPDATE_TIME,
    val useAppIconStyleLoadingIndicator: Boolean = true,
    val liquidCompatMode: Boolean = false,
)

@Serializable
data class WebDavConfig(
    val url: String = "",
    val username: String = "",
    val password: String = "",
    val path: String = "rikkahub_backups",
    val items: List<BackupItem> = listOf(
        BackupItem.DATABASE,
        BackupItem.FILES
    ),
) {
    @Serializable
    enum class BackupItem {
        DATABASE,
        FILES,
        WORKSPACES,
    }
}

@Serializable
data class BackupReminderConfig(
    val enabled: Boolean = false,
    val intervalDays: Int = 7,
    val lastBackupTime: Long = 0L,
)

internal fun DisplaySetting.normalizeLegacyBackgroundEffect(): DisplaySetting {
    return if (backgroundEffectType == BackgroundEffectType.GLASS) {
        copy(
            backgroundEffectType = BackgroundEffectType.LIQUID,
            liquidCompatMode = false,
        )
    } else {
        this
    }
}

/** 安全模式只关闭运行开关，保留用户已经导入的内容和配置。 */
internal fun Settings.withoutExperimentalFeatures(): Settings = copy(
    experimentalCharacterMode = false,
    experimentalDeepSeekWeb = false,
    experimentalPresenceNextCheck = false,
    experimentalVoiceCall = false,
    experimentalTavernRuntime = false,
    experimentalPluginSystem = false,
    experimentalNodeService = false,
    experimentalMingli = false,
)

internal val Settings.tavernActive: Boolean get() = experimentalTavernRuntime && enableTavernMode
