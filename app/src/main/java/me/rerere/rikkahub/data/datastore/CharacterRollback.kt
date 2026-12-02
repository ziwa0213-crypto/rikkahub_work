package me.rerere.rikkahub.data.datastore

import android.content.Context
import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import me.rerere.rikkahub.data.model.Character
import me.rerere.rikkahub.data.model.toRollbackAssistant
import java.io.File

/** One-time conversion. Memory scopes and conversation ownership are deliberately untouched. */
object CharacterRollback {
    private const val TAG = "CharacterRollback"
    private const val VERSION = 1
    private val lock = Mutex()
    private val json = Json {
        prettyPrint = true
        encodeDefaults = true
    }

    suspend fun runIfNeeded(store: SettingsStore, context: Context) {
        runIfNeeded(
            store = store,
            backup = { characters ->
                withContext(Dispatchers.IO) {
                    val file = File.createTempFile(
                        "character_rollback_backup_${System.currentTimeMillis()}_",
                        ".json",
                        context.filesDir,
                    )
                    file.writeText(json.encodeToString(ListSerializer(Character.serializer()), characters))
                    Log.i(TAG, "Backup written: ${file.absolutePath}")
                }
            },
            onBackupFailure = { Log.e(TAG, "Character backup failed; continuing rollback", it) },
        )
    }

    internal suspend fun runIfNeeded(
        store: SettingsStore,
        backup: suspend (List<Character>) -> Unit,
        onBackupFailure: (Exception) -> Unit,
    ) = lock.withLock {
        while (true) {
            val snapshot = store.awaitLoaded()
            if (snapshot.characterRollbackVersion >= VERSION) return@withLock
            if (snapshot.characters.isNotEmpty()) {
                try {
                    backup(snapshot.characters)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    // The task explicitly makes backup best effort, rather than blocking conversion.
                    onBackupFailure(e)
                }
            }
            currentCoroutineContext().ensureActive()
            var completed = false
            store.update { current ->
                when {
                    current.characterRollbackVersion >= VERSION -> {
                        completed = true
                        current
                    }
                    // If an import/edit raced the backup, back up that new list before converting it.
                    current.characters != snapshot.characters -> current
                    else -> {
                        completed = true
                        if (current.characters.isEmpty()) {
                            current.copy(characterRollbackVersion = VERSION)
                        } else {
                            current.copy(
                                assistants =
                                current.assistants + current.characters.map { it.toRollbackAssistant(current) },
                                characters = emptyList(),
                                characterId = null,
                                deletedCharacterIds = emptySet(),
                                uiMode = if (current.uiMode == UiMode.ROLE) UiMode.CHAT else current.uiMode,
                                defaultMode = if (current.defaultMode ==
                                    UiMode.ROLE) {
                                    UiMode.CHAT
                                } else {
                                    current.defaultMode
                                },
                                characterRollbackVersion = VERSION,
                            )
                        }
                    }
                }
            }
            if (completed) return@withLock
        }
    }
}
