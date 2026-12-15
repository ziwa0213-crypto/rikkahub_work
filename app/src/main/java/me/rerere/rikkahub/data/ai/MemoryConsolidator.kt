package me.rerere.rikkahub.data.ai

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.single
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.withContext
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import me.rerere.ai.agent.AgentEvent
import me.rerere.ai.agent.AgentFinishReason
import me.rerere.ai.agent.AgentHooks
import me.rerere.ai.agent.AgentRequest
import me.rerere.ai.agent.StepRequest
import me.rerere.ai.agent.runAgent
import me.rerere.ai.core.MessageRole
import me.rerere.ai.core.ReasoningLevel
import me.rerere.ai.provider.Model
import me.rerere.ai.provider.ModelAbility
import me.rerere.ai.provider.ProviderManager
import me.rerere.ai.provider.ProviderSetting
import me.rerere.ai.provider.providers.deepseekweb.DeepSeekWebCapabilityRefusalException
import me.rerere.ai.ui.UIMessage
import me.rerere.common.android.Logging
import me.rerere.rikkahub.data.ai.tools.MemoryToolNames
import me.rerere.rikkahub.data.ai.tools.buildMemoryTools
import me.rerere.rikkahub.data.ai.tools.createMemoryConversationTools
import me.rerere.rikkahub.data.ai.tools.dialogueMessages
import me.rerere.rikkahub.data.ai.tools.memoryWritePath
import me.rerere.rikkahub.data.datastore.Settings
import me.rerere.rikkahub.data.datastore.SettingsStore
import me.rerere.rikkahub.data.datastore.findModelById
import me.rerere.rikkahub.data.datastore.findProvider
import me.rerere.rikkahub.data.db.dao.MemoryConsolidationDAO
import me.rerere.rikkahub.data.db.entity.MemoryConsolidationEntity
import me.rerere.rikkahub.data.model.Assistant
import me.rerere.rikkahub.data.model.Conversation
import me.rerere.rikkahub.data.model.MemoryFile
import me.rerere.rikkahub.data.model.GROUP_CHAT_ASSISTANT_ID
import me.rerere.rikkahub.data.model.PULSE_ASSISTANT_ID
import me.rerere.rikkahub.data.model.findCharacter
import me.rerere.rikkahub.data.model.getChatModelOf
import me.rerere.rikkahub.data.model.isPulseChat
import me.rerere.rikkahub.data.model.isGroupChat
import me.rerere.rikkahub.data.model.toInputAssistant
import me.rerere.rikkahub.data.model.toAssistant
import me.rerere.rikkahub.data.repository.ConversationRepository
import me.rerere.rikkahub.data.repository.MemoryRepository
import me.rerere.rikkahub.data.repository.memoryId
import kotlin.uuid.Uuid

private const val TAG = "MemoryConsolidator"

private const val MAX_STEPS = 32
private const val MAX_CONVERSATIONS_PER_RUN = 8

// 找待整理的对话时最多读这么多个候选：每个都要把消息读出来，刚开启记忆时候选可能有几百个
private const val MAX_SCANNED_CONVERSATIONS = 100
private const val PULSE_MAX_SCANNED_CONVERSATIONS = 50
private const val MAX_TURNS_PER_CONVERSATION = 12

// 更早的对话不再补整理：刚开启记忆或导入了一批旧对话时，不该把整段历史都交给模型
private const val PENDING_WINDOW_MS = 7L * 24 * 60 * 60 * 1000

/**
 * 后台记忆整理：把各个对话里上次整理之后新增的轮次交给一个只带记忆工具和对话查询工具的 agent，
 * 由它决定哪些事实值得长期保存。
 *
 * 主对话默认不写记忆，只在用户明确要求时才写；日常的积累都靠这里。
 * 什么时候整理由 [MemoryConsolidationScheduler] 决定。
 */
class MemoryConsolidator(
    private val providerManager: ProviderManager,
    private val usageRecorder: UsageRecorder,
    private val memoryRepository: MemoryRepository,
    private val conversationRepo: ConversationRepository,
    private val consolidationDao: MemoryConsolidationDAO,
    private val settingsStore: SettingsStore,
) : MemoryConsolidationWorker {
    private val scanPages = MemoryScanPages()

    override suspend fun pendingOf(conversation: Conversation): PendingMemoryConversation? =
        withContext(Dispatchers.IO) {
            val settings = settingsStore.awaitLoaded()
            if (conversation.isGroupChat()) {
                val group = settings.groups.firstOrNull { it.enableMemory && conversation.id in it.conversationIds }
                    ?: return@withContext null
                val pending = loadPendingTurns(conversation, characterMode = true)
                return@withContext pending.takeIf { it.totalTurns > 0 }?.let {
                    PendingMemoryConversation(conversation.id,
                        MemoryRepository.scopeOfChatGroup(group.id, conversation.id), it.totalTurns,
                        retryOnFailure = true)
                }
            }
            val assistant = settings.memoryConsolidationAssistants()
                .firstOrNull { it.id == conversation.assistantId } ?: return@withContext null
            val pending = loadPendingTurns(conversation, characterMode = settings.findCharacter(assistant.id) != null)
            if (pending.totalTurns == 0) {
                null
            } else {
                PendingMemoryConversation(
                    conversationId = conversation.id,
                    memoryId = assistant.memoryId,
                    turns = pending.totalTurns,
                    automatic = assistant.autoConsolidateMemory,
                    retryOnFailure = !conversation.isPulseChat(),
                )
            }
        }

    override suspend fun memoryIdsWithUpdates(): List<String> = withContext(Dispatchers.IO) {
        val settings = settingsStore.awaitLoaded()
        val assistants = settings.memoryConsolidationAssistants()
        val updated = consolidationDao.getAssistantIdsWithUpdatedConversations(
            assistantIds = assistants.map { it.id.toString() },
            since = 0,
        ).toSet()
        val groups = settings.groups.filter { it.enableMemory }.flatMap { group ->
            group.conversationIds.map { MemoryRepository.scopeOfChatGroup(group.id, it) }
        }
        (assistants.filter { it.id.toString() in updated }.map { it.memoryId } + groups).distinct()
    }

    override suspend fun findPending(memoryId: String): List<PendingMemoryConversation> =
        withContext(Dispatchers.IO) {
            val settings = settingsStore.awaitLoaded()
            val groupIds = settings.groups.filter { it.enableMemory }.flatMap { group ->
                group.conversationIds.filter { MemoryRepository.scopeOfChatGroup(group.id, it) == memoryId }
            }
            if (memoryId.startsWith(MemoryRepository.GROUP_CHAT_MEMORY_PREFIX)) {
                return@withContext groupIds.mapNotNull { id -> conversationRepo.getConversationById(id)?.let { pendingOf(it) } }
            }
            val assistants = settings.memoryConsolidationAssistants()
                .filter { it.memoryId == memoryId }
            // 开着和关了自动整理的助手分开找：混在一起截断的话，关了的助手的对话一直不整理、一直排在前面，
            // 会把要自动整理的对话挤掉
            val groups = assistants.partition { it.autoConsolidateMemory }.toList().filter { it.isNotEmpty() }
            groups.flatMap { group ->
                findPendingOf(group.map { it.id.toString() }, MAX_SCANNED_CONVERSATIONS / groups.size)
            }
        }

    private suspend fun findPendingOf(assistantIds: List<String>, pageSize: Int): List<PendingMemoryConversation> {
        val started = System.nanoTime()
        val candidates = if (assistantIds == listOf(PULSE_ASSISTANT_ID.toString())) {
            consolidationDao.getRecentUpdatedConversationIds(assistantIds,
                System.currentTimeMillis() - PENDING_WINDOW_MS, PULSE_MAX_SCANNED_CONVERSATIONS)
        } else {
            scanPages.next(assistantIds.sorted().joinToString(","), pageSize) { offset ->
                consolidationDao.getUpdatedConversationIds(assistantIds, 0, pageSize, offset)
            }
        }
        val result = collectPending(candidates, limit = MAX_CONVERSATIONS_PER_RUN) { id ->
            conversationRepo.getConversationById(Uuid.parse(id))?.let { pendingOf(it) }
        }
        Logging.log(TAG, "scan candidates=${candidates.size} pending=${result.size} elapsedMs=${(System.nanoTime() - started) / 1_000_000}")
        return result
    }

    override suspend fun markConsolidated(conversation: Conversation) {
        withContext(Dispatchers.IO) {
            val through = if (conversation.isPulseChat()) maxOf(System.currentTimeMillis(), conversation.updateAt.toEpochMilli())
            else conversation.dialogueMessages().filterNot { it.isSynthetic || it.isContextCheckpoint }
                .maxOfOrNull { it.createdAt.toInstant(TimeZone.currentSystemDefault()).toEpochMilliseconds() } ?: 0L
            advance(conversation.id, through)
        }
    }

    override suspend fun pendingCompressed(conversationId: Uuid, throughTime: Long): PendingMemoryConversation? {
        val conversation = conversationRepo.getConversationById(conversationId) ?: return null
        if (conversation.isPulseChat()) return null
        val range = loadPendingTurns(conversation, characterMode = false, throughTime = throughTime)
        if (range.totalTurns == 0) return null
        return pendingOf(conversation)?.copy(throughTime = throughTime)
    }

    override suspend fun consolidateThrough(memoryId: String, conversationIds: Set<Uuid>, fullReview: Boolean,
        throughTimes: Map<Uuid, Long>): MemoryConsolidationRun? = withContext(Dispatchers.IO) {
        consolidateStore(memoryId, conversationIds, fullReview, throughTimes)
    }

    override suspend fun consolidate(
        memoryId: String,
        conversationIds: Set<Uuid>,
        fullReview: Boolean,
    ): MemoryConsolidationRun? = withContext(Dispatchers.IO) {
        try {
            consolidateStore(memoryId, conversationIds, fullReview)
        } catch (e: CancellationException) {
            throw e
        } catch (e: BackgroundContextBudgetExceeded) {
            Logging.log(TAG, "consolidate $memoryId: skipped before next request; ${e.budget}")
            // Use the scheduler's existing failure latch: a null result would re-arm its idle timer.
            throw e
        } catch (e: Exception) {
            Logging.log(TAG, "consolidate $memoryId: $e")
            throw e
        }
    }

    private suspend fun consolidateStore(
        memoryId: String,
        conversationIds: Set<Uuid>,
        fullReview: Boolean,
        throughTimes: Map<Uuid, Long> = emptyMap(),
    ): MemoryConsolidationRun? {
        val settings = settingsStore.awaitLoaded()
        val group = settings.groups.firstOrNull { group -> group.enableMemory &&
            group.conversationIds.any { MemoryRepository.scopeOfChatGroup(group.id, it) == memoryId } }
        val groupConversationIds = group?.conversationIds.orEmpty()
            .filter { MemoryRepository.scopeOfChatGroup(group!!.id, it) == memoryId }.toSet()
        val assistants = if (group != null) listOf(group.toInputAssistant())
        else settings.memoryConsolidationAssistants().filter { it.memoryId == memoryId }
        if (assistants.isEmpty()) return null
        val assistantIds = assistants.map { it.id }.toSet()
        val characterMode = assistants.any { settings.findCharacter(it.id) != null }
        val groupMode = group != null
        val legacy = assistants.all { it.id == PULSE_ASSISTANT_ID }

        val batches = conversationIds
            .mapNotNull { conversationRepo.getConversationById(it) }
            .filter { it.assistantId in assistantIds && (!groupMode || it.id in groupConversationIds) }
            .let { if (legacy) it.sortedByDescending { it.updateAt } else it.sortedBy { it.createAt } }
            .mapNotNull { conversation ->
                val pending = loadPendingTurns(conversation, characterMode, throughTimes[conversation.id])
                check(pending.totalTurns == 0 || pending.turns.isNotEmpty()) {
                    "Too many inseparable equal-time turns; progress retained for a later/manual review."
                }
                if (pending.turns.isEmpty()) {
                    null
                } else {
                    MemoryConsolidationBatch(
                        conversation = conversation,
                        pending = pending,
                        summary = if (characterMode || groupMode) {
                            conversation.dialogueMessages()
                                .lastOrNull { it.isContextCheckpoint }?.toText().orEmpty()
                        } else {
                            ""
                        },
                    )
                }
            }
            .take(MAX_CONVERSATIONS_PER_RUN)
        val files = memoryRepository.getFiles(memoryId)
        // Read-only context for deduplication; the organizer still has file-store tools only.
        val rowMemories = if (characterMode || groupMode) {
            emptyList()
        } else {
            memoryRepository.getRowMemories(memoryId)
        }
        // 没有新的轮次时，只有手动清理且记忆库里有东西才值得调用模型
        if (batches.isEmpty() && (!fullReview || files.isEmpty())) {
            val reached = throughTimes.mapNotNull { (id, target) ->
                val actual = consolidationDao.getConsolidatedAt(id.toString()) ?: 0L
                (id to actual).takeIf { actual >= target }
            }.toMap()
            return if (reached.isEmpty()) null else MemoryConsolidationRun(memoryId,
                System.currentTimeMillis(), fullReview, consolidatedThrough = reached)
        }

        val (model, reasoningLevel) = settings.consolidationModel(
            batches.firstOrNull()?.conversation,
            assistants.first()
        )
            ?: error("No model available")
        val providerSetting = model.findProvider(settings.providers) ?: error("Provider not found")
        // New upstream background agent must not bypass the fork's read-only provider boundary.
        if (providerSetting is ProviderSetting.DeepSeekWeb) {
            throw DeepSeekWebCapabilityRefusalException(blockedToolName = "memory_write")
        }
        // 自动整理只增改；删文件只在用户手动要求清理整个记忆库时才允许
        var readTokenBudget = Int.MAX_VALUE
        var readBudgetFailure: BackgroundContextBudgetExceeded? = null
        val tools = buildMemoryTools(memoryRepository, memoryId, chronicles = !legacy)
            .filter { (fullReview || it.name != MemoryToolNames.DELETE) && (!legacy || it.name != MemoryToolNames.OUTLINE) } +
            createMemoryConversationTools(conversationRepo, assistantIds, if (groupMode) groupConversationIds else null,
                segmentedRead = !legacy, readTokenBudget = { readTokenBudget },
                onReadBudgetExceeded = { readBudgetFailure = it })
        val plan = planMemoryConsolidation(model, tools, files, rowMemories, batches, fullReview, characterMode, groupMode, legacy)
        Logging.log(TAG, "consolidate $memoryId: ${plan.budget}; batches=${plan.batches.size}; limits=${plan.limits}")
        if (!plan.budget.fits) {
            Logging.log(TAG, "consolidate $memoryId: skipped; fixed context and minimum transcript exceed budget")
            throw BackgroundContextBudgetExceeded(plan.budget)
        }
        // 整次整理的每一步用同一个会话 ID，服务端才能命中前面几步的缓存
        val params = backgroundTextGenerationParams(model, Uuid.random(), reasoningLevel)
            .copy(maxTokens = plan.budget.reserve)
        val hooks = object : AgentHooks {
            override suspend fun prepareStep(messages: List<UIMessage>): StepRequest {
                val requestMessages = memoryConsolidationMessages(messages, model, tools, fullReview, characterMode, groupMode, legacy)
                val budget = ContextBudget.requireFits(model, requestMessages, tools)
                Logging.log(TAG, "consolidate $memoryId step: $budget")
                return StepRequest(messages = requestMessages, params = params)
            }
        }

        val finished = runAgent(
            request = AgentRequest(
                provider = usageRecorder.wrap(
                    providerManager.getProviderByType(providerSetting),
                    UsageTag(UsageSource.MEMORY),
                ),
                providerSetting = providerSetting,
                messages = plan.messages,
                tools = tools,
                stream = false,
                maxSteps = MAX_STEPS,
                retry = settings.retryPolicy(),
            ),
            hooks = hooks,
        ).onEach { event ->
            // AgentLoop converts tool exceptions into tool outputs. Re-throw budget refusal
            // outside the tool boundary so it cannot be mistaken for a completed empty read.
            readBudgetFailure?.let { throw it }
            if (!legacy && event is AgentEvent.MessageUpdated) {
                // Includes every prior tool output, even multiple reads within the same model step.
                val budget = ContextBudget.measure(model,
                    memoryConsolidationMessages(plan.messages + event.message, model, tools, fullReview,
                        characterMode, groupMode, legacy), tools)
                if (!budget.fits) throw BackgroundContextBudgetExceeded(budget)
                readTokenBudget = (budget.limit - budget.reserve - budget.inputTokens - 128).coerceAtLeast(0)
            }
        }.filterIsInstance<AgentEvent.Finished>().single()
        if (finished.reason == AgentFinishReason.StepLimitReached) {
            Logging.log(TAG, "consolidate $memoryId: stopped after $MAX_STEPS steps")
            check(legacy) { "Memory organization did not finish; progress retained." }
        }
        check(legacy || finished.reason == AgentFinishReason.Completed) {
            "Memory organization did not complete; progress retained."
        }

        val steps = finished.message.getTools()
        val touched = steps.mapNotNull { it.memoryWritePath() }
            .map { MemoryFile.normalizePath(it) ?: it }
            .distinct()
        if (!legacy && plan.batches.sumOf { batch -> batch.pending.turns.sumOf { turn ->
            turn.messages.sumOf { it.value.toText().length }
        } } >= 200 && touched.isEmpty()) {
            error("Nontrivial original transcript produced no successful memory write; progress retained.")
        }

        // 生成中途失败会抛出，走不到这里：进度不推进，下次连同新的轮次一起重试
        val advanced = plan.batches.filter { batch ->
            batch.pending.consolidatedThrough?.let { advance(batch.conversation.id, it) } == true
        }

        val remaining = memoryRepository.getFiles(memoryId).associateBy { it.path }
        return MemoryConsolidationRun(
            memoryId = memoryId,
            finishedAt = System.currentTimeMillis(),
            fullReview = fullReview,
            changedPaths = touched.filter { it in remaining },
            deletedPaths = touched.filterNot { it in remaining },
            titles = touched.mapNotNull { path -> remaining[path]?.let { path to it.title } }.toMap(),
            advancedConversations = advanced.map { it.conversation.id }.toSet(),
            consolidatedThrough = advanced.associate { it.conversation.id to it.pending.consolidatedThrough!! },
            error = if (!legacy && advanced.size != plan.batches.size) "Memory progress could not be saved; pending originals retained." else null,
        )
    }

    private suspend fun loadPendingTurns(conversation: Conversation, characterMode: Boolean, throughTime: Long? = null): PendingMemoryTurns {
        val messages = conversation.dialogueMessages()
        if (!conversation.isPulseChat()) {
            return pendingOriginalMemoryTurns(messages, consolidationDao.getConsolidatedAt(conversation.id.toString()) ?: 0L,
                throughTime ?: Long.MAX_VALUE)
        }
        val includeAutonomousReplies = conversation.isPulseChat()
        val consolidatedAt = consolidationDao.getConsolidatedAt(conversation.id.toString())
            // 第一次见到这个对话：定下从哪里开始整理并记下来，这之后的轮次一轮都不会被跳过
            ?: initialMemoryProgress(
                messages,
                includeAutonomousReplies = includeAutonomousReplies,
                characterMode = characterMode
            )
                .also { advance(conversation.id, it) }
        val pending = pendingMemoryTurns(
            messages = messages,
            updatedAt = conversation.updateAt.toEpochMilli(),
            consolidatedAt = consolidatedAt,
            includeAutonomousReplies = includeAutonomousReplies,
        )
        // 没有新的轮次（比如只是重新生成了回复）也推进进度，免得每次扫描都把它读出来
        if (pending.turns.isEmpty()) pending.consolidatedThrough?.let { advance(conversation.id, it) }
        return pending
    }

    // 返回进度是否写进去了
    private suspend fun advance(conversationId: Uuid, consolidatedAt: Long): Boolean = try {
        val previous = consolidationDao.getConsolidatedAt(conversationId.toString()) ?: 0L
        consolidationDao.upsert(MemoryConsolidationEntity(conversationId.toString(), maxOf(previous, consolidatedAt)))
        true
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        // 对话在整理期间被删掉时外键约束会拒绝写入
        Logging.log(TAG, "advance $conversationId: $e")
        false
    }
}

/** Role and Pulse remain outside the assistant library and use their own file buckets. */
internal fun Settings.memoryConsolidationAssistants(): List<Assistant> =
    assistants.filter { it.enableMemory && it.id != PULSE_ASSISTANT_ID } +
        characters.filter { it.enableMemory }.map { it.toAssistant(this) } +
        listOfNotNull(pulse.toAssistant(this).takeIf { it.enableMemory })

// 依次用记忆整理模型、快速模型，推理强度跟着用上的那个；整理要调用工具，都不支持时退回对话模型
private fun Settings.consolidationModel(
    conversation: Conversation?,
    assistant: Assistant,
): Pair<Model, ReasoningLevel>? {
    fun toolModel(id: Uuid?) = id?.let { findModelById(it) }?.takeIf { ModelAbility.TOOL in it.abilities }
    val (model, reasoningLevel) = toolModel(memoryModelId)?.let { it to memoryModelReasoningLevel }
        ?: toolModel(fastModelId)?.let { it to fastModelReasoningLevel }
        ?: (conversation?.let { getChatModelOf(it) } ?: findModelById(assistant.chatModelId ?: chatModelId))
            ?.let { it to fastModelReasoningLevel }
        ?: return null
    return model.copy(tools = emptySet()) to reasoningLevel
}

/**
 * 依次检查 [candidates]，收集前 [limit] 个确实有待整理轮次的。
 *
 * 数量上限要在确认之后才算：候选是按更新时间粗筛的，重新生成过回复、最后一轮没结束的对话都在里面，
 * 先截断再确认的话，排在它们后面真正有新轮次的对话会一直轮不到。
 */
internal suspend fun <T> collectPending(
    candidates: List<T>,
    limit: Int,
    check: suspend (T) -> PendingMemoryConversation?,
): List<PendingMemoryConversation> {
    val found = mutableListOf<PendingMemoryConversation>()
    for (candidate in candidates) {
        if (found.size >= limit) break
        check(candidate)?.let(found::add)
    }
    return found
}

/**
 * 一轮对话通常以用户消息开始；脉搏还可包含独立的自动回复。位置始终来自原始对话。
 * 空闲时的运行时通知也存成用户消息，同样单独成一轮。
 */
internal class MemoryTurn(val messages: List<IndexedValue<UIMessage>>) {
    val position: Int get() = messages.first().index
    val anchorMessage: UIMessage get() = messages.first().value

    // 回复还没出来，或者停在等待工具审批上
    val isFinished: Boolean
        get() = messages.last().value.let { last ->
            last.role == MessageRole.ASSISTANT && last.getTools().all { it.isExecuted }
        }
}

internal class PendingMemoryTurns(
    /** 这次要整理的轮次，积压多时只是最早的一批 */
    val turns: List<MemoryTurn>,
    /** 还没整理的总轮数，不小于 [turns] 的数量 */
    val totalTurns: Int,
    /** 整理完 [turns] 后进度应推进到的时间，没有可推进的内容时为 null */
    val consolidatedThrough: Long?,
    val originalRange: Boolean = false,
)

// 按用户消息切成轮；压缩检查点是模型写的摘要，不是用户说的话。
// 通知单独成一轮，没有用户文字所以不会交给整理器；并进上一轮的话，没等到回复的通知会让上一轮一直算没结束
internal fun memoryMessagesSinceCheckpoint(messages: List<UIMessage>): List<IndexedValue<UIMessage>> {
    val start = messages.indexOfLast { it.isContextCheckpoint } + 1
    return messages.withIndex().drop(start).filterNot { it.value.isContextCheckpoint }
}

private fun memoryTurnsOf(messages: List<UIMessage>, includeAutonomousReplies: Boolean): List<MemoryTurn> {
    val indexed = memoryMessagesSinceCheckpoint(messages)
    // Pulse persists automatic replies without the temporary trigger. The first reply after a user
    // belongs to that manual turn; each further assistant message is a separate automatic turn.
    // Tool steps already live inside one UIMessage. Never insert a synthetic user into history.
    val starts = indexed.indices.filter { index ->
        indexed[index].value.role == MessageRole.USER ||
            (includeAutonomousReplies && indexed[index].value.role == MessageRole.ASSISTANT &&
                (index == 0 || indexed[index - 1].value.role == MessageRole.ASSISTANT))
    }
    return starts.mapIndexed { i, start ->
        MemoryTurn(indexed.subList(start, starts.getOrElse(i + 1) { indexed.size }))
    }
}

// 只发了图片之类没有文字的轮次没有可提取的内容
private val MemoryTurn.hasUserText: Boolean get() = anchorMessage.toText().isNotBlank()

/**
 * 第一次跟踪角色对话时从最近的压缩检查点开始；无检查点及非角色对话只回看最近
 * [MAX_TURNS_PER_CONVERSATION] 轮。角色检查点之后的积压仍按单批上限推进。
 *
 * 助手后来才开启记忆，或者对话是导入的，都可能带着很长的历史，不该全部交给模型。
 * 首次跟踪和最近压缩检查点会略过更早的轮次；预算裁剪不推进未提交轮次的进度。
 */
internal fun initialMemoryProgress(
    messages: List<UIMessage>,
    timeZone: TimeZone = TimeZone.currentSystemDefault(),
    includeAutonomousReplies: Boolean = false,
    characterMode: Boolean = false,
): Long {
    if (characterMode) {
        messages.lastOrNull { it.isContextCheckpoint }?.let { checkpoint ->
            return checkpoint.createdAt.toInstant(timeZone).toEpochMilliseconds() - 1
        }
    }
    val first = memoryTurnsOf(messages, includeAutonomousReplies).filter { it.hasUserText }
        .takeLast(MAX_TURNS_PER_CONVERSATION).firstOrNull()
        ?: return 0
    return first.anchorMessage.createdAt.toInstant(timeZone).toEpochMilliseconds() - 1
}

/**
 * 从 [messages]（当前分支上用户和助手的消息）里找出 [consolidatedAt] 之后新增的轮次。
 *
 * 按用户消息的创建时间判断而不是按下标：重新生成不会改用户消息的时间，所以不会重复整理；
 * 编辑用户消息会产生一条新消息，会被当作新的一轮。
 */
internal fun pendingMemoryTurns(
    messages: List<UIMessage>,
    updatedAt: Long,
    consolidatedAt: Long,
    timeZone: TimeZone = TimeZone.currentSystemDefault(),
    includeAutonomousReplies: Boolean = false,
): PendingMemoryTurns {
    fun UIMessage.time() = createdAt.toInstant(timeZone).toEpochMilliseconds()

    val turns = memoryTurnsOf(messages, includeAutonomousReplies)
    var pending = turns.filter { it.anchorMessage.time() > consolidatedAt }
    var consolidatedThrough = maxOf(updatedAt, turns.lastOrNull()?.messages?.last()?.value?.time() ?: 0)
    val unfinished = (if (includeAutonomousReplies) {
        turns.firstOrNull { turn ->
            turn.messages.any { (_, message) -> message.getTools().any { !it.isExecuted } }
        }
    } else {
        null
    }) ?: turns.lastOrNull()?.takeUnless { it.isFinished }
    if (unfinished != null) {
        // 脉搏可能在审批卡片后收到新消息，不能越过未完成轮次推进时间进度。
        pending = pending.filter { it.position < unfinished.position }
        consolidatedThrough = unfinished.anchorMessage.time() - 1
    }

    pending = pending.filter { it.hasUserText }
    val batch = pending.take(MAX_TURNS_PER_CONVERSATION)
    if (batch.isNotEmpty()) {
        val batchEnd = batch.last().anchorMessage.time()
        // 积压超过一次能处理的量（比如模型连续失败）时从最早的开始，进度只推进到这一批为止，
        // 剩下的留给下一次；如果直接推进到对话末尾，没交给模型的轮次就再也不会被整理了
        pending.drop(batch.size).firstOrNull { it.anchorMessage.time() > batchEnd }?.let { next ->
            consolidatedThrough = next.anchorMessage.time() - 1
        }
        // 交给模型的轮次一定要算整理过。时间相同的轮次靠进度分不开（导入的对话可能整段都是同一个时间），
        // 进度停在它们前面的话就推不动了，同一批会被一遍遍地整理
        consolidatedThrough = maxOf(consolidatedThrough, batchEnd)
    }

    return PendingMemoryTurns(
        turns = batch,
        totalTurns = pending.size,
        consolidatedThrough = consolidatedThrough.takeIf { it > consolidatedAt },
    )
}

/**
 * 转成给整理器看的文本，每条消息带上位置编号，方便它用 conversation_read 读被截断的部分。
 *
 * 主对话里按用户要求改过记忆的地方单独标一行，整理器要以用户的明确修改为准。
 */
internal fun List<IndexedValue<UIMessage>>.toMemoryTranscript(
    userLength: Int,
    assistantLength: Int,
    tokenBounded: Boolean = false,
    complete: Boolean = false,
    conversationId: String = "",
): String =
    flatMap { (position, message) ->
        val maxLength = if (message.role == MessageRole.USER) userLength else assistantLength
        val text = message.toText().let { if (complete) it else it.trim() }.let {
            if (complete) {
                if (it.codePointCount(0, it.length) <= maxLength) it else {
                    it.substring(0, it.offsetByCodePoints(0, maxLength)) +
                        "\n[truncated at $maxLength characters; continue with conversation_read conversation_id=$conversationId offset=$position char_offset=$maxLength]"
                }
            } else if (tokenBounded) {
                ContextBudget.truncateText(it, maxLength, maxLength)
            } else if (it.length > maxLength) {
                it.take(maxLength) + "..."
            } else {
                it
            }
        }
        val memoryWrites = message.getTools().mapNotNull { tool ->
            tool.memoryWritePath()?.let { "[assistant updated memory: ${tool.toolName} $it]" }
        }
        listOfNotNull("[${message.role.name} #$position${if (complete) " ${message.createdAt}${message.memorySpeaker()}" else ""}]: $text".takeIf { text.isNotEmpty() }) + memoryWrites
    }.joinToString("\n\n")
