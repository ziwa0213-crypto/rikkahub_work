package me.rerere.rikkahub.data.ai

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import me.rerere.rikkahub.data.model.Conversation
import org.junit.Assert.*
import org.junit.Test
import kotlin.uuid.Uuid

class CompressedMemorySchedulerTest {
    private val chat = Conversation(assistantId = Uuid.random(), messageNodes = emptyList())
    private class Worker(private val id: Uuid) : MemoryConsolidationWorker {
        var pending = true
        var retry = true
        var failure: Exception? = null
        var failFirst = false
        var calls = 0
        var gate: CompletableDeferred<Unit>? = null
        var batchEnd = Long.MAX_VALUE
        val boundaries = mutableListOf<Long?>()
        override suspend fun pendingOf(conversation: Conversation) = item()
        private fun item() = if (pending) PendingMemoryConversation(id, "store", 1, retryOnFailure = retry) else null
        override suspend fun pendingCompressed(conversationId: Uuid, throughTime: Long) = item()?.copy(throughTime = throughTime)
        override suspend fun memoryIdsWithUpdates() = listOf("store")
        override suspend fun findPending(memoryId: String) = listOfNotNull(item())
        override suspend fun markConsolidated(conversation: Conversation) { pending = false }
        override suspend fun consolidate(memoryId: String, conversationIds: Set<Uuid>, fullReview: Boolean) =
            consolidateThrough(memoryId, conversationIds, fullReview, emptyMap())
        override suspend fun consolidateThrough(memoryId: String, conversationIds: Set<Uuid>, fullReview: Boolean,
            throughTimes: Map<Uuid, Long>): MemoryConsolidationRun {
            calls++
            val target = throughTimes[id]
            boundaries += target
            gate?.await()
            failure?.let { throw it }
            if (failFirst && calls == 1) error("first attempt failed")
            val through = minOf(target ?: Long.MAX_VALUE, batchEnd)
            if (through >= (target ?: 0L)) pending = false else batchEnd = target!!
            return MemoryConsolidationRun(memoryId, 0, fullReview, advancedConversations = setOf(id),
                consolidatedThrough = mapOf(id to through))
        }
    }

    @Test fun midTurnDoesNotRunBeforeTurnFinishes() = runTest {
        val worker = Worker(chat.id)
        val scheduler = MemoryConsolidationScheduler(backgroundScope, worker)
        scheduler.onCompressed(chat.id, 100, midTurn = true)
        runCurrent()
        assertEquals(0, worker.calls)
        scheduler.onTurnFinished(chat)
        runCurrent()
        assertEquals(listOf(100L), worker.boundaries)
    }

    @Test fun compressionIsAsyncAndRunsSuccessiveBatchesThroughItsBoundary() = runTest {
        val worker = Worker(chat.id).apply { batchEnd = 50 }
        val scheduler = MemoryConsolidationScheduler(backgroundScope, worker)
        scheduler.onCompressed(chat.id, 100)
        assertEquals(0, worker.calls)
        runCurrent()
        assertEquals(listOf(100L, 100L), worker.boundaries)
        assertFalse(worker.pending)
    }

    @Test fun nonPulseFailureRetriesExactlyOnceAndKeepsPendingAfterTwoFailures() = runTest {
        val worker = Worker(chat.id).apply { failure = IllegalStateException("failure") }
        val scheduler = MemoryConsolidationScheduler(backgroundScope, worker)
        scheduler.onCompressed(chat.id, 100)
        runCurrent()
        assertEquals(2, worker.calls)
        assertTrue(worker.pending)
        assertTrue(scheduler.statusOf("store").first().lastRun!!.compressed)
        scheduler.onAppHidden()
        advanceTimeBy(180_000)
        runCurrent()
        assertEquals(2, worker.calls)
    }

    @Test fun transientFailureSucceedsOnOnlyRetry() = runTest {
        val worker = Worker(chat.id).apply { failFirst = true }
        val scheduler = MemoryConsolidationScheduler(backgroundScope, worker)
        scheduler.onCompressed(chat.id, 100)
        runCurrent()
        assertEquals(2, worker.calls)
        assertFalse(worker.pending)
        assertNull(scheduler.statusOf("store").first().lastRun!!.error)
    }

    @Test fun budgetRejectionNeverRetriesOrAdvances() = runTest {
        val worker = Worker(chat.id).apply {
            failure = BackgroundContextBudgetExceeded(BackgroundRequestBudget(100, 20, 200))
        }
        val scheduler = MemoryConsolidationScheduler(backgroundScope, worker)
        scheduler.onCompressed(chat.id, 100)
        runCurrent()
        assertEquals(1, worker.calls)
        assertTrue(worker.pending)
        assertNull(scheduler.statusOf("store").first().lastRun)
    }

    @Test fun cancelledGenerationDoesNotRetryOrDropPending() = runTest {
        val worker = Worker(chat.id).apply { failure = CancellationException("cancel") }
        val scheduler = MemoryConsolidationScheduler(backgroundScope, worker)
        scheduler.onCompressed(chat.id, 100)
        runCurrent()
        assertEquals(1, worker.calls)
        assertTrue(worker.pending)
        assertFalse(scheduler.statusOf("store").first().running)
    }

    @Test fun laterCompressionDuringRunIsNotErasedByEarlierCompletion() = runTest {
        val gate = CompletableDeferred<Unit>()
        val worker = Worker(chat.id).apply { this.gate = gate }
        val scheduler = MemoryConsolidationScheduler(backgroundScope, worker)
        scheduler.onCompressed(chat.id, 100)
        runCurrent()
        scheduler.onCompressed(chat.id, 200)
        runCurrent()
        worker.gate = null
        gate.complete(Unit)
        runCurrent()
        assertEquals(listOf(100L, 200L), worker.boundaries)
    }

    @Test fun legacyFailureIsNotGivenNewRetryPolicy() = runTest {
        val worker = Worker(chat.id).apply { retry = false; failure = IllegalStateException("failure") }
        val scheduler = MemoryConsolidationScheduler(backgroundScope, worker)
        scheduler.onTurnFinished(chat)
        runCurrent()
        advanceTimeBy(120_001)
        runCurrent()
        assertEquals(1, worker.calls)
    }
}
