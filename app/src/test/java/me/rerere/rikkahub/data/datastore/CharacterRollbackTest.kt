package me.rerere.rikkahub.data.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import me.rerere.rikkahub.data.model.Assistant
import me.rerere.rikkahub.data.model.Character
import me.rerere.rikkahub.data.model.toRollbackAssistant
import org.junit.After
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.rules.Timeout
import java.io.File
import java.io.IOException
import kotlin.uuid.Uuid

class CharacterRollbackTest {
    @get:Rule val temp = TemporaryFolder()
    @get:Rule val timeout: Timeout = Timeout.seconds(30)
    private val scopes = mutableListOf<CoroutineScope>()

    @After
    fun closeStores() = runBlocking {
        scopes.forEach { it.coroutineContext.job.cancelAndJoin() }
    }

    private fun open(loadGate: CompletableDeferred<Unit>? = null): Pair<SettingsStore, RollbackDisk> {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default).also { scopes += it }
        val disk = RollbackDisk(PreferenceDataStoreFactory.create(scope = scope) {
            File(temp.root, "settings.preferences_pb")
        }, loadGate)
        return SettingsStore(disk, scope) to disk
    }

    private suspend fun reopen(): Settings {
        closeStores()
        return open().first.awaitLoaded()
    }

    @Test
    fun `converts characters while preserving existing assistants settings and legacy state`() = runBlocking {
        val store = open().first
        val kept = Assistant(name = "original", systemPrompt = "unchanged")
        val character = Character(name = "role", characterSystemPrompt = "persona", enableMemory = true)
        store.update { it.copy(
            assistants = listOf(kept), assistantId = kept.id,
            characters = listOf(character), characterId = character.id,
            deletedCharacterIds = setOf(Uuid.random()),
            uiMode = UiMode.ROLE, defaultMode = UiMode.ROLE, defaultModeChosen = true,
            characterMigrationState = CharacterMigrationState.DONE,
            characterMigrationPrompted = false, lastRunVersionCode = 211,
            stVariables = mapOf(character.id.toString() to mapOf("kept" to "value")),
        ) }
        val before = store.awaitLoaded()
        val backups = mutableListOf<List<Character>>()
        CharacterRollback.runIfNeeded(store, backup = { backups += it }, onBackupFailure = { throw it })
        val after = reopen()
        assertEquals(listOf(before.characters), backups)
        assertEquals(listOf(kept, character.toRollbackAssistant(before)), after.assistants)
        assertEquals(kept.id, after.assistantId)
        assertTrue(after.characters.isEmpty())
        assertNull(after.characterId)
        assertTrue(after.deletedCharacterIds.isEmpty())
        assertEquals(UiMode.CHAT, after.uiMode)
        assertEquals(UiMode.CHAT, after.defaultMode)
        assertEquals(1, after.characterRollbackVersion)
        assertEquals(before.characterMigrationState, after.characterMigrationState)
        assertEquals(before.characterMigrationPrompted, after.characterMigrationPrompted)
        assertEquals(before.lastRunVersionCode, after.lastRunVersionCode)
        assertEquals(before.stVariables, after.stVariables)
        assertFalse(after.shouldOfferCharacterMigration(8))
    }

    @Test
    fun `without characters only the marker changes`() = runBlocking {
        val store = open().first
        store.update { it.copy(uiMode = UiMode.ROLE, defaultMode = UiMode.ROLE,
            characterId = Uuid.random(), deletedCharacterIds = setOf(Uuid.random())) }
        val before = store.awaitLoaded()
        CharacterRollback.runIfNeeded(store, backup = { fail("no backup needed") }, onBackupFailure = { throw it })
        assertEquals(before.copy(characterRollbackVersion = 1), store.awaitLoaded())
        assertEquals(1, reopen().characterRollbackVersion)
    }

    @Test
    fun `completed or newer rollback never converts newly created roles`() = runBlocking {
        val store = open().first
        for (version in listOf(1, 2)) {
            store.update { it.copy(characterRollbackVersion = version,
                characters = listOf(Character(name = "new role"))) }
            val before = store.awaitLoaded()
            CharacterRollback.runIfNeeded(store, backup = { fail("must not back up twice") }, onBackupFailure = { throw it })
            assertEquals(before, store.awaitLoaded())
        }
    }

    @Test
    fun `backup finishes before any conversion is visible`() = runBlocking {
        val store = open().first
        store.update { it.copy(characters = listOf(Character(name = "role"))) }
        val before = store.awaitLoaded()
        val entered = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        val job = launch {
            CharacterRollback.runIfNeeded(store, backup = {
                assertEquals(before.characters, it)
                entered.complete(Unit)
                release.await()
            }, onBackupFailure = { throw it })
        }
        entered.await()
        assertEquals(before, store.awaitLoaded())
        release.complete(Unit)
        job.join()
        assertTrue(store.awaitLoaded().characters.isEmpty())
    }

    @Test
    fun `backup io failure is reported and still permits conversion`() = runBlocking {
        val store = open().first
        store.update { it.copy(characters = listOf(Character(name = "role"))) }
        val expected = IOException("disk unavailable")
        var reported: Exception? = null
        CharacterRollback.runIfNeeded(store, backup = { throw expected }, onBackupFailure = { reported = it })
        assertSame(expected, reported)
        assertTrue(store.awaitLoaded().characters.isEmpty())
        assertEquals(1, reopen().characterRollbackVersion)
    }

    @Test
    fun `cancelling a backup preserves characters and leaves rollback pending`() = runBlocking {
        val store = open().first
        store.update { it.copy(characters = listOf(Character(name = "role"))) }
        val before = store.awaitLoaded()
        try {
            CharacterRollback.runIfNeeded(store, backup = { throw CancellationException("cancelled") },
                onBackupFailure = { fail("cancellation must propagate") })
            fail("expected cancellation")
        } catch (_: CancellationException) {
            assertEquals(before, store.awaitLoaded())
            assertEquals(before, reopen())
        }
    }

    @Test
    fun `concurrent role edits are backed up again and unrelated settings are preserved`() = runBlocking {
        val store = open().first
        val first = Character(name = "before edit")
        val imported = Character(name = "imported")
        store.update { it.copy(characters = listOf(first), uiMode = UiMode.PULSE) }
        val backedUp = mutableListOf<List<Character>>()
        CharacterRollback.runIfNeeded(store, backup = { characters ->
            backedUp += characters
            if (backedUp.size == 1) store.update { it.copy(
                characters = listOf(first.copy(name = "edited"), imported), titlePrompt = "new title",
            ) }
        }, onBackupFailure = { throw it })
        val after = reopen()
        assertEquals(listOf(listOf(first), listOf(first.copy(name = "edited"), imported)), backedUp)
        assertEquals(listOf("edited", "imported"), after.assistants.takeLast(2).map { it.name })
        assertEquals("new title", after.titlePrompt)
        assertEquals(UiMode.PULSE, after.uiMode)
    }

    @Test
    fun `parallel launches convert once and wait for persistence before returning`() = runBlocking {
        val (store, disk) = open()
        store.update { it.copy(characters = listOf(Character(name = "role"))) }
        val previousCount = store.awaitLoaded().assistants.size
        val releaseWrite = CompletableDeferred<Unit>()
        disk.writeGate = releaseWrite
        var backups = 0
        val first = launch(start = CoroutineStart.UNDISPATCHED) {
            CharacterRollback.runIfNeeded(store, backup = { backups++ }, onBackupFailure = { throw it })
        }
        store.settingsFlow.first { it.characterRollbackVersion == 1 }
        val second = launch(start = CoroutineStart.UNDISPATCHED) {
            CharacterRollback.runIfNeeded(store, backup = { backups++ }, onBackupFailure = { throw it })
        }
        assertFalse(first.isCompleted)
        assertFalse(second.isCompleted)
        releaseWrite.complete(Unit)
        first.join()
        second.join()
        assertEquals(1, backups)
        val after = reopen()
        assertEquals(previousCount + 1, after.assistants.size)
        assertEquals(1, after.characterRollbackVersion)
    }

    @Test
    fun `startup waits for settings load before writing the marker`() = runBlocking {
        val loaded = CompletableDeferred<Unit>()
        val (store, _) = open(loaded)
        val job = launch(start = CoroutineStart.UNDISPATCHED) {
            CharacterRollback.runIfNeeded(store, backup = { fail("no roles") }, onBackupFailure = { throw it })
        }
        assertTrue(store.settingsFlow.value.init)
        assertFalse(job.isCompleted)
        loaded.complete(Unit)
        job.join()
        assertEquals(1, reopen().characterRollbackVersion)
    }
}

private class RollbackDisk(
    private val delegate: DataStore<Preferences>,
    private val loadGate: CompletableDeferred<Unit>?,
) : DataStore<Preferences> {
    @Volatile var writeGate: CompletableDeferred<Unit>? = null
    override val data: Flow<Preferences> = flow { loadGate?.await(); emitAll(delegate.data) }
    override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences {
        writeGate?.await()
        return delegate.updateData(transform)
    }
}
