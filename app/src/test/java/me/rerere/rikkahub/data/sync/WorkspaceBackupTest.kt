package me.rerere.rikkahub.data.sync

import kotlinx.coroutines.runBlocking
import me.rerere.rikkahub.data.datastore.PulseConfig
import me.rerere.rikkahub.data.datastore.Settings
import me.rerere.rikkahub.data.datastore.WebDavConfig
import me.rerere.rikkahub.data.db.entity.WorkspaceEntity
import me.rerere.rikkahub.data.model.Assistant
import me.rerere.rikkahub.data.model.Character
import me.rerere.rikkahub.data.model.Group
import me.rerere.rikkahub.data.sync.s3.S3Config
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.nio.file.Files
import kotlin.uuid.Uuid

class WorkspaceBackupTest {
    @get:Rule val temporary = TemporaryFolder()
    private val files get() = File(temporary.root, "files")
    private fun write(path: String, value: String = path): File = File(temporary.root, path).apply {
        parentFile!!.mkdirs(); writeText(value)
    }
    private fun row(root: String, owner: String? = null) = WorkspaceEntity(
        id = Uuid.random().toString(), root = root, owner = owner, name = "Same display name", createdAt = 1, updatedAt = 1,
    )
    private fun entry(type: String, id: String, path: String = "nested/file.txt") =
        requireNotNull(parseWorkspaceBackupEntry("workspaces/$type/$id/files/$path"))

    @Test fun ownerIdsAreDistinctFromWorkspaceIdsRootsAndNamesForAllFiveScopes() {
        val chat = row("chat-root", "chat"); val group = row("group-root", "group")
        val character = row("role-root", "character"); val pulse = row("pulse-root", "pulse"); val unassigned = row("free-root")
        val assistant = Assistant(workspaceId = Uuid.parse(chat.id))
        val groupOwner = Group(workspaceId = Uuid.parse(group.id))
        val role = Character(workspaceId = Uuid.parse(character.id))
        val settings = Settings(assistants = listOf(assistant), groups = listOf(groupOwner), characters = listOf(role),
            pulse = PulseConfig(workspaceId = Uuid.parse(pulse.id)))
        val rows = listOf(chat, group, character, pulse, unassigned)
        for (ws in rows) {
            write("files/workspaces/${ws.root}/files/top.txt")
            write("files/workspaces/${ws.root}/files/nested/file.txt")
            write("files/workspaces/${ws.root}/linux/etc/passwd")
        }
        val pairs = listOf("chat" to assistant.id.toString(), "group" to groupOwner.id.toString(),
            "character" to role.id.toString(), "pulse" to "default", "unassigned" to unassigned.id)
        val actual = workspaceBackupFiles(files, rows, settings).map { it.second }.toSet()
        assertEquals(pairs.flatMap { (type, id) -> listOf("workspaces/$type/$id/files/top.txt", "workspaces/$type/$id/files/nested/file.txt") }.toSet(), actual)
        assertTrue(actual.none { "/linux/" in it || rows.any { ws -> ws.root in it } })
        val index = WorkspaceRestoreIndex(settings, rows)
        rows.zip(pairs).forEach { (ws, owner) ->
            assertEquals("workspaces/${ws.root}/files/nested/file.txt", index.relativeDestination(entry(owner.first, owner.second)))
        }
        assertEquals("workspaces/chat-root/files/top.txt", WorkspaceRestoreIndex(settings.copy(assistants = listOf(assistant.copy(name = "Renamed"))), rows)
            .relativeDestination(entry("chat", assistant.id.toString(), "top.txt")))
    }

    @Test fun orphanAndUnknownOwnerDowngradeToWorkspaceIdWithoutLosingFiles() {
        val rows = listOf(row("orphan", "character"), row("unknown", "future-owner"), row("unbound-pulse", "pulse"))
        rows.forEach { write("files/workspaces/${it.root}/files/file") }
        val settings = Settings(assistants = emptyList(), characters = emptyList(), groups = emptyList())
        assertEquals(rows.map { "workspaces/unassigned/${it.id}/files/file" }.toSet(),
            workspaceBackupFiles(files, rows, settings).map { it.second }.toSet())
        rows.forEach { assertEquals("workspaces/${it.root}/files/nested/file.txt",
            WorkspaceRestoreIndex(settings, rows).relativeDestination(entry("unassigned", it.id))) }
    }

    @Test fun resolutionUsesOnlyRestoredSnapshotAndSkipsMissingEntitiesRowsOrWrongOwners() {
        val ws = row("restored-root", "chat")
        val assistant = Assistant(workspaceId = Uuid.parse(ws.id))
        val settings = Settings(assistants = listOf(assistant))
        val item = entry("chat", assistant.id.toString())
        assertNull(WorkspaceRestoreIndex(settings, emptyList()).relativeDestination(item))
        assertNull(WorkspaceRestoreIndex(settings.copy(assistants = emptyList()), listOf(ws)).relativeDestination(item))
        assertNull(WorkspaceRestoreIndex(settings, listOf(ws.copy(owner = "group"))).relativeDestination(item))
        assertNull(WorkspaceRestoreIndex(settings, listOf(ws)).relativeDestination(entry("pulse", "unexpected")))
        assertNull(WorkspaceRestoreIndex(settings, listOf(ws)).relativeDestination(entry("unassigned", "missing-id")))
        assertEquals("workspaces/restored-root/files/nested/file.txt", WorkspaceRestoreIndex(settings, listOf(ws)).relativeDestination(item))
    }

    @Test fun severalEntitiesCanResolveOneWorkspaceButExportHasOneCanonicalOwner() {
        val ws = row("shared", "chat")
        val a = Assistant(workspaceId = Uuid.parse(ws.id)); val b = Assistant(workspaceId = Uuid.parse(ws.id))
        val settings = Settings(assistants = listOf(a, b))
        assertEquals(WorkspaceBackupOwner("chat", a.id.toString()), workspaceBackupOwner(ws, settings))
        assertEquals("workspaces/shared/files/nested/file.txt", WorkspaceRestoreIndex(settings, listOf(ws)).relativeDestination(entry("chat", b.id.toString())))
    }

    @Test fun missingEmptyAndUnregisteredDirectoriesAreSkippedAndSshIsNotDownloaded() {
        val empty = row("empty")
        assertTrue(workspaceBackupFiles(files, listOf(empty), Settings()).none())
        File(files, "workspaces/empty/files").mkdirs()
        write("files/workspaces/not-in-db/files/user-file")
        val ssh = row("ssh").copy(type = "SSH")
        write("files/workspaces/ssh/files/stale-local-file")
        assertTrue(workspaceBackupFiles(files, listOf(empty, ssh), Settings()).none())
    }

    @Test fun symlinkDirectoriesFilesAndWorkspaceRootsAreNotFollowedEvenWhenTheyPointInside() {
        val a = row("first"); val b = row("second"); val c = row("third")
        val rootfs = write("files/workspaces/first/linux/secret")
        write("files/workspaces/first/files/ok.txt")
        val base = File(files, "workspaces"); val root = File(base, "first/files")
        Files.createSymbolicLink(File(root, "file-link").toPath(), rootfs.toPath())
        Files.createSymbolicLink(File(root, "dir-link").toPath(), rootfs.parentFile.toPath())
        Files.createSymbolicLink(File(base, "second").toPath(), File(base, "first").toPath())
        File(base, "third").mkdirs()
        Files.createSymbolicLink(File(base, "third/files").toPath(), root.toPath())
        assertEquals(listOf("workspaces/unassigned/${a.id}/files/ok.txt"),
            workspaceBackupFiles(files, listOf(a, b, c), Settings()).map { it.second }.toList())
    }

    @Test fun rejectsTraversalButIgnoresRootfsUnknownSectionsAndLegacyBackups() {
        assertNotNull(parseWorkspaceBackupEntry("workspaces/chat/id/files/a.txt"))
        for (path in listOf("workspaces/chat/id/linux/etc/passwd", "workspaces/future/id/files/a", "workspaces/old-root/files/a", "upload/photo")) {
            assertNull(path, parseWorkspaceBackupEntry(path))
        }
        for (path in listOf("workspaces/chat/id/linux/../../etc", "workspaces/../id/files/a", "workspaces/chat/id/files/../linux/etc",
            "workspaces/chat/id/files/./a", "workspaces/chat//files/a", "workspaces/chat/id/files/C:\\a")) {
            assertThrows(path, IllegalArgumentException::class.java) { parseWorkspaceBackupEntry(path) }
        }
        assertThrows(IllegalArgumentException::class.java) { PendingRestore.resolveInside(temporary.root, "/absolute") }
        val ws = row("../../outside")
        assertThrows(IllegalArgumentException::class.java) {
            WorkspaceRestoreIndex(Settings(), listOf(ws)).relativeDestination(entry("unassigned", ws.id))
        }
    }

    @Test fun restoresMappedRootWithoutDeletingRootfsOrUnselectedFilesAndCanRollback() = runBlocking {
        val ws = row("first", "character"); val role = Character(workspaceId = Uuid.parse(ws.id))
        val index = WorkspaceRestoreIndex(Settings(characters = listOf(role)), listOf(ws))
        val path = requireNotNull(index.relativeDestination(entry("character", role.id.toString(), "replaced.txt")))
        write("files/workspaces/first/linux/rootfs.txt", "keep rootfs")
        write("files/workspaces/first/files/replaced.txt", "old")
        write("files/workspaces/first/files/untouched.txt", "keep")
        val restore = PendingRestore(File(temporary.root, "restore"), File(temporary.root, "database/main"), files)
        fun stage() {
            val directory = restore.createStagingDirectory()
            PendingRestore.resolveInside(File(directory, "payload/files"), path).apply { parentFile!!.mkdirs(); writeText("new") }
            File(directory, "settings.json").writeText("settings")
            restore.publish(directory)
        }
        stage()
        assertThrows(RestoreFailedException::class.java) {
            runBlocking { restore.apply { error("Simulated settings write failure") } }
        }
        assertEquals("old", File(files, "workspaces/first/files/replaced.txt").readText())
        assertEquals("keep rootfs", File(files, "workspaces/first/linux/rootfs.txt").readText())
        stage(); assertTrue(restore.apply { })
        assertEquals("new", File(files, "workspaces/first/files/replaced.txt").readText())
        assertEquals("keep", File(files, "workspaces/first/files/untouched.txt").readText())
        assertEquals("keep rootfs", File(files, "workspaces/first/linux/rootfs.txt").readText())
    }

    @Test fun restoreDestinationCannotFollowSymlinkIntoRootfsOrAnotherDirectory() {
        val rootfs = write("files/workspaces/first/linux/secret")
        File(files, "workspaces/first/files").mkdirs()
        Files.createSymbolicLink(File(files, "workspaces/first/files/linked").toPath(), rootfs.parentFile.toPath())
        assertThrows(IllegalArgumentException::class.java) { PendingRestore.resolveInside(files, "workspaces/first/files/linked/secret") }
        assertEquals("files/workspaces/first/linux/secret", rootfs.readText())
    }

    @Test fun newOptionIsLastAndOptInButAlwaysForcesDatabaseWhenSelected() {
        assertEquals(listOf("DATABASE", "FILES", "WORKSPACES"), WebDavConfig.BackupItem.entries.map { it.name })
        assertEquals(listOf("DATABASE", "FILES", "WORKSPACES"), S3Config.BackupItem.entries.map { it.name })
        assertEquals(listOf(WebDavConfig.BackupItem.DATABASE, WebDavConfig.BackupItem.FILES), WebDavConfig().items)
        assertEquals(listOf(S3Config.BackupItem.DATABASE, S3Config.BackupItem.FILES), S3Config().items)
        val db = WebDavConfig.BackupItem.DATABASE; val ws = WebDavConfig.BackupItem.WORKSPACES
        assertEquals(listOf(ws, db), listOf(ws).withWorkspaceDatabaseDependency(db, ws))
        assertEquals(listOf(db, ws), listOf(db, ws).withWorkspaceDatabaseDependency(db, ws))
        assertEquals(emptyList<WebDavConfig.BackupItem>(), emptyList<WebDavConfig.BackupItem>().withWorkspaceDatabaseDependency(db, ws))
    }
}
