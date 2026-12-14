package me.rerere.rikkahub.ui.pages.home

import me.rerere.rikkahub.data.datastore.Settings
import me.rerere.rikkahub.data.model.Conversation
import me.rerere.rikkahub.data.model.isCharacterChat
import me.rerere.rikkahub.data.model.isGroupChat
import me.rerere.rikkahub.data.model.isPulseChat

internal fun Conversation.visibleInImHome(settings: Settings): Boolean =
    !isGroupChat() && !isPulseChat() && !isCharacterChat(settings)
