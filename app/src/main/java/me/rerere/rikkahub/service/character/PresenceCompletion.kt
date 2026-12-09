package me.rerere.rikkahub.service.character

import me.rerere.rikkahub.data.event.AppEvent
import me.rerere.rikkahub.data.event.GenerationOutcome
import kotlin.uuid.Uuid

/** Only a confirmed message or a confirmed failure produces a completion notification. */
internal fun presenceCompletionEvent(
    result: SpeakResult,
    characterId: Uuid,
    conversationId: Uuid,
    senderName: String,
): AppEvent.ChatGenerationEnded? = when (result) {
    is SpeakResult.Committed -> result.response?.toText()?.takeIf { it.isNotBlank() }?.let { text ->
        AppEvent.ChatGenerationEnded(conversationId, senderName, PresenceText.clean(text.lineSequence().firstOrNull { it.isNotBlank() }.orEmpty(), 60),
            presenceCharacterId = characterId)
    }
    SpeakResult.NotCommitted -> AppEvent.ChatGenerationEnded(conversationId, senderName, null,
        GenerationOutcome.FAILED, presenceCharacterId = characterId)
    SpeakResult.Unknown -> null
}

internal fun shouldNotifyPresence(foreground: Boolean, notificationsEnabled: Boolean, presenceEnabled: Boolean, sensitive: Boolean): Boolean =
    !foreground && notificationsEnabled && presenceEnabled && !sensitive
