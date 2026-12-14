package me.rerere.rikkahub.data.workspace

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.yield
import org.junit.Assert.*
import org.junit.Test
import org.junit.Rule
import org.junit.rules.Timeout

class WorkspaceActivityGateTest {
    @get:Rule val timeout: Timeout = Timeout.seconds(20)
    @Test fun differentWorkspacesShareConcurrently() = runBlocking {
        val gate = WorkspaceActivityGate()
        gate.withShared("A") {
            gate.withExclusive("B") { gate.withShared("C") { assertEquals(3, gate.trackedWorkspaceCount()) } }
        }
        assertEquals(0, gate.trackedWorkspaceCount())
    }

    @Test fun sameWorkspaceSharedOperationsDoNotSerialize() = runBlocking {
        val gate = WorkspaceActivityGate()
        gate.withShared("A") {
            val second = async(start = CoroutineStart.UNDISPATCHED) { gate.withShared("A") { 42 } }
            assertTrue(second.isCompleted)
            assertEquals(42, second.await())
        }
        assertEquals(0, gate.trackedWorkspaceCount())
    }

    @Test fun writerWaitsForEveryExistingReader() = runBlocking {
        val gate = WorkspaceActivityGate()
        val releaseFirst = CompletableDeferred<Unit>()
        val releaseSecond = CompletableDeferred<Unit>()
        val first = launch(start = CoroutineStart.UNDISPATCHED) { gate.withShared("A") { releaseFirst.await() } }
        val second = launch(start = CoroutineStart.UNDISPATCHED) { gate.withShared("A") { releaseSecond.await() } }
        val entered = CompletableDeferred<Unit>()
        val writer = launch(start = CoroutineStart.UNDISPATCHED) { gate.withExclusive("A") { entered.complete(Unit) } }
        assertFalse(entered.isCompleted)
        releaseFirst.complete(Unit)
        first.join()
        assertFalse(entered.isCompleted)
        releaseSecond.complete(Unit)
        second.join()
        writer.join()
        assertTrue(entered.isCompleted)
        assertEquals(0, gate.trackedWorkspaceCount())
    }

    @Test fun queuedWriterHasPriorityOverNewReaders() = runBlocking {
        val gate = WorkspaceActivityGate()
        val releaseReader = CompletableDeferred<Unit>()
        val releaseWriter = CompletableDeferred<Unit>()
        val reader = launch(start = CoroutineStart.UNDISPATCHED) { gate.withShared("A") { releaseReader.await() } }
        val writerEntered = CompletableDeferred<Unit>()
        val writer = launch(start = CoroutineStart.UNDISPATCHED) {
            gate.withExclusive("A") { writerEntered.complete(Unit); releaseWriter.await() }
        }
        val lateEntered = CompletableDeferred<Unit>()
        val late = launch(start = CoroutineStart.UNDISPATCHED) { gate.withShared("A") { lateEntered.complete(Unit) } }
        assertFalse(lateEntered.isCompleted)
        releaseReader.complete(Unit)
        reader.join()
        writerEntered.await()
        assertFalse(lateEntered.isCompleted)
        releaseWriter.complete(Unit)
        writer.join()
        late.join()
        assertTrue(lateEntered.isCompleted)
        assertEquals(0, gate.trackedWorkspaceCount())
    }

    @Test fun exclusiveHoldersNeverOverlap() = runBlocking {
        val gate = WorkspaceActivityGate()
        val release = CompletableDeferred<Unit>()
        val first = launch(start = CoroutineStart.UNDISPATCHED) { gate.withExclusive("A") { release.await() } }
        val entered = CompletableDeferred<Unit>()
        val second = launch(start = CoroutineStart.UNDISPATCHED) { gate.withExclusive("A") { entered.complete(Unit) } }
        assertFalse(entered.isCompleted)
        release.complete(Unit)
        first.join()
        second.join()
        assertTrue(entered.isCompleted)
        assertEquals(0, gate.trackedWorkspaceCount())
    }

    @Test fun busyTimeoutDoesNotCancelTheReaderOrLeakWriterPriority() = runBlocking {
        val gate = WorkspaceActivityGate()
        gate.withShared("A") {
            val failure = runCatching { gate.withExclusive("A", timeoutMillis = 20) {} }.exceptionOrNull()
            assertTrue(failure is WorkspaceBusyException)
            // The timed-out writer no longer prevents another shared operation.
            withTimeout(1_000) { gate.withShared("A") {} }
        }
        assertEquals(0, gate.trackedWorkspaceCount())
    }

    @Test fun exclusiveTimeoutOnlyAppliesToAcquisition() = runBlocking {
        val gate = WorkspaceActivityGate()
        assertEquals(42, gate.withExclusive("A", timeoutMillis = 20) { delay(60); 42 })
        assertEquals(0, gate.trackedWorkspaceCount())
    }

    @Test fun parentTimeoutRemainsCancellationNotBusy() = runBlocking {
        val gate = WorkspaceActivityGate()
        gate.withShared("A") {
            val failure = runCatching { withTimeout(20) { gate.withExclusive("A", timeoutMillis = 10_000) {} } }.exceptionOrNull()
            assertTrue(failure is TimeoutCancellationException)
        }
        assertEquals(0, gate.trackedWorkspaceCount())
    }

    @Test fun cancelledWaitingWriterReleasesPriority() = runBlocking {
        val gate = WorkspaceActivityGate()
        gate.withShared("A") {
            val writer = launch(start = CoroutineStart.UNDISPATCHED) { gate.withExclusive("A") { fail("cancelled writer entered") } }
            writer.cancelAndJoin()
            withTimeout(1_000) { gate.withShared("A") {} }
        }
        assertEquals(0, gate.trackedWorkspaceCount())
    }

    @Test fun cancelledWaitingReaderDoesNotKeepAnEntryAlive() = runBlocking {
        val gate = WorkspaceActivityGate()
        gate.withExclusive("A") {
            val reader = launch(start = CoroutineStart.UNDISPATCHED) { gate.withShared("A") { fail("cancelled reader entered") } }
            reader.cancelAndJoin()
        }
        assertEquals(0, gate.trackedWorkspaceCount())
    }

    @Test fun failedBodiesReleaseBothKindsOfPermit() = runBlocking {
        val gate = WorkspaceActivityGate()
        assertTrue(runCatching { gate.withShared("A") { error("read failed") } }.isFailure)
        assertTrue(runCatching { gate.withExclusive("A") { error("write failed") } }.isFailure)
        withTimeout(1_000) { gate.withExclusive("A") {} }
        assertEquals(0, gate.trackedWorkspaceCount())
    }

    @Test fun cancellingHolderReleasesPermit() = runBlocking {
        val gate = WorkspaceActivityGate()
        for (exclusive in listOf(false, true)) {
            val holder = launch(start = CoroutineStart.UNDISPATCHED) {
                if (exclusive) gate.withExclusive("A") { CompletableDeferred<Unit>().await() }
                else gate.withShared("A") { CompletableDeferred<Unit>().await() }
            }
            holder.cancelAndJoin()
            withTimeout(1_000) { gate.withExclusive("A") {} }
            assertEquals(0, gate.trackedWorkspaceCount())
        }
    }

    @Test fun racingWaitersAndEntryRecreationKeepOneGatePerId() = runBlocking {
        val gate = WorkspaceActivityGate()
        val monitor = Any()
        var readers = 0
        var writers = 0
        withTimeout(10_000) {
            coroutineScope {
                (0 until 160).map { index ->
                    async(Dispatchers.Default) {
                        if (index % 4 == 0) {
                            gate.withExclusive("A") {
                                synchronized(monitor) { assertEquals(0, readers); assertEquals(0, writers); writers++ }
                                yield()
                                synchronized(monitor) { writers-- }
                            }
                        } else {
                            gate.withShared("A") {
                                synchronized(monitor) { assertEquals(0, writers); readers++ }
                                yield()
                                synchronized(monitor) { readers-- }
                            }
                        }
                    }
                }.awaitAll()
            }
        }
        repeat(20) { gate.withExclusive("A") {}; gate.withShared("A") {} }
        assertEquals(0, gate.trackedWorkspaceCount())
    }
}
