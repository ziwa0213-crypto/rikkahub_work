package me.rerere.rikkahub.data.ai

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking
import me.rerere.ai.ui.UIMessage
import me.rerere.rikkahub.data.datastore.SettingsStore
import me.rerere.rikkahub.data.model.Character
import me.rerere.rikkahub.data.model.Conversation
import me.rerere.rikkahub.data.model.toMessageNode
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.rules.Timeout
import java.io.File
import java.io.IOException
import kotlin.uuid.Uuid

class StyleNoteRefinerTest {
    @get:Rule val temp = TemporaryFolder()
    @get:Rule val timeout: Timeout = Timeout.seconds(30)
    private suspend fun withStore(block: suspend (SettingsStore) -> Unit) {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val disk = PreferenceDataStoreFactory.create(scope = scope) { File(temp.newFolder(), "test.preferences_pb") }
        val store = SettingsStore(disk, scope)
        try { store.awaitLoaded(); block(store) }
        finally { scope.coroutineContext.job.cancelAndJoin() }
    }
    private fun turn(character: Character, id: Uuid = Uuid.random()) = Conversation(id = id, assistantId = character.id,
        messageNodes = listOf(UIMessage.user("Style correction").toMessageNode(), UIMessage.assistant("reply").toMessageNode()))

    @Test fun disabledAndNonCharacterConversationsNeverRequestRefinement() = runBlocking {
        withStore { store ->
            val character = Character()
            store.update { it.copy(characters = listOf(character)) }
            var calls = 0
            val refiner = StyleNoteRefiner(store) { _, _, _, _ -> calls++; emptyList() }
            refiner.afterCompletedTurn(turn(character))
            refiner.afterCompletedTurn(turn(character).copy(assistantId = Uuid.random()))
            assertEquals(0, calls)
        }
    }
    @Test fun countsPerConversationIgnoresRetryAndWritesThroughLatestSettings() = runBlocking {
        withStore { store ->
            val character = Character(refineEveryTurns = 2, styleNotes = listOf("existing"))
            store.update { it.copy(characters = listOf(character)) }
            var calls = 0
            val workspace = Uuid.random()
            val refiner = StyleNoteRefiner(store) { _, owner, _, recent ->
                calls++; assertEquals(20, recent)
                store.update { it.copy(characters = it.characters.map { row -> row.copy(workspaceId = workspace, enabledSkills = setOf("keep")) }) }
                assertEquals(character.id, owner.id)
                listOf("existing!", "new style")
            }
            val first = turn(character)
            refiner.afterCompletedTurn(first); refiner.afterCompletedTurn(first)
            assertEquals(0, calls)
            refiner.afterCompletedTurn(turn(character, first.id))
            assertEquals(1, calls)
            val latest = store.settingsFlow.value.characters.single()
            assertEquals(listOf("existing", "new style"), latest.styleNotes)
            assertEquals(listOf("existing"), latest.styleNotesBackup)
            assertEquals(workspace, latest.workspaceId); assertEquals(setOf("keep"), latest.enabledSkills)
            refiner.afterCompletedTurn(turn(character))
            assertEquals(1, calls)
        }
    }
    @Test fun requestFailureIsSilentAndDoesNotSelfRetryButLaterUserTurnCanTrigger() = runBlocking {
        withStore { store ->
            val character = Character(refineEveryTurns = 1)
            store.update { it.copy(characters = listOf(character)) }
            var calls = 0
            val refiner = StyleNoteRefiner(store) { _, _, _, _ -> calls++; if (calls == 1) throw IOException("offline") else listOf("new") }
            val first = turn(character)
            refiner.afterCompletedTurn(first); refiner.afterCompletedTurn(first)
            assertEquals(1, calls); assertTrue(store.settingsFlow.value.characters.single().styleNotes.isEmpty())
            refiner.afterCompletedTurn(turn(character, first.id))
            assertEquals(2, calls); assertEquals(listOf("new"), store.settingsFlow.value.characters.single().styleNotes)
        }
    }
    @Test fun cancellationPropagatesAndReleasesInflightGate() = runBlocking {
        withStore { store ->
            val character = Character(refineEveryTurns = 1)
            store.update { it.copy(characters = listOf(character)) }
            var calls = 0
            val refiner = StyleNoteRefiner(store) { _, _, _, _ -> calls++; if (calls == 1) throw CancellationException("cancel") else listOf("new") }
            val first = turn(character)
            assertTrue(runCatching { refiner.afterCompletedTurn(first) }.exceptionOrNull() is CancellationException)
            assertTrue(store.settingsFlow.value.characters.single().styleNotes.isEmpty())
            refiner.afterCompletedTurn(turn(character, first.id))
            assertEquals(2, calls)
        }
    }
    @Test fun overlappingRequestsAreSuppressedAndDisablingOrDeletingPreventsLateWrites() = runBlocking {
        withStore { store ->
            val character = Character(refineEveryTurns = 1)
            store.update { it.copy(characters = listOf(character)) }
            var calls = 0
            val entered = CompletableDeferred<Unit>(); val release = CompletableDeferred<Unit>()
            val refiner = StyleNoteRefiner(store) { _, _, _, _ -> calls++; entered.complete(Unit); release.await(); listOf("late") }
            val first = turn(character)
            coroutineScope {
                val pending = async { refiner.afterCompletedTurn(first) }
                entered.await()
                refiner.afterCompletedTurn(turn(character, first.id))
                store.update { it.copy(characters = listOf(character.copy(refineEveryTurns = 0))) }
                release.complete(Unit); pending.await()
            }
            assertEquals(1, calls); assertTrue(store.settingsFlow.value.characters.single().styleNotes.isEmpty())
            store.update { it.copy(characters = listOf(character)) }
            val deleted = StyleNoteRefiner(store) { _, _, _, _ -> store.update { it.copy(characters = emptyList()) }; listOf("late") }
            deleted.afterCompletedTurn(turn(character))
            assertTrue(store.settingsFlow.value.characters.isEmpty())
        }
    }
}
