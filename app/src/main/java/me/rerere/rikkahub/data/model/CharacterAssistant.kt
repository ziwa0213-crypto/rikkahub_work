package me.rerere.rikkahub.data.model

import me.rerere.ai.ui.UIMessage
import me.rerere.rikkahub.data.datastore.Settings
import me.rerere.rikkahub.data.datastore.tavernActive
import kotlin.uuid.Uuid

fun Character.toAssistant(settings: Settings): Assistant = Assistant(
    id = id, name = name, avatar = avatar, chatModelId = chatModelId,
    useAssistantAvatar = useAssistantAvatar, systemPrompt = buildPromptModules(
        persona = settings.characterPersonas.firstOrNull { it.id == personaId }
            ?.takeIf { it.description.isNotBlank() }?.let { "## ${it.name}\n${it.description.trim()}" }.orEmpty(),
    ),
    temperature = temperature, topP = topP, contextMessageLimit = contextMessageLimit,
    streamOutput = streamOutput, enableMemory = enableMemory, autoConsolidateMemory = autoConsolidateMemory,
    enableRecentChatsReference = enableRecentChatsReference, messageTemplate = messageTemplate,
    presetMessages = presetMessages.ifEmpty {
        firstMessage.takeIf(
            String::isNotBlank
        )?.let { listOf(UIMessage.assistant(it)) }.orEmpty()
    },
    quickMessageIds = quickMessageIds, regexes = regexes, reasoningLevel = reasoningLevel,
    toolApprovalMode = toolApprovalMode, maxTokens = maxTokens, customHeaders = customHeaders,
    customBodies = customBodies, mcpServers = mcpServers, localTools = localTools,
    enableWebSearch = enableWebSearch, workspaceId = workspaceId, background = background,
    backgroundOpacity = backgroundOpacity, useGradientBackground = useGradientBackground,
    modeInjectionIds = modeInjectionIds, lorebookIds = lorebookIds, enabledSkills = enabledSkills,
    enableTimeReminder = enableTimeReminder, timeReminderIntervalMinutes = timeReminderIntervalMinutes,
    allowConversationSystemPrompt = allowConversationSystemPrompt,
    tavernData = if (settings.tavernActive) me.rerere.rikkahub.data.st.runtime.cardView(this) else null,
)

/** Rollback keeps only enabled persona modules; all other settings use the existing mapping. */
internal fun Character.toRollbackAssistant(settings: Settings): Assistant {
    val persona = effectivePromptModules()
        .filter { it.enabled && it.kind == PromptModuleKind.PERSONA }
        .sortedBy { it.order }
        .joinToString("\n\n") { it.content }
        .ifBlank { characterSystemPrompt }
        .ifBlank { description }
    return toAssistant(settings).copy(systemPrompt = persona)
}

/** Apply editing fields while keeping the original card, persona and storage identity. */
internal fun Character.withAssistantSettings(value: Assistant) = copy(
    name = value.name, avatar = value.avatar, chatModelId = value.chatModelId,
    useAssistantAvatar = value.useAssistantAvatar, temperature = value.temperature, topP = value.topP,
    contextMessageLimit = value.contextMessageLimit, streamOutput = value.streamOutput,
    enableMemory = value.enableMemory, autoConsolidateMemory = value.autoConsolidateMemory,
    enableRecentChatsReference = value.enableRecentChatsReference, messageTemplate = value.messageTemplate,
    quickMessageIds = value.quickMessageIds, regexes = value.regexes, reasoningLevel = value.reasoningLevel,
    toolApprovalMode = value.toolApprovalMode, maxTokens = value.maxTokens, customHeaders = value.customHeaders,
    customBodies = value.customBodies, mcpServers = value.mcpServers, localTools = value.localTools,
    enableWebSearch = value.enableWebSearch, workspaceId = value.workspaceId, background = value.background,
    backgroundOpacity = value.backgroundOpacity, useGradientBackground = value.useGradientBackground,
    modeInjectionIds = value.modeInjectionIds, lorebookIds = value.lorebookIds, enabledSkills = value.enabledSkills,
    enableTimeReminder = value.enableTimeReminder, timeReminderIntervalMinutes = value.timeReminderIntervalMinutes,
    allowConversationSystemPrompt = value.allowConversationSystemPrompt,
)

internal fun Assistant.toCharacter(newId: Uuid, tagNames: List<String>, now: Long) =
    Character(
        id = newId,
        characterSystemPrompt = systemPrompt,
        presetMessages = presetMessages,
        tags = tagNames,
        createdAt = now,
        updatedAt = now
    ).withAssistantSettings(copy(workspaceId = null))

/** Compare the callback's original editor with its target, then apply only that delta to live settings. */
internal fun mergeAssistant(base: Assistant, target: Assistant, current: Assistant = base): Assistant = current.copy(
    name = if (target.name != base.name) target.name else current.name,
    avatar = if (target.avatar != base.avatar) target.avatar else current.avatar,
    chatModelId = if (target.chatModelId != base.chatModelId) target.chatModelId else current.chatModelId,
    useAssistantAvatar = if (target.useAssistantAvatar !=
        base.useAssistantAvatar) {
        target.useAssistantAvatar
    } else {
        current.useAssistantAvatar
    },
    temperature = if (target.temperature != base.temperature) target.temperature else current.temperature,
    topP = if (target.topP != base.topP) target.topP else current.topP,
    contextMessageLimit = if (target.contextMessageLimit !=
        base.contextMessageLimit) {
        target.contextMessageLimit
    } else {
        current.contextMessageLimit
    },
    streamOutput = if (target.streamOutput != base.streamOutput) target.streamOutput else current.streamOutput,
    enableMemory = if (target.enableMemory != base.enableMemory) target.enableMemory else current.enableMemory,
    autoConsolidateMemory = if (target.autoConsolidateMemory !=
        base.autoConsolidateMemory) {
        target.autoConsolidateMemory
    } else {
        current.autoConsolidateMemory
    },
    enableRecentChatsReference = if (target.enableRecentChatsReference !=
        base.enableRecentChatsReference) {
        target.enableRecentChatsReference
    } else {
        current.enableRecentChatsReference
    },
    messageTemplate = if (target.messageTemplate !=
        base.messageTemplate) {
        target.messageTemplate
    } else {
        current.messageTemplate
    },
    quickMessageIds = applySelectionDelta(base.quickMessageIds, target.quickMessageIds, current.quickMessageIds),
    regexes = if (target.regexes != base.regexes) target.regexes else current.regexes,
    reasoningLevel = if (target.reasoningLevel !=
        base.reasoningLevel) {
        target.reasoningLevel
    } else {
        current.reasoningLevel
    },
    toolApprovalMode = if (target.toolApprovalMode !=
        base.toolApprovalMode) {
        target.toolApprovalMode
    } else {
        current.toolApprovalMode
    },
    maxTokens = if (target.maxTokens != base.maxTokens) target.maxTokens else current.maxTokens,
    customHeaders = if (target.customHeaders != base.customHeaders) target.customHeaders else current.customHeaders,
    customBodies = if (target.customBodies != base.customBodies) target.customBodies else current.customBodies,
    mcpServers = applySelectionDelta(base.mcpServers, target.mcpServers, current.mcpServers),
    localTools = if (current.localTools ==
        base.localTools) {
        target.localTools
    } else {
        current.localTools.filterNot {
            it in base.localTools &&
                it !in target.localTools
        } +
            target.localTools.filter { it !in base.localTools && it !in current.localTools }
    },
    enableWebSearch = if (target.enableWebSearch !=
        base.enableWebSearch) {
        target.enableWebSearch
    } else {
        current.enableWebSearch
    },
    workspaceId = if (target.workspaceId != base.workspaceId) target.workspaceId else current.workspaceId,
    background = if (target.background != base.background) target.background else current.background,
    backgroundOpacity = if (target.backgroundOpacity !=
        base.backgroundOpacity) {
        target.backgroundOpacity
    } else {
        current.backgroundOpacity
    },
    useGradientBackground = if (target.useGradientBackground !=
        base.useGradientBackground) {
        target.useGradientBackground
    } else {
        current.useGradientBackground
    },
    modeInjectionIds = applySelectionDelta(base.modeInjectionIds, target.modeInjectionIds, current.modeInjectionIds),
    lorebookIds = applySelectionDelta(base.lorebookIds, target.lorebookIds, current.lorebookIds),
    enabledSkills = applySelectionDelta(base.enabledSkills, target.enabledSkills, current.enabledSkills),
    enableTimeReminder = if (target.enableTimeReminder !=
        base.enableTimeReminder) {
        target.enableTimeReminder
    } else {
        current.enableTimeReminder
    },
    timeReminderIntervalMinutes = if (target.timeReminderIntervalMinutes !=
        base.timeReminderIntervalMinutes) {
        target.timeReminderIntervalMinutes
    } else {
        current.timeReminderIntervalMinutes
    },
    allowConversationSystemPrompt = if (target.allowConversationSystemPrompt !=
        base.allowConversationSystemPrompt) {
        target.allowConversationSystemPrompt
    } else {
        current.allowConversationSystemPrompt
    },
    systemPrompt = if (target.systemPrompt != base.systemPrompt) target.systemPrompt else current.systemPrompt,
    presetMessages = if (target.presetMessages !=
        base.presetMessages) {
        target.presetMessages
    } else {
        current.presetMessages
    },
)

// Selection deltas preserve another rapid toggle, but still honor removals (not a blind union).
private fun <T> applySelectionDelta(base: Set<T>, target: Set<T>, current: Set<T>): Set<T> =
    (current - (base - target)) + (target - base)

internal fun Character.withAssistantEdit(base: Assistant, target: Assistant, settings: Settings): Character {
    val currentEditor = toAssistant(settings).copy(
        systemPrompt = characterSystemPrompt,
        presetMessages = presetMessages,
    )
    val merged = mergeAssistant(base, target, currentEditor)
    return withAssistantSettings(merged).copy(
        characterSystemPrompt = merged.systemPrompt,
        presetMessages = merged.presetMessages,
        workspaceInitialized = workspaceInitialized && merged.workspaceId == workspaceId,
    )
}
