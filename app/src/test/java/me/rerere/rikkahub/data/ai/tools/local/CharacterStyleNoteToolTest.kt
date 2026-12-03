package me.rerere.rikkahub.data.ai.tools.local

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import me.rerere.ai.ui.UIMessagePart
import me.rerere.rikkahub.data.ai.tools.ToolTier
import me.rerere.rikkahub.data.ai.tools.applyApprovalMode
import me.rerere.rikkahub.data.ai.tools.shouldOfferCharacterStyleNote
import me.rerere.rikkahub.data.ai.tools.tierOf
import me.rerere.rikkahub.data.datastore.Settings
import me.rerere.rikkahub.data.datastore.SettingsStore
import me.rerere.rikkahub.data.model.AssistantMode
import me.rerere.rikkahub.data.model.Character
import me.rerere.rikkahub.data.model.ToolApprovalMode
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import kotlin.uuid.Uuid

class CharacterStyleNoteToolTest {
    @get:Rule val temp = TemporaryFolder()
    private suspend fun withStore(block: suspend (SettingsStore) -> Unit) {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val disk = PreferenceDataStoreFactory.create(scope = scope) { File(temp.newFolder(), "test.preferences_pb") }
        val store = SettingsStore(disk, scope)
        try { store.awaitLoaded(); block(store) }
        finally { scope.coroutineContext.job.cancelAndJoin() }
    }
    private fun args(note: String) = buildJsonObject { put("note", note) }

    @Test fun registrationIsOnlyForExistingCharacterInRoleMode() {
        val character = Character(); val settings = Settings(characters = listOf(character))
        for (mode in AssistantMode.entries) assertEquals(mode == AssistantMode.ROLE, shouldOfferCharacterStyleNote(mode, character.id, settings))
        assertFalse(shouldOfferCharacterStyleNote(AssistantMode.ROLE, Uuid.random(), settings))
    }
    @Test fun l2StillAsksInPartialButExplicitAllowAllWaivesIt() = runBlocking {
        withStore { store ->
            val tool = buildCharacterStyleNoteTool(Uuid.random(), store)
            assertEquals(ToolTier.L2_CREATE, tierOf(tool.name, args("concise")))
            assertTrue(applyApprovalMode(listOf(tool), ToolApprovalMode.Partial).single().needsApproval(args("concise")))
            assertTrue(applyApprovalMode(listOf(tool), ToolApprovalMode.AskAll).single().needsApproval(args("concise")))
            assertFalse(applyApprovalMode(listOf(tool), ToolApprovalMode.AllowAll).single().needsApproval(args("concise")))
        }
    }
    @Test fun writesToLatestCharacterDeduplicatesAndPreservesOtherSettings() = runBlocking {
        withStore { store ->
            val character = Character(name = "style", styleNotes = listOf("existing"))
            store.update { it.copy(characters = listOf(character)) }
            val tool = buildCharacterStyleNoteTool(character.id, store)
            store.update { it.copy(characters = listOf(character.copy(workspaceId = Uuid.random(), enabledSkills = setOf("keep")))) }
            assertEquals("ok", (tool.execute(args("  Speak naturally!  ")).single() as UIMessagePart.Text).text)
            val current = store.settingsFlow.value.characters.single()
            assertEquals(listOf("existing", "Speak naturally!"), current.styleNotes)
            assertEquals(listOf("existing"), current.styleNotesBackup)
            assertNotNull(current.workspaceId); assertEquals(setOf("keep"), current.enabledSkills)
            assertEquals("duplicate", (tool.execute(args("speak NATURALLY")).single() as UIMessagePart.Text).text)
            assertEquals(current, store.settingsFlow.value.characters.single())
        }
    }
    @Test fun concurrentCallsDoNotLoseNotesAndInvalidOrDeletedCharacterFailsWithoutWriting() = runBlocking {
        withStore { store ->
            val character = Character()
            store.update { it.copy(characters = listOf(character)) }
            val tool = buildCharacterStyleNoteTool(character.id, store)
            coroutineScope { (1..8).map { n -> async { tool.execute(args("rule $n")) } }.forEach { it.await() } }
            assertEquals((1..8).map { "rule $it" }.toSet(), store.settingsFlow.value.characters.single().styleNotes.toSet())
            val before = store.settingsFlow.value
            assertTrue(runCatching { tool.execute(args(" !! ")) }.isFailure)
            assertTrue(runCatching { tool.execute(buildJsonObject { put("note", 42) }) }.isFailure)
            assertEquals(before, store.settingsFlow.value)
            store.update { it.copy(characters = emptyList()) }
            assertTrue(runCatching { tool.execute(args("new")) }.isFailure)
            assertTrue(store.settingsFlow.value.characters.isEmpty())
        }
    }
}
