package me.rerere.rikkahub.data.ai

import me.rerere.rikkahub.data.datastore.SettingsStore
import me.rerere.rikkahub.data.st.runtime.TavernTurn
import me.rerere.rikkahub.data.st.runtime.TavernVariableStore
import me.rerere.rikkahub.data.st.runtime.TavernMacroStore
import me.rerere.rikkahub.data.st.runtime.TavernWorldInfoEvents
import me.rerere.rikkahub.data.st.runtime.StWorldInfoOutlets
import me.rerere.rikkahub.data.st.macro.VariableStores
import me.rerere.rikkahub.data.datastore.tavernActive
import me.rerere.ai.provider.BuiltInTools
import me.rerere.ai.provider.ModelAbility
import me.rerere.ai.provider.providers.isDeepSeekDialect
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import android.content.Context
import android.util.Log
import me.rerere.rikkahub.data.st.macro.CharacterMacroStorage
import me.rerere.rikkahub.data.ai.transformers.CharacterStTurn
import me.rerere.rikkahub.data.ai.transformers.TransformerContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import me.rerere.ai.agent.AgentHooks
import me.rerere.ai.agent.AgentRequest
import me.rerere.ai.agent.RetryPolicy
import me.rerere.ai.agent.StepRequest
import me.rerere.ai.agent.expandNotices
import me.rerere.ai.agent.withRetry
import me.rerere.ai.core.MessageRole
import me.rerere.ai.core.ReasoningLevel
import me.rerere.ai.core.Tool
import me.rerere.ai.provider.Model
import me.rerere.ai.provider.forProviderVideoInput
import me.rerere.ai.provider.ProviderManager
import me.rerere.ai.provider.ProviderSetting
import me.rerere.ai.provider.TextGenerationParams
import me.rerere.ai.provider.TextGenerationResult
import me.rerere.ai.provider.validateVideoInput
import me.rerere.ai.provider.withoutVideoParts
import me.rerere.rikkahub.data.model.isGroupChat
import me.rerere.ai.provider.providers.deepseekweb.DeepSeekWebGuard
import me.rerere.ai.ui.UIMessage
import me.rerere.ai.ui.UIMessagePart
import me.rerere.ai.ui.limitContext
import me.rerere.rikkahub.R
import me.rerere.rikkahub.data.ai.prompts.buildMemoryPrompt
import me.rerere.rikkahub.data.ai.prompts.buildReferenceMemoryPrompt
import me.rerere.rikkahub.data.ai.prompts.buildRowMemoryPrompt
import me.rerere.rikkahub.data.ai.tools.ChatToolFactory
import me.rerere.rikkahub.data.ai.tools.local.LocalToolOption
import me.rerere.rikkahub.data.ai.transformers.Base64ImageToLocalFileTransformer
import me.rerere.rikkahub.data.ai.transformers.DocumentAsPromptTransformer
import me.rerere.rikkahub.data.ai.transformers.InputMessageTransformer
import me.rerere.rikkahub.data.ai.transformers.GroupSpeakerTransformer
import me.rerere.rikkahub.data.ai.transformers.OcrTransformer
import me.rerere.rikkahub.data.ai.transformers.OutputMessageTransformer
import me.rerere.rikkahub.data.ai.transformers.PlaceholderTransformer
import me.rerere.rikkahub.data.ai.transformers.PresenceHistoryTransformer
import me.rerere.rikkahub.data.ai.transformers.PromptInjectionTransformer
import me.rerere.rikkahub.data.ai.transformers.RegexOutputTransformer
import me.rerere.rikkahub.data.ai.transformers.TemplateTransformer
import me.rerere.rikkahub.data.ai.transformers.ThinkTagTransformer
import me.rerere.rikkahub.data.ai.transformers.TimeReminderTransformer
import me.rerere.rikkahub.data.ai.transformers.applyCharacterInjections
import me.rerere.rikkahub.data.model.Character
import me.rerere.rikkahub.data.model.buildPromptModules
import me.rerere.rikkahub.data.ai.transformers.WorkspaceReminderTransformer
import me.rerere.rikkahub.data.ai.transformers.onGenerationFinish
import me.rerere.rikkahub.data.ai.transformers.transformThinkTags
import me.rerere.rikkahub.data.ai.transformers.transforms
import me.rerere.rikkahub.data.ai.transformers.visualTransforms
import me.rerere.rikkahub.data.datastore.Settings
import me.rerere.rikkahub.data.datastore.findProvider
import me.rerere.rikkahub.data.datastore.findModelById
import me.rerere.rikkahub.data.model.Assistant
import me.rerere.rikkahub.data.model.AssistantMode
import me.rerere.rikkahub.data.model.assistantMode
import me.rerere.rikkahub.data.model.canUseLorebooks
import me.rerere.rikkahub.data.model.characterMemoryScope
import me.rerere.rikkahub.data.model.findCharacter
import me.rerere.rikkahub.data.model.isDeletedCharacterChat
import me.rerere.rikkahub.data.model.Conversation
import me.rerere.rikkahub.data.model.MemoryFile
import me.rerere.rikkahub.data.model.RowMemory
import me.rerere.rikkahub.data.model.getAssistantOf
import me.rerere.rikkahub.data.model.getChatModelOf
import me.rerere.rikkahub.data.model.isPulseChat
import me.rerere.rikkahub.data.repository.MemoryRepository
import me.rerere.rikkahub.data.repository.WorkspaceRepository
import me.rerere.rikkahub.data.repository.memoryId
import me.rerere.rikkahub.service.pulse.PULSE_TURN_CONSTRAINT
import kotlin.time.Clock
import kotlin.uuid.Uuid

private const val TAG = "ChatRequestFactory"

/**
 * 一轮对话的请求上下文，按会话固定的配置解析一次。
 *
 * 正常对话和压缩用同一份上下文组装请求，系统提示词、工具定义、参数和 sessionId 都相同，
 * 压缩请求的前缀才能和上一轮对话一致，命中提示词缓存。
 */
class ChatTurnContext(
    val settings: Settings,
    val assistant: Assistant,
    val model: Model,
    val providerSetting: ProviderSetting,
    val conversationId: Uuid,
    val conversationSystemPrompt: String?,
    val workspaceCwd: String?,
    val memories: List<MemoryFile>,
    val tools: List<Tool>,
    val isGroupChat: Boolean = false,
    val rowMemories: List<RowMemory> = emptyList(),
    val pulseInstruction: String? = null,
    val referencedMemories: List<MemoryFile> = emptyList(),
    val character: Character? = null,
    val presenceToolsEnabled: Boolean = true,
    val voiceCall: Boolean = false,
    val runtimeExtensionsAllowed: Boolean = true,
) {
    internal var stTurn: CharacterStTurn? = null
    internal var tavernTurn: TavernTurn? = null
}

internal data class ChatTurnRoute(
    val assistant: Assistant,
    val model: Model?,
    val character: Character?,
    val memoryScope: String,
    val allowPhoneUse: Boolean,
)

/** Determine request-only identity and permissions without touching the persisted conversation. */
internal fun resolveChatTurnRoute(
    settings: Settings, conversation: Conversation, assistantOverride: Assistant? = null,
    mode: AssistantMode = conversation.assistantMode(settings), memoryScope: String? = null,
): ChatTurnRoute {
    check(!conversation.isDeletedCharacterChat(settings)) { "Character was deleted" }
    val base = assistantOverride ?: settings.getAssistantOf(conversation)
    val character = settings.findCharacter(conversation.assistantId).takeIf { mode == AssistantMode.ROLE }
    if (mode == AssistantMode.ROLE) check(character != null && base.id == conversation.assistantId) {
        "Invalid character conversation owner"
    }
    val model = if (assistantOverride == null) settings.getChatModelOf(conversation)
        else settings.findModelById(base.chatModelId ?: settings.chatModelId)
    return ChatTurnRoute(
        assistant = if (conversation.canUseLorebooks(settings)) base else base.copy(lorebookIds = emptySet()),
        model = model,
        character = character,
        memoryScope = if (character != null) characterMemoryScope(character.id) else memoryScope ?: base.memoryId,
        allowPhoneUse = assistantOverride == null && (mode == AssistantMode.WORK || character != null),
    )
}

/** 把会话变成发给模型的请求：系统提示词、上下文裁剪、输入输出转换都在这里 */
class ChatRequestFactory(
    private val context: Context,
    private val providerManager: ProviderManager,
    private val usageRecorder: UsageRecorder,
    private val chatToolFactory: ChatToolFactory,
    private val memoryRepository: MemoryRepository,
    templateTransformer: TemplateTransformer,
    workspaceRepository: WorkspaceRepository,
    private val macroStorage: CharacterMacroStorage,
    private val settingsStore: SettingsStore,
) {
    private val inputTransformers: List<InputMessageTransformer> = listOf(
        TimeReminderTransformer,
        PromptInjectionTransformer,
        PlaceholderTransformer,
        DocumentAsPromptTransformer,
        OcrTransformer,
        templateTransformer,
        WorkspaceReminderTransformer(workspaceRepository),
    )

    private val outputTransformers: List<OutputMessageTransformer> = listOf(
        ThinkTagTransformer,
        Base64ImageToLocalFileTransformer,
        RegexOutputTransformer,
    )

    /** 解析本轮的助手、模型、记忆和工具；MCP 服务名不合法时抛出 InvalidMcpServerNamesException */
    internal suspend fun createContext(
        settings: Settings,
        conversation: Conversation,
        assistantOverride: Assistant? = null,
        memoryScope: String? = null,
        pulseInstruction: String? = null,
        mode: AssistantMode = conversation.assistantMode(settings),
        presenceToolsEnabled: Boolean = true,
        voiceCall: Boolean = false,
        allowTavern: Boolean = true,
    ): ChatTurnContext {
        // 模型、思考级别、搜索、工具等以会话上固定的配置为准
        check(!conversation.isDeletedCharacterChat(settings)) { context.getString(R.string.character_deleted) }
        val route = resolveChatTurnRoute(settings, conversation, assistantOverride, mode, memoryScope)
        val assistant = route.assistant
        val roleOwned = route.character != null
        val resolvedMemoryScope = route.memoryScope
        val resolvedModel = route.model
            ?: throw IllegalStateException(context.getString(R.string.error_no_model_selected))
        val provider = resolvedModel.findProvider(settings.providers) ?: error(context.getString(R.string.error_provider_not_found))
        DeepSeekWebGuard.refusal(provider,
            conversation.currentMessages.lastOrNull { it.role == MessageRole.USER }?.toText().orEmpty())?.let { throw it }
        return ChatTurnContext(
            settings = settings,
            assistant = assistant,
            model = resolvedModel,
            providerSetting = provider,
            conversationId = conversation.id,
            conversationSystemPrompt = if (conversation.isPulseChat()) {
                "## Context\nCurrent local time: ${java.time.ZonedDateTime.now()} (${java.time.ZoneId.systemDefault().id})"
            } else conversation.customSystemPrompt.takeIf { assistantOverride == null },
            workspaceCwd = conversation.workspaceCwd,
            memories = if (assistant.enableMemory) memoryRepository.getFiles(resolvedMemoryScope) else emptyList(),
            rowMemories = if (assistant.enableMemory) memoryRepository.getRowMemories(resolvedMemoryScope) else emptyList(),
            referencedMemories = if (roleOwned && assistant.enableMemory) {
                val valid = settings.assistants.map { it.memoryId }.toSet() +
                    MemoryRepository.GLOBAL_MEMORY_ID + settings.memoryGroups.map { MemoryRepository.GROUP_MEMORY_PREFIX + it.id }
                settings.findCharacter(conversation.assistantId)?.referencedMemoryScopes.orEmpty()
                    .filter { it in valid && it != resolvedMemoryScope }.flatMap { memoryRepository.getFiles(it) }
            } else emptyList(),
            tools = chatToolFactory.createTools(
                settings = settings,
                assistant = assistant,
                model = resolvedModel,
                workspaceCwd = conversation.workspaceCwd,
                memoryScope = resolvedMemoryScope,
                conversationScopeAssistantId = if (assistantOverride == null && !conversation.isPulseChat()) assistant.id else null,
                conversationId = conversation.id,
                mode = mode,
                allowPhoneUse = route.allowPhoneUse,
                presenceToolsEnabled = presenceToolsEnabled,
                allowRuntimeExtensions = allowTavern && !voiceCall,
            ),
            isGroupChat = mode == AssistantMode.GROUP,
            pulseInstruction = resolvePulseInstruction(conversation, pulseInstruction),
            character = route.character,
            presenceToolsEnabled = presenceToolsEnabled,
            voiceCall = voiceCall && roleOwned,
            runtimeExtensionsAllowed = allowTavern && !voiceCall,
        ).also { turn ->
            val tavern = allowTavern && !voiceCall && settings.tavernActive && presenceToolsEnabled && mode in setOf(AssistantMode.WORK, AssistantMode.ROLE)
            if (tavern) {
                TavernVariableStore.ensureInitialized(context)
                TavernVariableStore.importLegacy(
                    settings.stVariables["global"].orEmpty(),
                    mapOf(conversation.id.toString() to settings.stVariables["conversation:${conversation.id}"].orEmpty()),
                )
                turn.tavernTurn = TavernTurn(settings, assistant, conversation.id.toString()) {
                    settingsStore.settingsFlow.value.tavernActive
                }
            }
            turn.stTurn = route.character?.let { CharacterStTurn(it, settings, conversation.id, macroStorage.registry, conversation.currentMessages,
                additionalScanText = { turn.tavernTurn?.scanText.orEmpty() },
                sharedVariables = if (tavern) VariableStores(TavernMacroStore(conversation.id.toString()), TavernMacroStore(null)) else null,
                onWorldbookLoaded = if (tavern) { books ->
                    turn.tavernTurn?.event(TavernWorldInfoEvents.EVENT_ENTRIES_LOADED,
                        TavernWorldInfoEvents.entriesLoadedPayload(emptyList(), books.flatMap { it.entries }))
                } else null,
                onWorldbookPass = if (tavern) { pass ->
                    turn.tavernTurn?.event(TavernWorldInfoEvents.EVENT_SCAN_DONE,
                        TavernWorldInfoEvents.scanDonePayload(
                            loopCount = pass.level + 1,
                            currentState = if (pass.level == 0) 0 else 1,
                            nextState = if (pass.nextLevel == null) -1 else 1,
                            newAll = pass.candidates, newSuccessful = pass.selected,
                            activatedEntries = pass.activated,
                            activatedText = pass.activated.joinToString("\n") { it.content },
                            sortedEntriesJson = TavernWorldInfoEvents.sortedEntriesJson(pass.sorted),
                            recursionLevel = pass.level, availableLevels = pass.availableLevels,
                            budget = pass.usedChars, overflowed = pass.overflowed,
                        ))
                } else null,
                onWorldbookScan = if (tavern) { _, scan ->
                    StWorldInfoOutlets.publish(conversation.id.toString(), scan.outlets)
                    turn.tavernTurn?.event("world_info_activated", TavernWorldInfoEvents.entryArray(
                        scan.byPosition.values.flatten().filterIsInstance<me.rerere.rikkahub.data.model.PromptInjection.RegexInjection>()
                    ).toString())
                } else null,
            ) }
        }
    }

    internal suspend fun flushCharacterVariables(conversationId: Uuid): Result<Unit> =
        macroStorage.registry.flushAtTurnEnd(setOf("global", "conversation:$conversationId"))

    internal fun applyCharacterRegex(message: UIMessage, settings: Settings, conversation: Conversation, isEdit: Boolean = false): UIMessage =
        me.rerere.rikkahub.data.ai.transformers.applyCharacterMessageRegex(message,
            settings.characters.firstOrNull { it.id == conversation.assistantId }.takeIf { conversation.canUseLorebooks(settings) },
            settings, isEdit, conversation.id.toString(), conversation.currentMessages, macroStorage.registry)

    /**
     * 本轮交给 runAgent 的请求和钩子。[messages] 的最后一条是助手消息时从它继续，否则新建一条助手消息。
     * [processingStatus] 用来显示 OCR 这类输入转换的进度；[takePendingParts] 取出要在请求模型前写进助手消息的通知。
     * [pauseAfterTools] 在一批工具执行完之后调用，返回 true 时这次运行以 Paused 结束。
     */
    fun createAgent(
        turn: ChatTurnContext,
        messages: List<UIMessage>,
        processingStatus: MutableStateFlow<String?>,
        finishTransform: (UIMessage) -> UIMessage = { it },
        takePendingParts: suspend () -> List<UIMessagePart> = { emptyList() },
        pauseAfterTools: (UIMessage) -> Boolean = { false },
    ): Pair<AgentRequest, AgentHooks> {
        // Approval resumption can start with existing tools, before prepareStep/finishStep run.
        messages.lastOrNull()?.let { validateDeepSeekWebToolCalls(turn.providerSetting, it) }
        val provider = providerManager.getProviderByType(turn.providerSetting)
        val outputTransformers = this.outputTransformers + listOfNotNull(turn.stTurn?.let { st ->
            object : OutputMessageTransformer {
                override suspend fun transform(ctx: TransformerContext, messages: List<UIMessage>) = messages.map(st::transformOutput)
            }
        })
        val request = AgentRequest(
            // Group usage stays on its messages but must not enter single-chat statistics.
            provider = if (turn.isGroupChat) provider else usageRecorder.wrap(
                provider,
                UsageTag(UsageSource.CHAT, turn.assistant.id, turn.conversationId),
            ),
            providerSetting = turn.providerSetting,
            messages = messages,
            tools = turn.tools,
            stream = turn.assistant.streamOutput,
            retry = turn.settings.retryPolicy(),
        )
        val hooks = object : AgentHooks {
            override suspend fun prepareStep(messages: List<UIMessage>): StepRequest {
                Log.i(TAG, "prepareStep: ${turn.model.id}")
                return buildStep(turn, messages, processingStatus)
            }

            override suspend fun previewStep(message: UIMessage, newPartsFrom: Int) =
                message.transformNewParts(newPartsFrom) {
                    it.visualTransforms(outputTransformers, context, turn.model, turn.assistant, turn.settings)
                }

            override suspend fun finishStep(message: UIMessage, newPartsFrom: Int): UIMessage {
                // AgentLoop turns tool exceptions into tool outputs. Refuse here, before execution,
                // so the app can show its persistent ErrorCard instead of silently swallowing it.
                validateDeepSeekWebToolCalls(turn.providerSetting, message)
                val finished = finishTransform(message.transformNewParts(newPartsFrom) {
                    it.transforms(outputTransformers, context, turn.model, turn.assistant, turn.settings)
                        .visualTransforms(outputTransformers, context, turn.model, turn.assistant, turn.settings)
                        .onGenerationFinish(outputTransformers, context, turn.model, turn.assistant, turn.settings)
                })
                return turn.tavernTurn?.finish(finished, newPartsFrom) ?: finished
            }

            override suspend fun pendingParts() = takePendingParts()

            override suspend fun shouldPause(message: UIMessage) = pauseAfterTools(message)
        }
        return request to hooks
    }

    /**
     * 生成压缩摘要。
     *
     * 请求按正常对话组装（系统提示词、工具定义、参数和 sessionId 都相同），只在末尾追加压缩指令，
     * 前缀与上一轮对话一致，可以命中提示词缓存，模型也能看到工具调用和结果。
     * 工具定义必须保留：它属于请求前缀，去掉或改动 tool_choice 都会让缓存失效。
     */
    suspend fun generateCompressionSummary(
        turn: ChatTurnContext,
        messages: List<UIMessage>,
        compressPrompt: String,
    ): String {
        // 组装请求要把全部历史过一遍输入转换器，长对话要算好几秒：不能放在调用方的主线程上，
        // 这段纯计算里也检查不到取消。放进独立的协程，调用方取消时 await 立刻返回、不用等它算完；
        // 没算完的那份同时被取消，在下一个挂起点停下，最迟在发出请求之前
        val work = CoroutineScope(Dispatchers.IO).async { requestCompressionSummary(turn, messages, compressPrompt) }
        return try {
            work.await()
        } finally {
            work.cancel()
        }
    }

    private suspend fun requestCompressionSummary(
        turn: ChatTurnContext,
        messages: List<UIMessage>,
        compressPrompt: String,
    ): String {
        val (requestMessages, params) = buildStep(turn, messages.withoutVideoParts(), tavernHooks = false)
        // 压缩指令不经过输入转换器，模板转换器会把其中的花括号当成模板语法
        val compressionMessages = requestMessages + UIMessage.user(compressPrompt)
        val budget = requireCompressionBudget(turn.model, compressionMessages, params.tools)
        val result = withRetry(
            policy = turn.settings.retryPolicy(),
            onRetry = { Log.w(TAG, "Compression request failed, retrying in ${it.delay}", it.cause) },
        ) {
            usageRecorder.wrap(
                providerManager.getProviderByType(turn.providerSetting),
                UsageTag(UsageSource.COMPRESSION, turn.assistant.id, turn.conversationId),
            ).generateText(
                providerSetting = turn.providerSetting,
                messages = compressionMessages,
                // Keep the complete prefix/history. The output cap must match the reserved budget.
                params = params.copy(maxTokens = budget.reserve),
            )
        }
        requireCompleteCompressionOutput(result)
        val summary = result.message.compressionSummaryOrNull()
            ?: error(context.getString(R.string.chat_page_compress_tool_call_response))
        return summary.ifBlank { error("Failed to generate compressed summary") }
    }

    /** Group compression retains its separately selected model and tiered prompt. */
    suspend fun generateGroupCompressionSummary(settings: Settings, conversationId: Uuid, prompt: String): String {
        val model = settings.findModelById(settings.compressModelId)
            ?: settings.findModelById(settings.chatModelId) ?: error(context.getString(R.string.error_no_model_selected))
        val provider = model.findProvider(settings.providers) ?: error(context.getString(R.string.error_provider_not_found))
        val messages = listOf(UIMessage.user(prompt))
        val budget = requireCompressionBudget(model, messages)
        val result = providerManager.getProviderByType(provider).generateText(
            providerSetting = provider, messages = messages,
            params = backgroundTextGenerationParams(model, conversationId).copy(maxTokens = budget.reserve),
        )
        requireCompleteCompressionOutput(result)
        return result.message.compressionSummaryOrNull()?.takeIf(String::isNotBlank)
            ?: error(context.getString(R.string.chat_page_compress_tool_call_response))
    }

    private fun requireCompleteCompressionOutput(result: TextGenerationResult) {
        check(!result.reachedOutputTokenLimit()) {
            context.getString(R.string.chat_page_compress_output_budget_exceeded)
        }
    }

    private fun requireCompressionBudget(
        model: Model,
        messages: List<UIMessage>,
        tools: List<Tool> = emptyList(),
    ): BackgroundRequestBudget {
        val budget = ContextBudget.measure(model, messages, tools)
        Log.i(TAG, "Compression budget: $budget")
        check(budget.fits) {
            context.getString(R.string.chat_page_compress_context_budget_exceeded,
                budget.inputTokens, budget.reserve, budget.limit)
        }
        return budget
    }

    /** 一步请求实际发出的消息和参数；正常对话和压缩共用，二者的请求前缀必须一致才能命中提示词缓存 */
    private suspend fun buildStep(
        turn: ChatTurnContext,
        messages: List<UIMessage>,
        processingStatus: MutableStateFlow<String?> = MutableStateFlow(null),
        contextMessageLimit: Int = turn.assistant.contextMessageLimit,
        tavernHooks: Boolean = true,
    ): StepRequest {
        val assistant = turn.assistant
        turn.stTurn?.captureHistory(messages)
        if (tavernHooks) turn.tavernTurn?.beforePrepare()
        val pluginPrompt = if (tavernHooks && turn.runtimeExtensionsAllowed && turn.settings.experimentalPluginSystem && turn.presenceToolsEnabled &&
            !turn.isGroupChat && turn.pulseInstruction == null && turn.assistant.id != me.rerere.rikkahub.data.model.PULSE_ASSISTANT_ID
        ) chatToolFactory.pluginPrompt() else ""
        val prompt = buildSystemPrompt(turn, messages) + if (pluginPrompt.isBlank()) "" else "\n\n$pluginPrompt"
        val clientContext = buildClientContext().takeIf { LocalToolOption.ClientContext in assistant.localTools }
        val latestReminder = usesLatestReminder(turn.providerSetting, turn.model.modelId)
        val requestMessages = buildList {
            val system = if (clientContext != null && !latestReminder)
                prompt + "\n\n" + clientContext.toSystemLine() else prompt
            if (system.isNotBlank()) {
                add(UIMessage.system(prompt = system).copy(isSynthetic = true))
            }
            val effectiveMessages = messages.forProviderVideoInput(turn.providerSetting)
            addAll((if (turn.isGroupChat) effectiveMessages else effectiveMessages.limitContext(contextMessageLimit)).withContinuationHint())
        }.let { applyCharacterInjections(it, turn.character, turn.settings.stylePacks, context.getString(R.string.character_style_heading)) }.transforms(
            transformers = if (turn.isGroupChat) {
                listOf(GroupSpeakerTransformer(
                    contextMessageLimit, context.getString(R.string.group_quote_reply_prefix)
                )) + inputTransformers
            } else {
                val roleTransformers = if (turn.character != null) {
                    listOf(PresenceHistoryTransformer) + inputTransformers
                } else inputTransformers
                turn.stTurn?.let { st -> roleTransformers.flatMap { transformer ->
                if (transformer === PromptInjectionTransformer) listOf(st, object : InputMessageTransformer {
                    override suspend fun transform(ctx: me.rerere.rikkahub.data.ai.transformers.TransformerContext, messages: List<UIMessage>) =
                        me.rerere.rikkahub.data.ai.transformers.transformMessages(messages, ctx.assistant.copy(lorebookIds = emptySet()), ctx.settings.modeInjections, emptyList())
                }) else listOf(transformer)
                } } ?: if (tavernHooks && turn.tavernTurn != null) roleTransformers.map { transformer ->
                    if (transformer !== PromptInjectionTransformer) transformer else object : InputMessageTransformer {
                        override suspend fun transform(ctx: TransformerContext, messages: List<UIMessage>): List<UIMessage> {
                            val books = ctx.settings.lorebooks.filter { it.enabled && it.id in ctx.assistant.lorebookIds }
                            turn.tavernTurn?.event(TavernWorldInfoEvents.EVENT_ENTRIES_LOADED,
                                TavernWorldInfoEvents.entriesLoadedPayload(books.flatMap { it.entries }, emptyList()))
                            val rows = me.rerere.rikkahub.data.ai.transformers.collectInjections(
                                messages, ctx.assistant, ctx.settings.modeInjections, ctx.settings.lorebooks,
                                turn.tavernTurn?.scanText.orEmpty(),
                            )
                            turn.tavernTurn?.event("world_info_activated", TavernWorldInfoEvents.entryArray(
                                rows.filterIsInstance<me.rerere.rikkahub.data.model.PromptInjection.RegexInjection>()
                            ).toString())
                            return me.rerere.rikkahub.data.ai.transformers.applyInjections(
                                messages, rows.sortedByDescending { it.priority }.groupBy { it.position })
                        }
                    }
                } else roleTransformers
            },
            context = context,
            model = turn.model,
            assistant = assistant,
            settings = turn.settings,
            processingStatus = processingStatus,
            workspaceCwd = turn.workspaceCwd,
        ).expandNotices()
        val finalMessages = if (tavernHooks) turn.tavernTurn?.prepare(requestMessages) ?: requestMessages else requestMessages
        validateVideoInput(turn.providerSetting, turn.model, finalMessages)
        val params = TextGenerationParams(
            model = turn.model,
            temperature = assistant.temperature,
            topP = assistant.topP,
            maxTokens = assistant.maxTokens,
            tools = turn.tools,
            reasoningLevel = assistant.reasoningLevel,
            customHeaders = buildList {
                addAll(assistant.customHeaders)
                addAll(turn.model.customHeaders)
            },
            customBody = buildList {
                addAll(assistant.customBodies)
                addAll(turn.model.customBodies)
            },
            sessionId = turn.conversationId.toString(),
            clientContext = clientContext.takeIf { latestReminder },
        )
        return StepRequest(finalMessages, params)
    }
}

/** Shared API prefix: keep persona, memory and every registered tool prompt intact. */
internal fun buildSystemPrompt(turn: ChatTurnContext, messages: List<UIMessage>): String = buildString {
    val assistant = turn.assistant
    val effectiveSystemPrompt = if (assistant.allowConversationSystemPrompt && !turn.conversationSystemPrompt.isNullOrBlank()) {
        turn.conversationSystemPrompt
    } else turn.character?.buildPromptModules(
        userNickname = turn.settings.characterPersonas.firstOrNull { it.id == turn.character.personaId }?.name
            ?.takeIf(String::isNotBlank) ?: turn.settings.displaySetting.userNickname,
        persona = turn.settings.characterPersonas.firstOrNull { it.id == turn.character.personaId }
            ?.let { listOf(it.name, it.description).filter(String::isNotBlank).joinToString("\n") }.orEmpty(),
    ) ?: assistant.systemPrompt
    if (effectiveSystemPrompt.isNotBlank()) append(effectiveSystemPrompt)
    appendPulseInstruction(this, turn.pulseInstruction)
    appendPresenceInstruction(this, turn.character, turn.presenceToolsEnabled)
    appendDeepSeekSearchConstraint(this, turn)
    if (turn.voiceCall && turn.character != null) {
        appendLine()
        appendLine(me.rerere.rikkahub.ui.pages.chat.VOICE_CALL_OUTPUT_RULES.trimIndent())
    }
    if (assistant.enableMemory) {
        appendLine()
        append(buildRowMemoryPrompt(turn.rowMemories))
        append(buildMemoryPrompt(turn.memories))
        append(buildReferenceMemoryPrompt(turn.referencedMemories))
    }
    turn.tools.forEach { tool ->
        appendLine()
        append(tool.systemPrompt(turn.model, messages))
    }
}

internal const val DEEPSEEK_NO_BUILTIN_SEARCH_INSTRUCTION =
    "【联网搜索】\n" +
        "本轮没有选择 DeepSeek 内置搜索。请求里的 deepseek_web_search 只是接口要求的声明，不要调用它，" +
        "也不要调用 deepseek_read_url 等其他 DeepSeek 服务端工具。\n" +
        "- 需要联网搜索时，只用 search_web 工具；需要读取网页时，只用 scrape_web 工具。\n" +
        "- 如果工具列表里没有 search_web / scrape_web，说明本轮未开启联网，直接按已有知识回答并如实说明无法联网。"

internal fun appendDeepSeekSearchConstraint(target: StringBuilder, turn: ChatTurnContext) {
    val model = turn.model
    if (BuiltInTools.Search in model.tools || turn.tools.isEmpty() || ModelAbility.TOOL !in model.abilities) return
    if (ModelAbility.REASONING !in model.abilities || turn.assistant.reasoningLevel == ReasoningLevel.OFF) return
    val url = when (val provider = turn.providerSetting) {
        is ProviderSetting.OpenAI -> provider.baseUrl
        is ProviderSetting.Claude -> provider.baseUrl
        is ProviderSetting.Google -> provider.baseUrl
        else -> return
    }
    if (!isDeepSeekDialect(url.toHttpUrlOrNull()?.host.orEmpty(), model.modelId)) return
    if (target.isNotEmpty()) target.appendLine().appendLine()
    target.append(DEEPSEEK_NO_BUILTIN_SEARCH_INSTRUCTION)
}

internal fun appendPresenceInstruction(target: StringBuilder, character: Character?, presenceToolsEnabled: Boolean) {
    if (character?.presence?.enabled != true) return
    if (target.isNotEmpty()) target.appendLine().appendLine()
    target.appendLine("【主动消息】")
    target.appendLine("历史里有些 assistant 消息前面标着「这条是你主动发起的」。")
    target.appendLine("那些是你自己按通知、媒体或屏幕状态主动说的话，不是用户问的；后续对话要接着它们说，不要当成无关内容或另一段对话。")
    if (!presenceToolsEnabled) return
    target.appendLine()
    target.append("""
        【当下感知】
        你有读取用户当下状态的能力：通知、正在播放的媒体、屏幕与前台应用、截屏识别。

        当用户的话涉及“现在 / 正在 / 刚刚 / 这首歌 / 在干嘛 / 看什么”等当下语境，
        而你不确定具体内容时，先调用对应的 presence_* 工具，再回答。

        - 不要直接反问“你在听什么”“你在做什么”；先查。
        - 查不到时，再说明工具返回的开关、权限或暂无内容等原因，不要编造。
        - 截屏只在用户明确要求查看屏幕时调用 presence_screenshot。
        - 感知数据只用于这一轮回答，不要写进记忆或工作区。
    """.trimIndent())
}

/** Manual Pulse chat uses the same framework guidance as scheduled turns. */
internal fun resolvePulseInstruction(conversation: Conversation, instruction: String?): String? =
    instruction ?: PULSE_TURN_CONSTRAINT.takeIf { conversation.isPulseChat() }

internal fun appendPulseInstruction(target: StringBuilder, instruction: String?) {
    instruction?.takeIf(String::isNotBlank)?.let {
        if (target.isNotEmpty()) {
            target.appendLine()
            target.appendLine()
        }
        target.append(it)
    }
}

private const val CONTINUATION_HINT =
    "The conversation history before this point was replaced by the summary above. " +
        "If a task was in progress, continue it from where it left off: do not reply to the summary itself, " +
        "and do not ask the user to repeat anything."

/**
 * 检查点后面不是用户消息时（一轮中途压缩，后面直接是助手的回复或什么都没有），告诉模型接着干活，
 * 否则它会把摘要当成用户发来的内容去回应。
 *
 * 按"后面不是用户消息"而不是"在末尾"判断：这一轮之后的请求里检查点仍然带着这段话，前缀不变，不影响提示词缓存。
 */
internal fun List<UIMessage>.withContinuationHint(): List<UIMessage> {
    val index = indexOfLast { it.isContextCheckpoint }
    if (index < 0 || getOrNull(index + 1)?.role == MessageRole.USER) return this
    val checkpoint = this[index]
    return toMutableList().also {
        it[index] = checkpoint.copy(parts = checkpoint.parts + UIMessagePart.Text(CONTINUATION_HINT))
    }
}

/** Incomplete output must never become a checkpoint hiding the full compressed range. */
internal fun TextGenerationResult.reachedOutputTokenLimit(): Boolean =
    finishReason?.lowercase() in setOf("length", "max_tokens", "max_output_tokens", "max_completion_tokens", "incomplete")

/**
 * 取出压缩请求回复里的摘要正文。
 *
 * 指令要求不调用工具，模型仍可能发起调用。这时附带的文本只是"我先看看文件"之类的说明，
 * 当成摘要保存会让之后的请求丢掉全部历史，所以返回 null 交给调用方报错。
 * 压缩请求不经过输出转换器，正文开头的 <think> 思考内容也要在这里剥掉，否则会存进摘要。
 */
internal fun UIMessage.compressionSummaryOrNull(): String? {
    if (getTools().isNotEmpty()) return null
    return listOf(this)
        .transformThinkTags(now = Clock.System.now(), generationFinished = true)
        .single()
        .toText()
        .trim()
}

/**
 * 输出转换只处理这一步新生成的 part：之前步骤的内容已经处理过，再处理一遍会让正则这类改写叠加，
 * 也能让每一步开头的 <think> 都被识别出来。
 */
internal suspend fun UIMessage.transformNewParts(
    newPartsFrom: Int,
    transform: suspend (List<UIMessage>) -> List<UIMessage>,
): UIMessage {
    val transformed = transform(listOf(copy(parts = parts.drop(newPartsFrom)))).single()
    return transformed.copy(parts = parts.take(newPartsFrom) + transformed.parts)
}

/** 标题、建议、记忆整理这类后台请求的参数：只带模型自己的自定义请求头和请求体 */
internal fun backgroundTextGenerationParams(
    model: Model,
    sessionId: Uuid,
    reasoningLevel: ReasoningLevel = ReasoningLevel.AUTO,
): TextGenerationParams = TextGenerationParams(
    model = model,
    reasoningLevel = reasoningLevel,
    customHeaders = model.customHeaders,
    customBody = model.customBodies,
    sessionId = sessionId.toString(),
)

internal fun Settings.retryPolicy() =
    if (networkSetting.enableAutoRetry) RetryPolicy.NETWORK else RetryPolicy.NONE
