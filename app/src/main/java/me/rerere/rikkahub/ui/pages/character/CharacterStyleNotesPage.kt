package me.rerere.rikkahub.ui.pages.character

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import me.rerere.rikkahub.R
import me.rerere.rikkahub.data.ai.StyleNoteRefiner
import me.rerere.rikkahub.data.datastore.SettingsStore
import me.rerere.rikkahub.data.model.*
import me.rerere.rikkahub.data.repository.ConversationRepository
import me.rerere.rikkahub.ui.components.nav.BackButton
import me.rerere.rikkahub.ui.components.ui.longPressReorder
import me.rerere.rikkahub.ui.context.LocalSettings
import org.koin.compose.koinInject
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import kotlin.uuid.Uuid

@Composable
internal fun CharacterStyleNotesPage(id: String) {
    val owner = remember(id) { Uuid.parse(id) }
    val settings = LocalSettings.current
    val character = settings.findCharacter(owner)
    val store: SettingsStore = koinInject()
    val refiner: StyleNoteRefiner = koinInject()
    val conversations: ConversationRepository = koinInject()
    val deletedMessage by rememberUpdatedState(stringResource(R.string.character_deleted))
    val noCandidatesMessage by rememberUpdatedState(stringResource(R.string.character_style_notes_no_candidates))
    val acceptedFormat by rememberUpdatedState(stringResource(R.string.character_style_notes_accepted))
    val scope = rememberCoroutineScope()
    var message by remember { mutableStateOf<String?>(null) }
    var refining by remember { mutableStateOf(false) }
    var choosingRange by remember { mutableStateOf(false) }
    var candidates by remember { mutableStateOf(emptyList<String>()) }
    var accepted by remember { mutableIntStateOf(0) }
    var editing by remember { mutableStateOf(false) }
    var original by remember { mutableStateOf<String?>(null) }
    var candidateOriginal by remember { mutableStateOf<String?>(null) }
    var savingCandidates by remember { mutableStateOf(emptySet<String>()) }
    var draft by remember { mutableStateOf("") }

    fun update(block: (Character) -> Character, onFinished: () -> Unit = {}, onSaved: (Boolean) -> Unit = {}) {
        scope.launch {
            try {
                var changed = false
                store.update { latest ->
                    val current = latest.findCharacter(owner) ?: error(deletedMessage)
                    val next = block(current)
                    changed = next != current
                    latest.copy(characters = latest.characters.map { if (it.id == owner) next else it })
                }
                onSaved(changed)
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { message = e.localizedMessage ?: e.javaClass.simpleName }
            finally { onFinished() }
        }
    }
    fun accept(candidate: String, note: String) {
        if (candidate !in candidates || candidate in savingCandidates) return
        savingCandidates = savingCandidates + candidate
        update(
            block = { it.appendStyleNote(note, System.currentTimeMillis()) },
            onFinished = { savingCandidates = savingCandidates - candidate },
            onSaved = { changed ->
                if (changed) accepted++
                candidates = candidates - candidate
                if (candidates.isEmpty()) message = acceptedFormat.format(accepted)
            },
        )
    }
    fun refine(count: Int) {
        choosingRange = false
        refining = true
        message = null
        scope.launch {
            try {
                val latest = store.awaitLoaded()
                val current = latest.findCharacter(owner) ?: return@launch
                val summary = conversations.getConversationsOfAssistant(owner).first().maxByOrNull { it.updateAt }
                val conversation = summary?.let { conversations.getConversationById(it.id) }
                candidates = if (conversation == null) emptyList() else refiner.candidates(latest, current, conversation, count)
                accepted = 0
                if (candidates.isEmpty()) message = noCandidatesMessage
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { message = e.localizedMessage ?: e.javaClass.simpleName }
            finally { refining = false }
        }
    }

    val listState = rememberLazyListState()
    val reorder = rememberReorderableLazyListState(listState) { from, to ->
        val note = (from.key as? String)?.takeIf { it.startsWith("note:") }?.removePrefix("note:")
        val before = (to.key as? String)?.takeIf { it.startsWith("note:") }?.removePrefix("note:")
        if (note != null && before != null) update({ current ->
            val sourceIndex = current.styleNotes.indexOf(note)
            val targetIndex = current.styleNotes.indexOf(before)
            if (sourceIndex < 0 || targetIndex < 0) current else current.withStyleNotes(
                current.styleNotes.toMutableList().apply { add(targetIndex, removeAt(sourceIndex)) }, System.currentTimeMillis())
        })
    }
    Scaffold(topBar = { TopAppBar(title = { Text(stringResource(R.string.character_style_notes_title)) }, navigationIcon = { BackButton() }) }) { padding ->
        LazyColumn(state = listState, modifier = Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding),
            contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item(key = "style-notes-actions") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.character_style_notes_count, character?.styleNotes?.size ?: 0, MAX_STYLE_PACK_RULES))
                    Row {
                        TextButton(enabled = character != null && !editing, onClick = {
                            original = null; candidateOriginal = null; draft = ""; editing = true
                        }) { Text(stringResource(R.string.character_style_notes_add)) }
                        TextButton(enabled = character != null && !refining && candidates.isEmpty(), onClick = { choosingRange = true }) {
                            Text(stringResource(R.string.character_style_notes_refine))
                        }
                    }
                    Text(stringResource(R.string.character_style_notes_drag_hint), style = MaterialTheme.typography.bodySmall)
                    if (refining) LinearProgressIndicator(Modifier.fillMaxWidth())
                    message?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    if (character != null && (character.styleNotesBackup.isNotEmpty() ||
                            character.styleNotesUpdatedAt > 0 && character.styleNotes.isNotEmpty())) {
                        TextButton(onClick = { update({ it.undoStyleNotes(System.currentTimeMillis()) }) }) {
                            Text(stringResource(R.string.character_style_notes_undo))
                        }
                    }
                    if (character != null && character.styleNotesUpdatedAt > 0) Text(
                        stringResource(R.string.character_style_notes_updated, java.text.DateFormat.getDateTimeInstance().format(java.util.Date(character.styleNotesUpdatedAt))),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            items(character?.styleNotes.orEmpty(), key = { "note:$it" }) { note ->
                ReorderableItem(reorder, key = "note:$note") { dragging ->
                    Card(Modifier.fillMaxWidth().then(longPressReorder(dragging))) {
                        Column(Modifier.padding(12.dp)) {
                            Text(note)
                            Row {
                                TextButton(onClick = { original = note; candidateOriginal = null; draft = note; editing = true }) { Text(stringResource(R.string.edit)) }
                                TextButton(onClick = { update({ it.withStyleNotes(it.styleNotes - note, System.currentTimeMillis()) }) }) { Text(stringResource(R.string.delete)) }
                            }
                        }
                    }
                }
            }
            items(candidates, key = { "candidate:$it" }) { note ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        Text(stringResource(R.string.character_style_notes_candidate), style = MaterialTheme.typography.labelMedium)
                        Text(note)
                        Row {
                            TextButton(enabled = note !in savingCandidates, onClick = { accept(note, note) }) { Text(stringResource(R.string.character_style_notes_accept)) }
                            TextButton(enabled = note !in savingCandidates, onClick = { original = null; candidateOriginal = note; draft = note; editing = true }) { Text(stringResource(R.string.edit)) }
                            TextButton(enabled = note !in savingCandidates, onClick = {
                                candidates = candidates - note
                                if (candidates.isEmpty()) message = acceptedFormat.format(accepted)
                            }) { Text(stringResource(R.string.character_style_notes_reject)) }
                        }
                    }
                }
            }
        }
    }
    if (choosingRange) AlertDialog(
        onDismissRequest = { choosingRange = false }, title = { Text(stringResource(R.string.character_style_notes_refine)) },
        text = { Text(stringResource(R.string.character_style_notes_refine_desc)) },
        confirmButton = { TextButton(onClick = { refine(20) }) { Text(stringResource(R.string.character_style_notes_recent, 20)) } },
        dismissButton = { TextButton(onClick = { refine(50) }) { Text(stringResource(R.string.character_style_notes_recent, 50)) } },
    )
    if (editing) AlertDialog(
        onDismissRequest = { editing = false }, title = { Text(stringResource(R.string.character_style_notes_title)) },
        text = { OutlinedTextField(value = draft, onValueChange = { draft = it }, modifier = Modifier.fillMaxWidth(),
            supportingText = { Text(stringResource(R.string.character_style_notes_limit, MAX_STYLE_NOTE_LENGTH)) }) },
        confirmButton = { TextButton(enabled = styleNoteKey(cleanStyleNote(draft)).isNotBlank(), onClick = {
            val candidate = candidateOriginal
            val before = original
            val note = draft // The asynchronous store callback must not read a later dialog's draft.
            if (candidate != null) accept(candidate, note)
            else update({ current -> if (before == null) current.appendStyleNote(note, System.currentTimeMillis())
                else current.editStyleNote(before, note, System.currentTimeMillis()) })
            editing = false
        }) { Text(stringResource(if (candidateOriginal != null) R.string.character_style_notes_accept else R.string.common_save)) } },
        dismissButton = { TextButton(onClick = { editing = false }) { Text(stringResource(R.string.cancel)) } },
    )
}
