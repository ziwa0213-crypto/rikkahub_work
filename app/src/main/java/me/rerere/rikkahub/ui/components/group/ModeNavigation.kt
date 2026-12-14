package me.rerere.rikkahub.ui.components.group

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import me.rerere.rikkahub.IM_MODE_PREFERENCE
import me.rerere.rikkahub.Screen
import me.rerere.rikkahub.data.datastore.SettingsStore
import me.rerere.rikkahub.data.datastore.UiMode
import me.rerere.rikkahub.data.model.newConversationOwnerId
import me.rerere.rikkahub.data.model.selectedCharacter
import me.rerere.rikkahub.data.repository.ConversationRepository
import me.rerere.rikkahub.data.repository.PulseRepository
import me.rerere.rikkahub.ui.context.LocalNavController
import me.rerere.rikkahub.ui.context.Navigator
import me.rerere.rikkahub.ui.hooks.readBooleanPreference
import me.rerere.rikkahub.ui.pages.group.rememberGroupVM
import me.rerere.rikkahub.ui.pages.group.selectedGroup
import me.rerere.rikkahub.utils.navigateToChatPage
import org.koin.compose.koinInject
import kotlin.uuid.Uuid

internal fun shouldEnterImHome(mode: UiMode, imPreference: Boolean): Boolean = mode == UiMode.CHAT && imPreference

/** The drawer and both IM entry points share the same owner selection and navigation. */
@Composable
internal fun rememberModeSwitchAction(navigator: Navigator = LocalNavController.current): (UiMode) -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settingsStore = koinInject<SettingsStore>()
    val conversations = koinInject<ConversationRepository>()
    val pulse = koinInject<PulseRepository>()
    val groups = rememberGroupVM()
    var switching by remember { mutableStateOf(false) }
    return { mode ->
        if (!switching) {
            switching = true
            scope.launch {
                try {
                    val current = settingsStore.awaitLoaded()
                    if (shouldEnterImHome(mode, context.readBooleanPreference(IM_MODE_PREFERENCE, false))) {
                        settingsStore.update { latest ->
                            latest.copy(uiMode = UiMode.CHAT, characterId = latest.selectedCharacter()?.id)
                        }
                        navigator.clearAndNavigate(Screen.Home)
                        return@launch
                    }
                    if (mode == current.uiMode && !navigator.isImMode) return@launch
                    // Leaving IM navigation does not change the user's IM preference.
                    navigator.applyImMode(false)
                    settingsStore.update { latest ->
                        latest.copy(uiMode = mode, characterId = latest.selectedCharacter()?.id)
                    }
                    val target = settingsStore.awaitLoaded()
                    when (mode) {
                        UiMode.PULSE -> navigateToChatPage(navigator, pulse.ensurePulseConversation())
                        UiMode.GROUP -> {
                            val routeGroup = target.groups.firstOrNull {
                                navigator.currentChat?.id in it.conversationIds.map(Uuid::toString)
                            }
                            val group = target.groups.firstOrNull { it.id == groups.selectedGroupId.value }
                                ?: routeGroup ?: target.selectedGroup(null)
                            if (group == null) {
                                navigator.clearAndNavigate(Screen.Groups)
                            } else {
                                groups.selectGroup(group.id)
                                val id = group.conversationIds.lastOrNull()
                                if (id ==
                                    null) {
                                    groups.createConversation(group.id) { navigateToChatPage(navigator, it) }.join()
                                } else {
                                    groups.selectConversation(group.id, id)
                                    navigateToChatPage(navigator, id)
                                }
                            }
                        }
                        UiMode.CHAT, UiMode.ROLE -> {
                            val owner = target.newConversationOwnerId()
                            if (owner == null) {
                                navigator.clearAndNavigate(Screen.CharacterList)
                            } else {
                                val recent = if (context.readBooleanPreference(
                                        "create_new_conversation_on_start",
                                        true
                                    )) {
                                    null
                                } else {
                                    conversations.getConversationsOfAssistant(owner).first().firstOrNull()?.id
                                }
                                navigateToChatPage(navigator, recent ?: Uuid.random())
                            }
                        }
                    }
                } finally {
                    switching = false
                }
            }
        }
    }
}
