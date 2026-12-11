package me.rerere.rikkahub.ui.pages.character

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import me.rerere.rikkahub.R
import me.rerere.rikkahub.data.datastore.SettingsStore
import me.rerere.rikkahub.data.model.findCharacter
import me.rerere.rikkahub.data.model.toAssistant
import me.rerere.rikkahub.data.model.withAssistantEdit
import me.rerere.rikkahub.ui.components.nav.BackButton
import me.rerere.rikkahub.ui.context.LocalSettings
import me.rerere.rikkahub.ui.pages.assistant.detail.AssistantLocalToolContent
import org.koin.compose.koinInject
import kotlin.uuid.Uuid

@Composable
internal fun CharacterLocalToolsPage(id: String) {
    val settings = LocalSettings.current
    val owner = remember(id) { Uuid.parse(id) }
    val character = settings.findCharacter(owner)
    val store: SettingsStore = koinInject()
    val scope = rememberCoroutineScope()
    var error by remember(owner) { mutableStateOf<String?>(null) }
    Scaffold(topBar = {
        TopAppBar(title = { Text(stringResource(R.string.assistant_page_tab_local_tools)) }, navigationIcon = { BackButton() })
    }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            if (character == null) {
                Text(stringResource(R.string.character_deleted), Modifier.padding(16.dp))
                return@Column
            }
            error?.let { Text(it, Modifier.padding(16.dp), color = MaterialTheme.colorScheme.error) }
            val editor = character.toAssistant(settings).copy(
                systemPrompt = character.characterSystemPrompt,
                presetMessages = character.presetMessages,
            )
            Box(Modifier.weight(1f)) {
                // This content owns its scroll state; do not nest it inside another scrolling Column.
                AssistantLocalToolContent(PaddingValues(), editor, showPresence = true, onUpdate = { target ->
                    scope.launch {
                        try {
                            store.update { latest -> latest.copy(characters = latest.characters.map { current ->
                                if (current.id == owner) current.withAssistantEdit(editor, target, latest)
                                    .copy(updatedAt = System.currentTimeMillis()) else current
                            }) }
                            error = null
                        } catch (e: CancellationException) { throw e }
                        catch (e: Exception) { error = e.localizedMessage ?: e.javaClass.simpleName }
                    }
                })
            }
        }
    }
}
