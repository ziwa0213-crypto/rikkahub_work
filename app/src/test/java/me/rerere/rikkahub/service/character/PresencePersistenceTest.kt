package me.rerere.rikkahub.service.character

import kotlinx.coroutines.*
import me.rerere.ai.core.MessageRole
import me.rerere.ai.ui.UIMessage
import me.rerere.ai.ui.UIMessagePart
import me.rerere.ai.ui.ToolApprovalState
import me.rerere.rikkahub.data.model.Conversation
import me.rerere.rikkahub.data.model.MessageNode
import me.rerere.rikkahub.service.ConversationSession
import me.rerere.rikkahub.service.FakeConversationStore
import org.junit.Assert.*
import org.junit.Test
import kotlin.uuid.Uuid

class PresencePersistenceTest {
    @Test fun `confirmation and memory cleanup finish before a competing idle flush`() = runBlocking {
        val id = Uuid.random()
        val existing = Conversation.ofId(id).copy(title = "existing")
        val store = FakeConversationStore(existing).apply { beforeWrite = { error("transaction rejected") } }
        val session = ConversationSession(id, existing, this, store, {})
        session.initialize(load = { existing })
        val message = UIMessage.assistant("must never be resurrected")
        val verifying = CompletableDeferred<Unit>()
        val finishVerification = CompletableDeferred<Unit>()
        val saving = async {
            session.persistPresenceMessage(message, session.incarnation) { _, _, _ ->
                verifying.complete(Unit)
                finishVerification.await()
                false
            }
        }
        verifying.await()
        store.beforeWrite = {}
        val idle = async { session.flush() }
        yield()
        assertFalse(idle.isCompleted)
        finishVerification.complete(Unit)
        assertEquals(ConversationSession.PresenceCommitState.NOT_COMMITTED, saving.await())
        idle.await()
        assertFalse(store.persisted!!.currentMessages.any { it.id == message.id })
    }

    @Test fun `cancel during noncancellable commit still returns the committed result before next suspension`() = runBlocking {
        val id = Uuid.random()
        val store = FakeConversationStore()
        val session = ConversationSession(id, Conversation.ofId(id), this, store, {})
        session.initialize(load = { null }, create = { Conversation.ofId(id) })
        val writing = CompletableDeferred<Unit>()
        val releaseWrite = CompletableDeferred<Unit>()
        store.beforeWrite = { writing.complete(Unit); releaseWrite.await() }
        val response = UIMessage.assistant("durable even if the worker is stopped")
        var outcome: ConversationSession.PresenceCommitState? = null
        var afterCancelledDelay = false
        val job = launch {
            val committed = withContext(NonCancellable) {
                session.persistPresenceMessage(response, session.incarnation) { _, node, msg ->
                    store.persisted?.messageNodes?.firstOrNull { it.id == node }?.messages?.any { it.id == msg } == true
                }
            }
            outcome = committed
            delay(30_000)
            afterCancelledDelay = true
        }
        writing.await()
        job.cancel()
        releaseWrite.complete(Unit)
        job.join()
        assertEquals(ConversationSession.PresenceCommitState.COMMITTED, outcome)
        assertTrue(store.persisted!!.currentMessages.any { it.id == response.id })
        assertFalse(afterCancelledDelay)
    }

    @Test fun `ordinary cancellation in strict verification propagates instead of becoming unknown`() = runBlocking {
        val id = Uuid.random()
        val store = FakeConversationStore()
        val session = ConversationSession(id, Conversation.ofId(id), this, store, {})
        session.initialize(load = { null }, create = { Conversation.ofId(id) })
        try {
            session.persistPresenceMessage(UIMessage.assistant("cancel"), session.incarnation) { _, _, _ ->
                throw CancellationException("verification cancelled")
            }
            fail("cancellation was swallowed")
        } catch (expected: CancellationException) {
            assertEquals("verification cancelled", expected.message)
        }
    }

    @Test fun `failed selected alternative is removed without deleting other messages or invalidating selection`() = runBlocking {
        val id = Uuid.random()
        val kept = UIMessage.assistant("existing alternative")
        val failed = UIMessage.assistant("failed alternative")
        val existing = Conversation.ofId(id).copy(messageNodes = listOf(MessageNode(messages = listOf(kept, failed), selectIndex = 1)))
        val store = FakeConversationStore(existing).apply { beforeWrite = { error("transaction failed") } }
        val session = ConversationSession(id, existing, this, store, {})
        session.initialize(load = { existing })
        assertEquals(ConversationSession.PresenceCommitState.NOT_COMMITTED,
            session.persistPresenceMessage(failed, session.incarnation) { _, _, _ -> false })
        val node = session.state.value.messageNodes.single()
        assertEquals(listOf(kept), node.messages)
        assertEquals(0, node.selectIndex)
        store.beforeWrite = {}
        session.flush()
        assertEquals(kept.id, store.persisted!!.currentMessages.single().id)
    }

    @Test fun `stale generation incarnation never writes into a replaced conversation`() = runBlocking {
        val id = Uuid.random()
        val store = FakeConversationStore()
        val session = ConversationSession(id, Conversation.ofId(id), this, store, {})
        session.initialize(load = { null }, create = { Conversation.ofId(id) })
        val result = session.persistPresenceMessage(UIMessage.assistant("stale"), session.incarnation - 1) { _, _, _ ->
            error("a stale generation must not even reach verification")
        }
        assertEquals(ConversationSession.PresenceCommitState.NOT_COMMITTED, result)
        assertTrue(session.state.value.messageNodes.isEmpty())
        assertTrue(store.writes.isEmpty())
    }

    @Test fun `silent is exact and pending tool approval must persist even without text`() {
        fun result(message: UIMessage) = CharacterPresenceTurnResult(Uuid.random(), 0, message)
        assertTrue(result(UIMessage.assistant(" <silent> ")).silent)
        assertTrue(result(UIMessage.assistant(" ")).silent)
        assertFalse(result(UIMessage.assistant("literal <silent> in a sentence")).silent)
        val tool = UIMessage(role = MessageRole.ASSISTANT, parts = listOf(UIMessagePart.Tool(
            toolCallId = "approval", toolName = "ask_user", input = "{}",
            approvalState = ToolApprovalState.Pending)))
        assertFalse(result(tool).silent)
    }
}
