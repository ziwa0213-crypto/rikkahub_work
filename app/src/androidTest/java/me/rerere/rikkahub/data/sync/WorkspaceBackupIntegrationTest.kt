package me.rerere.rikkahub.data.sync

import android.content.Context
import android.content.ContextWrapper
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking
import me.rerere.rikkahub.data.datastore.Settings
import me.rerere.rikkahub.data.datastore.SettingsStore
import me.rerere.rikkahub.data.db.AppDatabase
import me.rerere.rikkahub.data.db.AppDatabaseFactory
import me.rerere.rikkahub.data.db.SQLiteConfiguration
import me.rerere.rikkahub.data.db.entity.WorkspaceEntity
import me.rerere.rikkahub.data.model.Assistant
import me.rerere.rikkahub.utils.JsonInstant
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.nio.file.Files
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream
import kotlin.uuid.Uuid

/** Private DB, settings, files and restore journal: never writes the application's live SettingsStore. */
@RunWith(AndroidJUnit4::class)
class WorkspaceBackupIntegrationTest {
    private lateinit var directory: File
    private lateinit var context: Context
    private lateinit var database: AppDatabase
    private lateinit var storeScope: CoroutineScope
    private lateinit var settings: SettingsStore
    private lateinit var manager: BackupManager
    private val restoreRoot get() = File(context.noBackupFilesDir, "backup-restore")

    @Before fun setUp() = runBlocking {
        val app = InstrumentationRegistry.getInstrumentation().targetContext
        directory = Files.createTempDirectory(app.cacheDir.toPath(), "workspace-backup-test-").toFile()
        context = object : ContextWrapper(app) {
            override fun getApplicationContext(): Context = this
            override fun getFilesDir() = File(directory, "files").apply { mkdirs() }
            override fun getCacheDir() = File(directory, "cache").apply { mkdirs() }
            override fun getNoBackupFilesDir() = File(directory, "no-backup").apply { mkdirs() }
            override fun getDatabasePath(name: String): File = if (File(name).isAbsolute) File(name)
                else File(directory, "databases/$name").also { it.parentFile!!.mkdirs() }
        }
        database = AppDatabaseFactory.create(context)
        storeScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        settings = SettingsStore(PreferenceDataStoreFactory.create(scope = storeScope) {
            File(directory, "test.preferences_pb")
        }, storeScope)
        settings.awaitLoaded()
        settings.update { it.copy(init = false, assistants = emptyList(), characters = emptyList(), groups = emptyList()) }
        manager = BackupManager(context, database, settings, JsonInstant)
    }

    @After fun tearDown() {
        database.close()
        runBlocking { storeScope.coroutineContext.job.cancelAndJoin() }
        directory.deleteRecursively()
    }

    private fun workspace(root: String, owner: String?) = WorkspaceEntity(Uuid.random().toString(), "Same name", root,
        owner = owner, createdAt = 1, updatedAt = 1)
    private fun write(path: String, value: String) = File(context.filesDir, path).apply {
        parentFile!!.mkdirs(); writeText(value)
    }
    private fun restore() = PendingRestore(restoreRoot, context.getDatabasePath(SQLiteConfiguration.DATABASE_NAME), context.filesDir)

    @Test fun workspaceExportForcesDatabaseAndUsesOwnerIdsNeverRootOrLinux() = runBlocking {
        val chat = workspace("private-root", "chat"); val orphan = workspace("orphan-root", "character")
        database.workspaceDao().upsert(chat); database.workspaceDao().upsert(orphan)
        val assistant = Assistant(workspaceId = Uuid.parse(chat.id))
        settings.update { it.copy(assistants = listOf(assistant)) }
        write("workspaces/${chat.root}/files/top.txt", "user file")
        write("workspaces/${chat.root}/linux/secret", "rootfs")
        write("workspaces/${orphan.root}/files/sub/keep.txt", "orphan file")
        val archive = manager.createBackup(includeDatabase = false, includeFiles = false, includeWorkspaces = true)
        ZipFile(archive).use { zip ->
            val names = zip.entries().asSequence().map { it.name }.toSet()
            assertEquals(setOf("settings.json", DatabaseBackup.ARCHIVE_DATABASE,
                "workspaces/chat/${assistant.id}/files/top.txt", "workspaces/unassigned/${orphan.id}/files/sub/keep.txt"), names)
        }
    }

    @Test fun restoresFromStagedIdsEvenWithWorkspaceEntriesFirstAndUnrelatedLiveState() = runBlocking {
        val workspace = workspace("snapshot-root", "chat")
        val assistant = Assistant(workspaceId = Uuid.parse(workspace.id))
        database.workspaceDao().upsert(workspace)
        settings.update { it.copy(assistants = listOf(assistant)) }
        val userFile = write("workspaces/${workspace.root}/files/top.txt", "archived")
        val rootfs = write("workspaces/${workspace.root}/linux/keep", "rootfs untouched")
        val original = manager.createBackup(false, false, true)
        val reordered = File(context.cacheDir, "reordered.zip")
        ZipFile(original).use { source -> ZipOutputStream(reordered.outputStream()).use { zip ->
            for (entry in source.entries().asSequence().toList().sortedByDescending { it.name.startsWith("workspaces/") }) {
                zip.putNextEntry(ZipEntry(entry.name)); source.getInputStream(entry).use { it.copyTo(zip) }; zip.closeEntry()
            }
            zip.putNextEntry(ZipEntry("workspaces/chat/${Uuid.random()}/files/missing.txt")); zip.write("skip".toByteArray()); zip.closeEntry()
        } }
        // An implementation using the live Settings/DAO would now select the wrong root or skip the file.
        database.workspaceDao().upsert(workspace.copy(root = "different-live-root"))
        settings.update { it.copy(assistants = emptyList()) }
        userFile.writeText("live")
        manager.stageRestore(reordered, includeDatabase = false, includeFiles = false, includeWorkspaces = true)
        assertEquals("live", userFile.readText())
        assertEquals("archived", File(restoreRoot, "pending/payload/files/workspaces/snapshot-root/files/top.txt").readText())
        assertFalse(File(restoreRoot, "pending/payload/files/files").exists())
        database.close()
        assertTrue(restore().apply { restored ->
            assertEquals(assistant.id, JsonInstant.decodeFromString<Settings>(restored).assistants.single().id)
        })
        assertEquals("archived", userFile.readText()); assertEquals("rootfs untouched", rootfs.readText())
        assertFalse(File(context.filesDir, "workspaces/different-live-root/files/top.txt").exists())
    }

    @Test fun unsafeWorkspacePathsCannotPublishOrModifyFiles() = runBlocking {
        val original = write("workspaces/keep/files/file.txt", "keep")
        val archive = File(context.cacheDir, "unsafe.zip")
        ZipOutputStream(archive.outputStream()).use { zip ->
            zip.putNextEntry(ZipEntry("workspaces/unassigned/id/files/../../linux/secret"))
            zip.write("unsafe".toByteArray()); zip.closeEntry()
        }
        assertTrue(runCatching { manager.stageRestore(archive, true, false, true) }.isFailure)
        assertFalse(File(restoreRoot, "pending").exists()); assertEquals("keep", original.readText())
    }
}
