package me.rerere.rikkahub.data.workspace

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

class WorkspaceBusyException(message: String) : IllegalStateException(message)

/**
 * Per-workspace, writer-priority coroutine gate. Never acquire it recursively for the same ID.
 * The registry mutex only protects bookkeeping; no operation or wait runs while it is held.
 */
class WorkspaceActivityGate(private val exclusiveTimeoutMillis: Long = 30_000L) {
    private class Entry {
        // Includes holders AND waiters: an entry cannot be replaced while a waiter still uses it.
        var references = 0
        var shared = 0
        var writersWaiting = 0
        var writerHeld = false
        var changed = CompletableDeferred<Unit>()

        fun signal() {
            val previous = changed
            changed = CompletableDeferred()
            previous.complete(Unit)
        }
    }

    private val mutex = Mutex()
    private val entries = mutableMapOf<String, Entry>()

    suspend fun <T> withShared(id: String, block: suspend () -> T): T =
        withPermit(id, exclusive = false, timeoutMillis = 0, busyMessage = "", block = block)

    suspend fun <T> withExclusive(
        id: String,
        timeoutMillis: Long = exclusiveTimeoutMillis,
        busyMessage: String = "工作区仍有操作在执行，请先停止后再试",
        block: suspend () -> T,
    ): T {
        require(timeoutMillis > 0) { "Workspace wait timeout must be positive" }
        return withPermit(id, exclusive = true, timeoutMillis, busyMessage, block)
    }

    private suspend fun <T> withPermit(
        id: String,
        exclusive: Boolean,
        timeoutMillis: Long,
        busyMessage: String,
        block: suspend () -> T,
    ): T {
        val entry = mutex.withLock {
            entries.getOrPut(id) { Entry() }.also {
                it.references++
                if (exclusive) it.writersWaiting++
            }
        }
        var acquired = false
        suspend fun acquire() {
            while (true) {
                val waitFor = mutex.withLock {
                    val available = !entry.writerHeld &&
                        if (exclusive) entry.shared == 0 else entry.writersWaiting == 0
                    if (available) {
                        if (exclusive) {
                            entry.writersWaiting--
                            entry.writerHeld = true
                        } else {
                            entry.shared++
                        }
                        acquired = true
                        null
                    } else {
                        entry.changed
                    }
                } ?: return
                waitFor.await()
            }
        }
        try {
            if (exclusive) {
                // Only acquisition is timed. Parent cancellation is not converted into a busy error.
                val entered = withTimeoutOrNull(timeoutMillis) {
                    acquire()
                    true
                } ?: false
                if (!entered) throw WorkspaceBusyException(busyMessage)
            } else {
                acquire()
            }
            currentCoroutineContext().ensureActive()
            return block()
        } finally {
            // Also handles cancellation racing with a successful grant, before acquire returns.
            withContext(NonCancellable) {
                mutex.withLock {
                    if (acquired) {
                        if (exclusive) entry.writerHeld = false else entry.shared--
                    } else if (exclusive) {
                        entry.writersWaiting--
                    }
                    entry.references--
                    entry.signal()
                    if (entry.references == 0) {
                        check(entries[id] === entry)
                        entries.remove(id)
                    }
                }
            }
        }
    }

    internal suspend fun trackedWorkspaceCount(): Int = mutex.withLock { entries.size }
}
