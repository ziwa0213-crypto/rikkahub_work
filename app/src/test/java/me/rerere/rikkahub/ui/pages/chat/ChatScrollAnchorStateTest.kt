package me.rerere.rikkahub.ui.pages.chat

import me.rerere.ai.core.MessageRole
import me.rerere.ai.ui.UIMessage
import me.rerere.ai.ui.UIMessagePart
import me.rerere.rikkahub.data.model.MessageNode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.uuid.Uuid

class ChatScrollAnchorStateTest {
    private fun user(text: String) = MessageNode.of(UIMessage.user(text))

    private fun reply(text: String) = UIMessage(
        role = MessageRole.ASSISTANT,
        parts = listOf(UIMessagePart.Text(text)),
    )

    @Test
    fun `queued send waits for a real user message after notices and checkpoints`() {
        val previous = user("previous turn")
        val state = ChatScrollAnchorState()
        state.anchorNextUserMessage(listOf(previous))
        val notice = MessageNode.of(
            UIMessage(role = MessageRole.USER, parts = listOf(UIMessagePart.Notice("notice", "tool finished")))
        )
        val checkpoint = MessageNode.of(UIMessage.user("summary").copy(isContextCheckpoint = true))
        val beforeSend = listOf(previous, MessageNode.of(reply("still generating")), notice, checkpoint)

        state.onMessagesChanged(beforeSend)
        assertNull(state.nodeId)
        assertEquals(0, state.scrollRequest)

        val next = user("next turn")
        state.onMessagesChanged(beforeSend + next)
        assertEquals(next.id, state.nodeId)
        assertEquals(1, state.scrollRequest)
        assertTrue(state.scrollPending)

        state.onMessagesChanged(beforeSend + next + MessageNode.of(reply("streaming")))
        assertEquals(1, state.scrollRequest)
    }

    @Test
    fun `follow reply requests the bottom again on a second send without pinning a node`() {
        val state = ChatScrollAnchorState(followReply = true)
        val first = user("first")
        state.anchorNextUserMessage(emptyList())
        state.onMessagesChanged(listOf(first))
        val history = listOf(first, MessageNode.of(reply("answer")))
        state.anchorNextUserMessage(history)
        state.onMessagesChanged(history)
        assertEquals(1, state.scrollRequest)

        state.onMessagesChanged(history + user("second"))

        assertEquals(2, state.scrollRequest)
        assertNull(state.nodeId)
        assertFalse(state.pinned)
    }

    @Test
    fun `regenerating a group member alternative anchors its own user turn`() {
        val firstUser = user("first turn")
        val secondUser = user("second turn")
        val firstAlternative = reply("member one original")
        val secondAlternative = reply("member one retry")
        val memberOne = MessageNode(messages = listOf(firstAlternative, secondAlternative), selectIndex = 1)
        val memberTwo = MessageNode.of(reply("member two"))
        val history = listOf(firstUser, MessageNode.of(reply("old reply")), secondUser, memberOne, memberTwo)
        val state = ChatScrollAnchorState()

        state.anchorTurnOf(history, firstAlternative.id)
        assertEquals(secondUser.id, state.nodeId)
        state.anchorTurnOf(history, memberTwo.currentMessage.id)
        assertEquals(secondUser.id, state.nodeId)
        assertEquals(2, state.scrollRequest)
    }

    @Test
    fun `stale regeneration target leaves the current anchor intact`() {
        val turn = user("question")
        val answer = MessageNode.of(reply("answer"))
        val state = ChatScrollAnchorState()
        state.anchorTurnOf(listOf(turn, answer), answer.currentMessage.id)

        state.anchorTurnOf(listOf(turn, answer), Uuid.random())

        assertEquals(turn.id, state.nodeId)
        assertEquals(1, state.scrollRequest)
    }

    @Test
    fun `same turn regeneration preserves measured height while a new turn clears it`() {
        val firstUser = user("long question")
        val firstReply = MessageNode.of(reply("answer"))
        val secondUser = user("next question")
        val secondReply = MessageNode.of(reply("next answer"))
        val history = listOf(firstUser, firstReply, secondUser, secondReply)
        val state = ChatScrollAnchorState()
        state.anchorTurnOf(history, firstReply.currentMessage.id)
        state.anchorMessageHeight = 600

        state.anchorTurnOf(history, firstReply.currentMessage.id)
        assertEquals(600, state.anchorMessageHeight)
        state.anchorTurnOf(history, secondReply.currentMessage.id)
        assertEquals(secondUser.id, state.nodeId)
        assertEquals(0, state.anchorMessageHeight)
    }
}
