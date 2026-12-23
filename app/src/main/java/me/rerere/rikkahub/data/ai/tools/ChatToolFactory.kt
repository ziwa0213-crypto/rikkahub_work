package me.rerere.rikkahub.data.ai.tools

import me.rerere.rikkahub.data.st.preset.SpresetCompat
import me.rerere.rikkahub.plugin.manager.PluginManager
import me.rerere.rikkahub.data.datastore.tavernActive
import me.rerere.rikkahub.data.model.WorkspaceOwnerScope
import me.rerere.rikkahub.data.ai.tools.local.MingliRunner
import me.rerere.rikkahub.data.ai.tools.local.createMingliTool
import me.rerere.rikkahub.data.ai.tools.local.createMingliGuideTool
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import android.content.Context
import android.util.Log
import kotlinx.serialization.json.jsonObject
import me.rerere.ai.core.Tool
import me.rerere.ai.provider.BuiltInTools
import me.rerere.ai.provider.Model
import me.rerere.ai.provider.ProviderSetting
import me.rerere.ai.provider.providers.deepseekweb.DeepSeekWebCapabilityRefusalException
import me.rerere.ai.provider.providers.deepseekweb.DeepSeekWebToolPolicy
import me.rerere.ai.ui.UIMessagePart
import me.rerere.rikkahub.data.ai.mcp.McpManager
import me.rerere.rikkahub.data.ai.tools.local.LocalTools
import me.rerere.rikkahub.data.ai.tools.local.LocalToolOption
import me.rerere.rikkahub.data.datastore.Settings
import me.rerere.rikkahub.data.datastore.findProvider
import me.rerere.rikkahub.data.files.FileFolders
import me.rerere.rikkahub.data.model.Assistant
import me.rerere.rikkahub.data.model.AssistantMode
import me.rerere.rikkahub.data.model.findCharacter
import me.rerere.rikkahub.data.repository.ConversationRepository
import me.rerere.rikkahub.data.repository.MemoryRepository
import me.rerere.rikkahub.data.repository.WorkspaceRepository
import me.rerere.rikkahub.data.repository.memoryId
import me.rerere.rikkahub.data.skills.SkillManager
import me.rerere.rikkahub.service.BackgroundShellManager
import me.rerere.rikkahub.service.shizuku.ShizukuBridge
import me.rerere.rikkahub.service.shizuku.ShizukuExecSession
import me.rerere.rikkahub.service.shizuku.ShizukuWorkspaceAccess
import me.rerere.workspace.WorkspaceShellStatus
import java.io.File
import kotlin.uuid.Uuid

private const val TAG = "ChatToolFactory"
private const val MAX_TOOL_OUTPUT_CHARS = 32 * 1024
private const val TOOL_OUTPUT_PREVIEW_CHARS = 4 * 1024

// 搜索结果的体积由用户设置的结果数决定，且结果列表 UI 与引用跳转都依赖完整的 JSON 结构，不参与截断
private val TOOLS_WITHOUT_OUTPUT_TRUNCATION = setOf("search_web", "read_notifications", "read_sms", "mingli", "mingli_guide")

internal fun shouldUseExternalWebSearch(assistant: Assistant, model: Model): Boolean {
    return assistant.enableWebSearch && BuiltInTools.Search !in model.tools
}

internal fun shouldOfferPhoneUse(allowedByMode: Boolean, model: Model, providers: List<ProviderSetting>): Boolean =
    allowedByMode && model.findProvider(providers, checkOverwrite = false) !is ProviderSetting.DeepSeekWeb &&
        model.findProvider(providers) !is ProviderSetting.DeepSeekWeb

internal fun permitsRuntimeExtensions(mode: AssistantMode, ordinary: Boolean, allowed: Boolean): Boolean =
    ordinary && allowed && (mode == AssistantMode.WORK || mode == AssistantMode.ROLE)

internal fun shouldOfferMingli(mode: AssistantMode, ordinary: Boolean, enabled: Boolean, options: List<LocalToolOption>): Boolean =
    ordinary && enabled && (mode == AssistantMode.WORK || mode == AssistantMode.ROLE) && LocalToolOption.Mingli in options

internal fun shouldOfferCharacterStyleNote(mode: AssistantMode, assistantId: Uuid, settings: Settings): Boolean =
    mode == AssistantMode.ROLE && settings.characters.any { it.id == assistantId }

internal fun shouldOfferPresenceTool(mode: AssistantMode, assistantId: Uuid, settings: Settings, presenceToolsEnabled: Boolean = true): Boolean =
    presenceToolsEnabled && mode == AssistantMode.ROLE && settings.findCharacter(assistantId)?.presence?.enabled == true

class InvalidMcpServerNamesException(val names: List<String>) :
    IllegalStateException("Invalid MCP server names: ${names.joinToString(", ")}")

/** Creates the complete tool set for one generation run, including approval resumption. */
class ChatToolFactory(
    private val plugins: PluginManager,
    private val context: Context,
    private val memoryRepository: MemoryRepository,
    private val conversationRepository: ConversationRepository,
    private val localTools: LocalTools,
    private val mcpManager: McpManager,
    private val skillManager: SkillManager,
    private val workspaceRepository: WorkspaceRepository,
    private val pulseTasks: me.rerere.rikkahub.data.repository.PulseTaskRepository,
    private val backgroundShellManager: BackgroundShellManager,
    private val settingsStore: me.rerere.rikkahub.data.datastore.SettingsStore,
) {
    internal suspend fun pluginPrompt(): String = plugins.prompts()

    internal suspend fun createTools(
        settings: Settings,
        assistant: Assistant,
        model: Model,
        workspaceCwd: String? = null,
        memoryScope: String? = null,
        conversationScopeAssistantId: Uuid? = assistant.id,
        conversationId: Uuid? = null,
        allowPhoneUse: Boolean = true,
        mode: AssistantMode = AssistantMode.WORK,
        presenceToolsEnabled: Boolean = true,
        allowRuntimeExtensions: Boolean = true,
    ): List<Tool> {
        val ordinaryExtensions = permitsRuntimeExtensions(mode, presenceToolsEnabled, allowRuntimeExtensions)
        val tavern = settings.tavernActive && ordinaryExtensions
        suspend fun presetTools(existingNames: Set<String>): List<Tool> {
            if (!tavern) return emptyList()
            val root = settings.tavernPresets[settings.tavernSelectedPreset] as? kotlinx.serialization.json.JsonObject
            return SpresetCompat.createDynamicTools(SpresetCompat.parse(root), existingNames) {
                val current = settingsStore.settingsFlow.value
                current.tavernActive && current.tavernSelectedPreset == settings.tavernSelectedPreset &&
                    current.tavernPresets[current.tavernSelectedPreset] == root
            }
        }
        if (tavern && !settings.tavernModeKeepTools) return applyApprovalMode(presetTools(emptySet()), assistant.toolApprovalMode)
        val actorStillBound: suspend () -> Boolean = {
            val latest = settingsStore.awaitLoaded()
            val bound = when (mode) {
                AssistantMode.ROLE -> latest.findCharacter(assistant.id)?.workspaceId
                AssistantMode.WORK -> latest.assistants.firstOrNull { it.id == assistant.id }?.workspaceId
                else -> null
            }
            bound != null && bound == assistant.workspaceId
        }
        val workspaceTools = createWorkspaceToolsIfReady(
            assistant.workspaceId?.toString(),
            workspaceCwd,
            allowedOwners = when (mode) {
                AssistantMode.PULSE -> setOf("pulse")
                AssistantMode.GROUP -> setOf(null, "group")
                AssistantMode.ROLE -> setOf(null, "character")
                AssistantMode.WORK -> setOf(null, "chat")
            },
            conversationId = conversationId,
            allowShizuku = allowsShizuku(mode, presenceToolsEnabled),
            actorStillBound = actorStillBound,
        )
        val tools = buildList {
            if (settings.experimentalPluginSystem && ordinaryExtensions) {
                addAll(plugins.tools())
                if (LocalToolOption.PluginAuthor in assistant.localTools) {
                    add(buildPluginAuthorTool(plugins) {
                        val latest = settingsStore.awaitLoaded()
                        val options = if (mode == AssistantMode.ROLE) latest.findCharacter(assistant.id)?.localTools
                            else latest.assistants.firstOrNull { it.id == assistant.id }?.localTools
                        latest.experimentalPluginSystem && LocalToolOption.PluginAuthor in options.orEmpty()
                    })
                }
            }
            if (allowsShizuku(mode, presenceToolsEnabled)) {
                addAll(buildShizukuTools(context, settingsStore, workspaceRepository, assistant.workspaceId?.toString(),
                    if (mode == AssistantMode.ROLE) setOf(null, "character") else setOf(null, "chat"), actorStillBound))
            }

            if (shouldOfferMingli(mode, ordinaryExtensions, settings.experimentalMingli, assistant.localTools)) {
                val enabled: suspend () -> Boolean = {
                    val latest = settingsStore.awaitLoaded()
                    val options = if (mode == AssistantMode.ROLE) latest.findCharacter(assistant.id)?.localTools
                        else latest.assistants.firstOrNull { it.id == assistant.id }?.localTools
                    latest.experimentalMingli && LocalToolOption.Mingli in options.orEmpty()
                }
                val runner = MingliRunner(context, workspaceRepository, assistant.workspaceId?.toString(),
                    if (mode == AssistantMode.ROLE) WorkspaceOwnerScope.CHARACTER else WorkspaceOwnerScope.CHAT) { enabled() && actorStillBound() }
                add(createMingliTool(runner::run))
                add(createMingliGuideTool { path ->
                    check(enabled()) { "Mingli disabled" }
                    withContext(Dispatchers.IO) { context.assets.open(path).bufferedReader().use { it.readText() } }
                })
            }

            if (shouldOfferCharacterStyleNote(mode, assistant.id, settings)) {
                add(me.rerere.rikkahub.data.ai.tools.local.buildCharacterStyleNoteTool(assistant.id, settingsStore))
            }
            if (shouldOfferPresenceTool(mode, assistant.id, settings, presenceToolsEnabled)) {
                addAll(me.rerere.rikkahub.data.ai.tools.local.buildAutomaticPresenceTools(assistant.id))
            }
            if (mode == AssistantMode.ROLE && presenceToolsEnabled) {
                if (LocalToolOption.PresenceNow in assistant.localTools) {
                    add(me.rerere.rikkahub.data.ai.tools.local.buildIndependentPresenceNow(assistant.id))
                }
                if (LocalToolOption.PresenceNotifications in assistant.localTools) {
                    add(me.rerere.rikkahub.data.ai.tools.local.buildIndependentPresenceNotifications(assistant.id))
                }
            }
            if (assistant.id == me.rerere.rikkahub.data.model.PULSE_ASSISTANT_ID) {
                if (settings.pulse.enableSelfPromptEdit) {
                    add(
                        me.rerere.rikkahub.data.ai.tools.pulse.updateHeartbeatPromptTool(settingsStore)
                    )
                }
                if (settings.pulse.enableNotificationReading) {
                    add(
                        me.rerere.rikkahub.data.ai.tools.pulse.readNotificationsTool(context, settingsStore)
                    )
                }
                if (settings.pulse.enableSmsReading) {
                    add(
                        me.rerere.rikkahub.data.ai.tools.pulse.readSmsTool(context, settingsStore)
                    )
                }
                if (settings.pulse.enableSmsSending) {
                    add(
                        me.rerere.rikkahub.data.ai.tools.pulse.sendSmsTool(context, settingsStore)
                    )
                }
            }
            if (assistant.id == me.rerere.rikkahub.data.model.PULSE_ASSISTANT_ID &&
                settings.pulse.enableScheduledTasks) {
                add(me.rerere.rikkahub.data.ai.tools.pulse.pulseTaskTool(pulseTasks))
            }
            if (assistant.enableMemory) {
                addAll(buildMemoryTools(memoryRepository, memoryScope ?: assistant.memoryId,
                    chronicles = assistant.id != me.rerere.rikkahub.data.model.PULSE_ASSISTANT_ID))
                // Register even for an empty store, so the first explicit request can be saved.
                if (mode !=
                    AssistantMode.ROLE) {
                    addAll(buildRowMemoryTools(memoryRepository, memoryScope ?: assistant.memoryId))
                }
            }
            if (shouldUseExternalWebSearch(assistant, model)) {
                addAll(createSearchTools(settings))
            }
            addAll(localTools.getTools(
                assistant.localTools,
                conversationId,
                allowShizuku = allowsShizuku(mode, presenceToolsEnabled),
                allowPhoneUse = shouldOfferPhoneUse(
                    allowPhoneUse &&
                        (mode == AssistantMode.WORK || mode == AssistantMode.ROLE),
                    model,
                    settings.providers
                )
            ))
            if (assistant.enableRecentChatsReference) {
                addAll(createConversationTools(
                    conversationRepository,
                    conversationScopeAssistantId,
                    pulse = assistant.id == me.rerere.rikkahub.data.model.PULSE_ASSISTANT_ID
                ))
            }
            addAll(workspaceTools)
            if (assistant.enabledSkills.isNotEmpty()) {
                addAll(
                    createSkillTools(
                        enabledSkills = assistant.enabledSkills,
                        allSkills = skillManager.listSkills(),
                    )
                )
            }

            val mcpTools = mcpManager.getAllAvailableTools(assistant)
            val invalidNames = mcpTools
                .map { it.second }
                .distinct()
                .filter { name -> name.isEmpty() || !name.all { it in 'a'..'z' || it in 'A'..'Z' || it in '0'..'9' } }
            if (invalidNames.isNotEmpty()) {
                throw InvalidMcpServerNamesException(invalidNames)
            }
            mcpTools.forEach { (serverId, serverName, tool) ->
                add(
                    Tool(
                        name = "mcp__${serverName}__${tool.name}",
                        description = tool.description ?: "",
                        parameters = { tool.inputSchema },
                        needsApproval = { tool.needsApproval },
                        execute = { mcpManager.callTool(serverId, tool.name, it.jsonObject) },
                    )
                )
            }
        }
        // 过长的输出存成文件让模型用 shell 按需读取；没有 shell 时模型读不到文件，只能原样返回
        val scoped = if (mode == AssistantMode.GROUP) tools.filterNot { it.name.startsWith("browser_") }
            else tools + presetTools(tools.map { it.name }.toSet())
        val deepSeekWeb = model.findProvider(settings.providers, checkOverwrite = false) as? ProviderSetting.DeepSeekWeb
        val allowed = if (deepSeekWeb != null) {
            val unlock = deepSeekWeb.unlock
            val allowedNames = DeepSeekWebToolPolicy.allowedNames(unlock)
            scoped.filter {
                it.name in allowedNames || (unlock.active.mcp && it.name.startsWith("mcp__", ignoreCase = true))
            }.map { tool ->
                val execute = tool.execute
                tool.copy(execute = { args ->
                    if (!DeepSeekWebToolPolicy.allows(tool.name, args.jsonObject, unlock)) {
                        throw DeepSeekWebCapabilityRefusalException(blockedToolName = tool.name)
                    }
                    execute(args)
                })
            }
        } else {
            scoped
        }
        // 截断后的文件落在本机 /tool_outputs，只有本地 Rootfs 工作区能再次读取。
        val canReadToolOutputs = workspaceTools.isNotEmpty() &&
            assistant.workspaceId?.let { workspaceRepository.getById(it.toString()) }?.capabilities()?.rootfs == true
        val prepared = if (!canReadToolOutputs) allowed else allowed.map(::withOutputTruncation)
        val modeTools = if (assistant.id == me.rerere.rikkahub.data.model.PULSE_ASSISTANT_ID) {
            me.rerere.rikkahub.data.ai.tools.pulse.applyPulseToolPolicy(prepared, settings.pulse)
        } else {
            prepared
        }
        return modeTools.map { tool ->
            // This Pulse-only tool is explicitly authorized by its two settings switches.
            if (assistant.id == me.rerere.rikkahub.data.model.PULSE_ASSISTANT_ID &&
                tool.name == "update_heartbeat_prompt") {
                tool
            } else {
                gateShizukuApproval(applyApprovalMode(listOf(tool), assistant.toolApprovalMode).single(), ShizukuBridge::enabled)
            }
        }
    }

    private fun withOutputTruncation(tool: Tool): Tool {
        if (tool.name in TOOLS_WITHOUT_OUTPUT_TRUNCATION) return tool
        val execute = tool.execute
        return tool.copy(execute = { truncateOutput(execute(it)) })
    }

    private fun truncateOutput(output: List<UIMessagePart>): List<UIMessagePart> {
        val textParts = output.filterIsInstance<UIMessagePart.Text>()
        val totalChars = textParts.sumOf { it.text.length }
        if (totalChars <= MAX_TOOL_OUTPUT_CHARS) return output

        val fileName = "${Uuid.random()}.txt"
        Log.i(TAG, "truncateOutput: saving $totalChars chars to $fileName")
        val fullText = textParts.joinToString("\n") { it.text }
        val outputDir = File(context.filesDir, FileFolders.TOOL_OUTPUTS).apply { mkdirs() }
        File(outputDir, fileName).writeText(fullText)

        return listOf(
            UIMessagePart.Text(
                buildString {
                    appendLine("[Tool output truncated: $totalChars characters total]")
                    appendLine("Full output saved to: /tool_outputs/$fileName")
                    appendLine("Use shell to read: `cat /tool_outputs/$fileName`")
                    appendLine("Use shell to search: `grep \"pattern\" /tool_outputs/$fileName`")
                    appendLine()
                    append(fullText.take(TOOL_OUTPUT_PREVIEW_CHARS))
                }
            )
        ) + output.filter { it !is UIMessagePart.Text }
    }

    private suspend fun createWorkspaceToolsIfReady(
        workspaceId: String?,
        cwd: String?,
        allowedOwners: Set<String?>? = null,
        conversationId: Uuid? = null,
        allowShizuku: Boolean = false,
        actorStillBound: suspend () -> Boolean = { false },
    ): List<Tool> {
        if (workspaceId.isNullOrBlank()) return emptyList()
        val workspace = workspaceRepository.getById(workspaceId) ?: return emptyList()
        if (allowedOwners != null && workspace.owner !in allowedOwners) {
            Log.w(TAG, "createWorkspaceToolsIfReady: skip workspace with wrong owner, workspace=$workspaceId")
            return emptyList()
        }
        if (workspace.shellStatus != WorkspaceShellStatus.READY.name) {
            // Pulse file access does not require a Linux environment; keep shell tools unavailable.
            if (workspace.owner == "pulse" && workspace.capabilities().localFiles) {
                return createWorkspaceTools(workspaceId, workspaceRepository, cwd)
                    .filter { it.name in setOf("workspace_read_file", "workspace_write_file", "workspace_edit_file") }
            }
            Log.d(
                TAG,
                "createWorkspaceToolsIfReady: skip workspace tools, workspace=$workspaceId, status=${workspace.shellStatus}"
            )
            return emptyList()
        }
        val bridgeFactory: (suspend () -> ShizukuExecSession?)? = if (allowShizuku && workspace.capabilities().localFiles &&
            "proot" in settingsStore.settingsFlow.value.shizukuCapabilities) {
            {
                if (!ShizukuBridge.enabled("proot") || !actorStillBound()) null else {
                    val root = workspaceRepository.withBoundLocalFiles(workspace) { it }
                    val access = ShizukuWorkspaceAccess(context, workspaceRepository, workspace, actorStillBound, root)
                    ShizukuExecSession.open(context.cacheDir,
                        authorize = { ShizukuBridge.enabled("proot") && actorStillBound() },
                        execute = access::executeFromShell,
                    )
                }
            }
        } else null
        return createWorkspaceTools(workspaceId, workspaceRepository, cwd, conversationId, backgroundShellManager, bridgeFactory)
    }
}
