package me.rerere.rikkahub.data.repository

import java.io.File
import java.io.IOException
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import me.rerere.rikkahub.data.datastore.Settings
import me.rerere.rikkahub.data.db.dao.WorkspaceDAO
import me.rerere.rikkahub.data.db.entity.WorkspaceEntity
import me.rerere.rikkahub.data.workspace.WorkspaceActivityGate
import me.rerere.rikkahub.data.workspace.WorkspaceBusyException
import me.rerere.workspace.RootfsInstaller
import me.rerere.workspace.WorkspaceCommandResult
import me.rerere.workspace.WorkspaceManager
import me.rerere.workspace.WorkspaceShellContext
import me.rerere.workspace.WorkspaceShellRunner
import me.rerere.workspace.WorkspaceShellStatus
import me.rerere.workspace.WorkspaceStorageArea
import me.rerere.workspace.rootfs.RootfsArch
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.rules.Timeout

class WorkspaceConcurrencyTest {
    @get:Rule val temp = TemporaryFolder()
    @get:Rule val timeout: Timeout = Timeout.seconds(20)

    private class Dao : WorkspaceDAO {
        private val rows = MutableStateFlow<List<WorkspaceEntity>>(emptyList())
        override fun listFlow(): Flow<List<WorkspaceEntity>> = rows
        override suspend fun getAll() = rows.value
        override suspend fun getById(id: String) = rows.value.firstOrNull { it.id == id }
        override suspend fun upsert(workspace: WorkspaceEntity) = synchronized(rows) {
            rows.value = rows.value.filterNot { it.id == workspace.id } + workspace
        }
        override suspend fun deleteById(id: String): Int = synchronized(rows) {
            val count = rows.value.count { it.id == id }
            rows.value = rows.value.filterNot { it.id == id }
            count
        }
        override suspend fun updateShellStatus(id: String, shellStatus: String, updatedAt: Long): Int = synchronized(rows) {
            if (rows.value.none { it.id == id }) 0 else {
                rows.value = rows.value.map { if (it.id == id) it.copy(shellStatus = shellStatus, updatedAt = updatedAt) else it }
                1
            }
        }
        override suspend fun setShellCompatibilityMode(id: String, enabled: Boolean, updatedAt: Long): Int = synchronized(rows) {
            if (rows.value.none { it.id == id }) 0 else {
                rows.value = rows.value.map { if (it.id == id) it.copy(shellCompatibilityMode = enabled, updatedAt = updatedAt) else it }
                1
            }
        }
    }

    private inner class Fixture(waitMillis: Long = 30_000) {
        val dao = Dao()
        val gate = WorkspaceActivityGate(waitMillis)
        val started = CompletableDeferred<Unit>()
        val release = CountDownLatch(1)
        val interrupted = AtomicBoolean()
        val manager = WorkspaceManager(temp.newFolder(), shellRunner = object : WorkspaceShellRunner {
            override fun execute(context: WorkspaceShellContext): WorkspaceCommandResult {
                if (context.command == "hold") {
                    started.complete(Unit)
                    try {
                        check(release.await(10, TimeUnit.SECONDS)) { "fixture was not released" }
                    } catch (e: InterruptedException) {
                        interrupted.set(true)
                        throw e
                    }
                }
                return WorkspaceCommandResult(0, context.command, "", false)
            }
        })
        var settings = Settings()
        val repository = WorkspaceRepository(
            dao, manager, RootfsInstaller(manager, deviceArch = { RootfsArch.ARM64 }),
            { settings = it(settings) }, null, gate,
        )

        suspend fun ready(name: String): WorkspaceEntity {
            val workspace = repository.create(name, "chat")
            File(manager.linuxDir(workspace.root), "bin").mkdirs()
            File(manager.linuxDir(workspace.root), "bin/sh").writeText("fixture")
            val ready = workspace.copy(shellStatus = WorkspaceShellStatus.READY.name)
            dao.upsert(ready)
            repository.writeText(ready.id, "keep.txt", name, true)
            return ready
        }
    }

    @Test fun runningCommandAllowsSameAndOtherWorkspaceReadsWritesAndCommands() = runBlocking {
        val f = Fixture()
        val a = f.ready("A")
        val b = f.ready("B")
        val command = async { f.repository.executeCommand(a.id, "hold") }
        try {
            withTimeout(3_000) {
                f.started.await()
                assertEquals("A", f.repository.readText(a.id, "keep.txt"))
                assertEquals("B", f.repository.readText(b.id, "keep.txt"))
                assertEquals(1, f.repository.listFiles(a.id, WorkspaceStorageArea.FILES, "").size)
                f.repository.writeText(b.id, "new.txt", "new", true)
                f.repository.moveFile(b.id, "new.txt", "moved.txt", false)
                assertEquals("quick-A", f.repository.executeCommand(a.id, "quick-A").stdout)
                assertEquals("quick-B", f.repository.executeCommand(b.id, "quick-B").stdout)
            }
            assertFalse(command.isCompleted)
        } finally { f.release.countDown() }
        command.await()
        assertEquals(0, f.gate.trackedWorkspaceCount())
    }

    @Test fun deleteWaitsOnlyForItsWorkspaceAndQueuedOperationsRecheckTheDatabase() = runBlocking {
        val f = Fixture()
        val a = f.ready("A")
        val b = f.ready("B")
        val command = async { f.repository.executeCommand(a.id, "hold") }
        try {
            f.started.await()
            val deletion = async(Dispatchers.IO, start = CoroutineStart.UNDISPATCHED) { f.repository.delete(a.id) }
            val lateRead = async(Dispatchers.IO, start = CoroutineStart.UNDISPATCHED) { runCatching { f.repository.readText(a.id, "keep.txt") } }
            val lateRename = async(Dispatchers.IO, start = CoroutineStart.UNDISPATCHED) { f.repository.rename(a.id, "stale") }
            assertFalse(deletion.isCompleted)
            assertFalse(lateRead.isCompleted)
            assertFalse(lateRename.isCompleted)
            withTimeout(3_000) {
                assertTrue(f.repository.delete(b.id))
                assertNotNull(f.repository.create("C"))
            }
            assertTrue(f.manager.workspaceDir(a.root).exists())
            f.release.countDown()
            command.await()
            assertTrue(deletion.await())
            assertTrue(lateRead.await().exceptionOrNull()?.message.orEmpty().contains("Workspace not found"))
            assertFalse(lateRename.await())
            assertNull(f.dao.getById(a.id))
            assertFalse(f.manager.workspaceDir(a.root).exists())
        } finally { f.release.countDown() }
        assertEquals(0, f.gate.trackedWorkspaceCount())
    }

    @Test fun deleteTimeoutIsExplicitAndNeverStopsTheRunningCommand() = runBlocking {
        val f = Fixture(waitMillis = 25)
        val a = f.ready("A")
        val command = async { f.repository.executeCommand(a.id, "hold") }
        try {
            f.started.await()
            val failure = runCatching { f.repository.delete(a.id) }.exceptionOrNull()
            assertTrue(failure is WorkspaceBusyException)
            assertTrue(failure!!.message.orEmpty().contains("请先停止后再删除"))
            assertFalse(command.isCompleted)
            assertFalse(f.interrupted.get())
            assertNotNull(f.dao.getById(a.id))
            assertEquals("A", f.repository.readText(a.id, "keep.txt"))
        } finally { f.release.countDown() }
        command.await()
        assertTrue(f.repository.delete(a.id))
        assertEquals(0, f.gate.trackedWorkspaceCount())
    }

    @Test fun rootfsInstallationIsExclusiveAndDoesNotBlockAnotherWorkspace() = runBlocking {
        val f = Fixture()
        val a = f.ready("A")
        val b = f.ready("B")
        val installing = CompletableDeferred<Unit>()
        val releaseInstall = CountDownLatch(1)
        val install = async {
            runCatching {
                f.repository.installLocalRootfs(a.id, "fixture.tar.gz", null, {
                    installing.complete(Unit)
                    check(releaseInstall.await(10, TimeUnit.SECONDS))
                    throw IOException("fixture stops before extraction")
                })
            }
        }
        try {
            installing.await()
            val queued = async(Dispatchers.IO, start = CoroutineStart.UNDISPATCHED) { f.repository.executeCommand(a.id, "after-install") }
            val integrity = async(Dispatchers.IO, start = CoroutineStart.UNDISPATCHED) { f.repository.checkIntegrity() }
            assertFalse(queued.isCompleted)
            assertFalse(integrity.isCompleted)
            assertEquals(WorkspaceShellStatus.INSTALLING.name, f.dao.getById(a.id)!!.shellStatus)
            withTimeout(3_000) {
                assertEquals("B", f.repository.readText(b.id, "keep.txt"))
                assertEquals("other", f.repository.executeCommand(b.id, "other").stdout)
            }
            releaseInstall.countDown()
            assertTrue(install.await().exceptionOrNull() is IOException)
            assertEquals("after-install", queued.await().stdout)
            integrity.await()
            assertEquals(WorkspaceShellStatus.READY.name, f.dao.getById(a.id)!!.shellStatus)
        } finally { releaseInstall.countDown() }
        assertEquals(0, f.gate.trackedWorkspaceCount())
    }

    @Test fun cancellingCommandInterruptsItAndReleasesItsWorkspace() = runBlocking {
        val f = Fixture()
        val a = f.ready("A")
        val command = async { f.repository.executeCommand(a.id, "hold") }
        try {
            f.started.await()
            command.cancelAndJoin()
            assertTrue(f.interrupted.get())
            assertTrue(f.repository.delete(a.id))
        } finally { f.release.countDown() }
        assertEquals(0, f.gate.trackedWorkspaceCount())
    }

    @Test fun boundFileTransferPreventsOwnerChangeAndRevalidatesAfterWaiting() = runBlocking {
        val f = Fixture()
        val a = f.ready("A")
        val transfer = async {
            f.repository.withBoundLocalFiles(a) {
                f.started.complete(Unit)
                check(f.release.await(10, TimeUnit.SECONDS))
            }
        }
        try {
            f.started.await()
            val changeOwner = async(Dispatchers.IO, start = CoroutineStart.UNDISPATCHED) { f.repository.setOwner(a.id, "group") }
            val stale = async(Dispatchers.IO, start = CoroutineStart.UNDISPATCHED) { runCatching { f.repository.withBoundLocalFiles(a) {} } }
            assertFalse(changeOwner.isCompleted)
            assertFalse(stale.isCompleted)
            f.release.countDown()
            transfer.await()
            assertTrue(changeOwner.await())
            assertTrue(stale.await().exceptionOrNull() is IllegalArgumentException)
        } finally { f.release.countDown() }
        assertEquals(0, f.gate.trackedWorkspaceCount())
    }
}
