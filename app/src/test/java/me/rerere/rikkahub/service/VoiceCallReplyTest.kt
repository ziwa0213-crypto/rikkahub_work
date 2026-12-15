package me.rerere.rikkahub.service

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.runBlocking
import me.rerere.ai.ui.UIMessage
import me.rerere.rikkahub.data.model.Conversation
import me.rerere.rikkahub.data.model.toMessageNode
import org.junit.Assert.*
import org.junit.Test
import kotlin.uuid.Uuid

class VoiceCallReplyTest {
    @Test fun resultOnlyIncludesAssistantMessagesBelongingToTheQueuedTurn() = runBlocking {
        val previous = UIMessage.assistant("previous turn")
        val response = CompletableDeferred<String?>()
        val owner = VoiceCallReply(response, setOf(previous.id))
        assertFalse(response.isCompleted)
        val conversation = Conversation(assistantId = Uuid.random(), messageNodes = listOf(
            previous, UIMessage.user("question"), UIMessage.assistant("before approval"), UIMessage.assistant("after approval"),
        ).map { it.toMessageNode() })
        owner.complete(conversation)
        assertEquals("before approval\nafter approval", response.await())
    }
}
