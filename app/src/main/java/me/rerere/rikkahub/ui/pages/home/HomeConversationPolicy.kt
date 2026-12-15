package me.rerere.rikkahub.ui.pages.home

import me.rerere.rikkahub.data.datastore.Settings
import me.rerere.rikkahub.data.datastore.UiMode
import me.rerere.rikkahub.data.model.Conversation
import me.rerere.rikkahub.data.model.isCharacterChat
import me.rerere.rikkahub.data.model.isGroupChat
import me.rerere.rikkahub.data.model.isPulseChat

internal fun Conversation.visibleInImHome(settings: Settings): Boolean =
    when (settings.uiMode) {
        UiMode.CHAT -> !isGroupChat() && !isPulseChat() && !isCharacterChat(settings)
        UiMode.ROLE -> !isGroupChat() && !isPulseChat() && isCharacterChat(settings)
        UiMode.GROUP -> isGroupChat()
        UiMode.PULSE -> isPulseChat()
    }
