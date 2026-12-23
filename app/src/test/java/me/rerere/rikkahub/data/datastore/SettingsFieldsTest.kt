package me.rerere.rikkahub.data.datastore

import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.mutablePreferencesOf
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.descriptors.elementNames
import kotlinx.serialization.json.JsonPrimitive
import me.rerere.ai.core.ReasoningLevel
import me.rerere.ai.provider.ProviderSetting
import me.rerere.asr.ASRProviderSetting
import me.rerere.mediagen.provider.MediaGenerationProviderSetting
import me.rerere.rikkahub.data.ai.mcp.McpServerConfig
import me.rerere.rikkahub.data.model.Assistant
import me.rerere.rikkahub.data.model.Character
import me.rerere.rikkahub.data.model.CharacterPersona
import me.rerere.rikkahub.data.model.Group
import me.rerere.rikkahub.data.model.GroupMember
import me.rerere.rikkahub.data.model.Lorebook
import me.rerere.rikkahub.data.model.MemoryGroup
import me.rerere.rikkahub.data.model.PromptInjection
import me.rerere.rikkahub.data.model.QuickMessage
import me.rerere.rikkahub.data.model.StylePack
import me.rerere.rikkahub.data.model.Tag
import me.rerere.rikkahub.data.sync.s3.S3Config
import me.rerere.rikkahub.ui.theme.CustomTheme
import me.rerere.search.SearchCommonOptions
import me.rerere.search.SearchServiceOptions
import me.rerere.tts.provider.TTSProviderSetting
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import kotlin.uuid.Uuid

class SettingsFieldsTest {
    @OptIn(ExperimentalSerializationApi::class)
    @Test
    fun `every settings property has exactly one field`() {
        // launchCount is read from its legacy key and incremented separately, never snapshot-written.
        val properties = Settings.serializer().descriptor.elementNames.filterNot { it == "launchCount" }.sorted()

        assertEquals(properties, SETTINGS_FIELDS.map { it.property.name }.sorted())
    }

    @Test
    fun `settings survive a round trip through preferences`() {
        // 样本里和默认值相同的字段测不出读写是否对得上
        val defaults = emptyPreferences().toSettings()
        assertEquals(
            emptyList<String>(),
            SETTINGS_FIELDS.filterNot { it.changed(defaults, SAMPLE) }.map { it.property.name },
        )

        val preferences = mutablePreferencesOf().apply { putSettings(SAMPLE) }

        assertEquals(SAMPLE, preferences.toSettings())
    }

    // 这里的 key 名和取值就是用户盘上的格式，改动它们等于丢掉已有的设置
    @Test
    fun `stored format stays compatible with existing data`() {
        val stored = mutablePreferencesOf().apply { putSettings(SAMPLE) }.asMap().mapKeys { it.key.name }

        assertEquals(STORED_KEYS, stored.keys)
        assertEquals(false, stored["dynamic_color"])
        assertEquals(9090, stored["web_server_port"])
        assertEquals(1.5f, stored["default_tts_playback_speed"])
        assertEquals(0.9f, stored["auto_compress_threshold"])
        assertEquals("title", stored["title_prompt"])
        assertEquals("00000000-0000-0000-0000-000000000001", stored["chat_model"])
        assertEquals("LOW", stored["fast_model_reasoning_level"])
        assertEquals("""[{"id":"00000000-0000-0000-0000-000000000007","name":"tag"}]""", stored["assistant_tags"])
        assertEquals("""{"resultSize":3}""", stored["search_common"])
    }

    @Test
    fun `missing keys read as first launch values`() {
        val settings = emptyPreferences().toSettings()

        assertEquals(DEFAULT_AUTO_MODEL_ID, settings.chatModelId)
        assertEquals(DEFAULT_AUTO_MODEL_ID, settings.fastModelId)
        assertEquals(DEFAULT_AUTO_MODEL_ID, settings.translateModeId)
        assertEquals(DEFAULT_AUTO_MODEL_ID, settings.compressModelId)
        assertEquals(DEFAULT_MODE_INJECTIONS, settings.modeInjections)
        assertEquals(DEFAULT_ASSISTANT_ID, settings.assistantId)
        assertEquals(DEFAULT_SYSTEM_TTS_ID, settings.selectedTTSProviderId)
        assertEquals(null, settings.selectedASRProviderId)
        assertEquals(null, settings.memoryModelId)
        assertEquals(true, settings.dynamicColor)
        assertEquals(8080, settings.webServerPort)
        assertFalse(settings.experimentalVoiceCall)
        assertFalse(settings.experimentalTavernRuntime)
        assertFalse(settings.experimentalPluginSystem)
        assertFalse(settings.experimentalNodeService)
        assertFalse(settings.experimentalMingli)
        assertFalse(settings.enableTavernMode)
        assertEquals(emptyMap<String, JsonPrimitive>(), settings.tavernPresets)
    }

    @Test
    fun `unknown reasoning level reads as auto`() {
        val preferences = mutablePreferencesOf(SettingsStore.FAST_MODEL_REASONING_LEVEL to "REMOVED_LEVEL")

        assertEquals(ReasoningLevel.AUTO, preferences.toSettings().fastModelReasoningLevel)
    }

    @Test
    fun `clearing the asr provider removes its key`() {
        val preferences = mutablePreferencesOf().apply { putSettings(SAMPLE) }

        preferences.putSettings(SAMPLE.copy(selectedASRProviderId = null), persisted = SAMPLE)

        assertFalse(SettingsStore.SELECTED_ASR_PROVIDER in preferences)
        assertEquals(null, preferences.toSettings().selectedASRProviderId)
    }

    @Test
    fun `only changed fields are written`() {
        val preferences = mutablePreferencesOf().apply { putSettings(SAMPLE) }
        // 盘上的值故意和已落盘的那份不一致：没变的字段如果也被重写，它就会变回去
        preferences[SettingsStore.TITLE_PROMPT] = "on disk"

        preferences.putSettings(SAMPLE.copy(themeId = "changed"), persisted = SAMPLE)

        assertEquals("changed", preferences[SettingsStore.THEME_ID])
        assertEquals("on disk", preferences[SettingsStore.TITLE_PROMPT])
    }

    @Test
    fun `legacy launch counter cannot be overwritten by a stale settings snapshot`() {
        val preferences = mutablePreferencesOf(SettingsStore.LAUNCH_COUNT to 42)
        preferences.putSettings(SAMPLE.copy(launchCount = 1))
        assertEquals(42, preferences.toSettings().launchCount)
    }

    @Test
    fun `legacy display and fork state survive json backups`() {
        val sample = SAMPLE.copy(displaySetting = SAMPLE.displaySetting.copy(
            backgroundEffectType = BackgroundEffectType.LIQUID,
            liquidCompatMode = true,
            useAppIconStyleLoadingIndicator = false,
        ))
        val json = me.rerere.rikkahub.utils.JsonInstant
        assertEquals(sample, json.decodeFromString<Settings>(json.encodeToString(sample)))
    }
}

private fun id(n: Int) = Uuid.parse("00000000-0000-0000-0000-%012d".format(n))

// 每个字段都取了和默认值不同的值
private val SAMPLE = Settings(
    dynamicColor = false,
    themeId = "custom",
    customThemes = listOf(CustomTheme(id = "theme", name = "Theme")),
    developerMode = true,
    experimentalCharacterMode = true,
    experimentalPresenceNextCheck = true,
    experimentalVoiceCall = true,
    experimentalTavernRuntime = true,
    experimentalPluginSystem = true,
    experimentalNodeService = true,
    experimentalMingli = true,
    enableTavernMode = true,
    tavernModeKeepTools = true,
    tavernPresets = mapOf("preset" to JsonPrimitive("fixture")),
    tavernGlobalScripts = "[{}]",
    tavernGlobalScriptsEnabled = false,
    tavernPresetScripts = "{\"preset\":[]}",
    tavernThirdPartyDisabled = setOf("fixture"),
    tavernExtensionSettings = "{\"fixture\":true}",
    tavernSelectedPreset = "preset",
    presenceToolsMigrated = true,
    shizukuCapabilities = setOf("screenshot", "dumpsys"),
    defaultMode = UiMode.ROLE,
    defaultModeChosen = true,
    stVariables = mapOf("global" to mapOf("x" to "1.5")),
    stRegexScripts = listOf(me.rerere.rikkahub.data.st.regex.RegexScript(findRegex = "test")),
    stWorldbookBudgetChars = 4000,
    experimentalDeepSeekWeb = true,
    displaySetting = DisplaySetting(userNickname = "me"),
    networkSetting = NetworkSetting(userAgent = "agent"),
    favoriteModels = listOf(id(30)),
    chatModelId = id(1),
    lastCompressKeepRecentMessages = 7,
    fastModelId = id(2),
    fastModelReasoningLevel = ReasoningLevel.LOW,
    memoryModelId = id(6),
    memoryModelReasoningLevel = ReasoningLevel.HIGH,
    imageGenerationModelId = id(3),
    enableAutoTitle = false,
    titlePrompt = "title",
    translateModeId = id(4),
    translatePrompt = "translate",
    translateThinkingBudget = 1024,
    translateTargetLanguage = "ja",
    enableSuggestion = false,
    suggestionPrompt = "suggestion",
    ocrModelId = id(5),
    ocrPrompt = "ocr",
    enableAutoCompress = false,
    autoCompressThreshold = 0.9f,
    assistantId = id(20),
    providers = listOf(ProviderSetting.OpenAI(id = id(31), name = "Provider")),
    assistants = listOf(Assistant(id = id(20), name = "Assistant")),
    assistantTags = listOf(Tag(id = id(7), name = "tag")),
    searchServices = listOf(
        SearchServiceOptions.BingLocalOptions(id = id(21)),
        SearchServiceOptions.BingLocalOptions(id = id(22)),
    ),
    searchCommonOptions = SearchCommonOptions(resultSize = 3),
    searchServiceSelected = 1,
    mcpServers = listOf(McpServerConfig.SseTransportServer(id = id(8), url = "https://example.com/sse")),
    webDavConfig = WebDavConfig(url = "https://dav.example.com"),
    s3Config = S3Config(bucket = "backup"),
    uploadS3Config = S3Config(bucket = "upload"),
    mediaGenerationProviders = listOf(MediaGenerationProviderSetting.OpenAI(id = id(9))),
    ttsProviders = DEFAULT_TTS_PROVIDERS + TTSProviderSetting.OpenAI(id = id(23), name = "TTS"),
    selectedTTSProviderId = id(10),
    defaultTTSPlaybackSpeed = 1.5f,
    asrProviders = listOf(ASRProviderSetting.OpenAIRealtime(id = id(11))),
    selectedASRProviderId = id(11),
    modeInjections = listOf(PromptInjection.ModeInjection(id = id(14), name = "mode")),
    lorebooks = listOf(Lorebook(id = id(12), name = "lorebook")),
    quickMessages = listOf(QuickMessage(id = id(13), title = "hi")),
    webServerEnabled = true,
    webServerPort = 9090,
    webServerJwtEnabled = true,
    webServerAccessPassword = "secret",
    webServerLocalhostOnly = true,
    backupReminderConfig = BackupReminderConfig(enabled = true),
    sponsorAlertDismissedAt = 7,
    compressModelId = id(32),
    compressPrompt = "legacy compression",
    groupCompressPrompt = "group compression",
    memoryGroups = listOf(MemoryGroup(id = id(33), name = "shared")),
    loadingAnimationHintDismissed = true,
    browserDesktopMode = true,
    browserToolsDisabled = listOf("browser_open"),
    browserToolTimeoutMs = 12_000L,
    browserTaskTimeoutMs = 60_000L,
    browserVisitedHosts = listOf("example.test"),
    uiMode = UiMode.GROUP,
    characterId = id(40),
    characters = listOf(Character(id = id(40), name = "Character")),
    deletedCharacterIds = setOf(id(41)),
    characterPersonas = listOf(CharacterPersona(id = id(42))),
    characterMemoryFileMigrated = setOf(id(40).toString()),
    stylePacks = listOf(StylePack(id = id(43))),
    characterMigrationState = CharacterMigrationState.DONE,
    characterMigrationPrompted = true,
    lastRunVersionCode = 209,
    characterRollbackVersion = 1,
    groupMembers = listOf(GroupMember(id = id(34), name = "member")),
    groups = listOf(Group(id = id(35), name = "group")),
    groupTags = listOf(Tag(id = id(36), name = "group tag")),
    pulse = PulseConfig(
        enableHeartbeat = true,
        conversationId = id(37),
        tasks = listOf(PulseTask(id = "stored-task", createdAt = 123))
    ),
)

private val STORED_KEYS = setOf(
    "last_compress_keep_recent_messages",
    "dynamic_color",
    "theme_id",
    "custom_themes",
    "display_setting",
    "network_setting",
    "developer_mode",
    "experimental_character_mode",
    "experimental_presence_next_check",
    "experimental_voice_call",
    "experimental_tavern_runtime",
    "experimental_plugin_system",
    "experimental_node_service",
    "experimental_mingli",
    "enable_tavern_mode",
    "tavern_mode_keep_tools",
    "tavern_presets",
    "tavern_global_scripts",
    "tavern_global_scripts_enabled",
    "tavern_preset_scripts",
    "tavern_third_party_disabled",
    "tavern_extension_settings",
    "tavern_selected_preset",
    "presence_tools_migrated",
    "shizuku_capabilities",
    "experimental_deepseek_web",
    "favorite_models",
    "chat_model",
    "fast_model",
    "fast_model_reasoning_level",
    "memory_model",
    "memory_model_reasoning_level",
    "translate_model",
    "enable_suggestion",
    "enable_auto_title",
    "image_generation_model",
    "title_prompt",
    "translation_prompt",
    "translate_thinking_budget",
    "translate_target_language",
    "suggestion_prompt",
    "ocr_model",
    "ocr_prompt",
    "enable_auto_compress",
    "auto_compress_threshold",
    "providers",
    "select_assistant",
    "assistants",
    "assistant_tags",
    "search_services",
    "search_common",
    "search_selected",
    "mcp_servers",
    "webdav_config",
    "s3_config",
    "upload_s3_config",
    "media_generation_providers",
    "tts_providers",
    "selected_tts_provider",
    "default_tts_playback_speed",
    "asr_providers",
    "selected_asr_provider",
    "web_server_enabled",
    "web_server_port",
    "web_server_jwt_enabled",
    "web_server_access_password",
    "web_server_localhost_only",
    "mode_injections",
    "lorebooks",
    "quick_messages",
    "backup_reminder_config",
    "sponsor_alert_dismissed_at",
    "compress_model",
    "compress_prompt",
    "group_compress_prompt",
    "memory_groups",
    "loading_animation_hint_dismissed",
    "browser_desktop_mode",
    "browser_tools_disabled",
    "browser_tool_timeout_ms",
    "browser_task_timeout_ms",
    "browser_visited_hosts",
    "ui_mode",
    "default_mode",
    "default_mode_chosen",
    "st_variables",
    "st_regex_scripts",
    "st_worldbook_budget_chars",
    "character_id",
    "characters",
    "deleted_character_ids",
    "character_personas",
    "character_memory_file_migrated",
    "character_style_packs",
    "character_migration_state",
    "character_migration_prompted",
    "last_run_version_code",
    "character_rollback_version",
    "group_members",
    "groups",
    "group_tags",
    "pulse_config",
)
