package me.rerere.rikkahub.data.ai

import me.rerere.ai.provider.Model
import me.rerere.ai.ui.UIMessage
import me.rerere.rikkahub.data.model.Character
import me.rerere.rikkahub.data.model.Conversation
import me.rerere.rikkahub.data.model.toMessageNode
import org.junit.Assert.*
import org.junit.Test

class StyleNoteBudgetTest {
    private val model = Model(contextLength = 32_000)
    private val character = Character(styleNotes = listOf("Keep answers concise"))
    private fun conversation(vararg messages: UIMessage) = Conversation(assistantId = character.id, messageNodes = messages.map { it.toMessageNode() })

    @Test fun normalRefinementKeepsTheOriginalTranscriptAndRules() {
        val conversation = conversation(UIMessage.user("Use shorter replies"), UIMessage.assistant("Okay"))
        val messages = styleNoteRefinementMessages(model, character, conversation, 20)!!
        assertTrue(ContextBudget.measure(model, messages).fits)
        assertEquals("Existing style rules:\nKeep answers concise\n\nTranscript:\nUSER: Use shorter replies\n\nASSISTANT: Okay", messages.last().toText())
    }

    @Test fun hugeRecentHistoryIsBudgetedWithoutMutatingConversation() {
        val conversation = conversation(*(1..50).map { UIMessage.user("短".repeat(10_000)) }.toTypedArray())
        val before = conversation.currentMessages.toList()
        val messages = styleNoteRefinementMessages(model, character, conversation, 50)!!
        assertTrue(ContextBudget.measure(model, messages).fits)
        assertEquals(before, conversation.currentMessages)
    }

    @Test fun aSingleHugeMessageIsTokenTruncatedBeforeSending() {
        val messages = styleNoteRefinementMessages(model, character, conversation(UIMessage.user("长".repeat(80_000))), 20)!!
        assertTrue(ContextBudget.measure(model, messages).fits)
        assertTrue(messages.last().toText().contains("..."))
    }

    @Test fun fixedRulesThatCannotFitAndEmptyTextAreSkipped() {
        assertNull(styleNoteRefinementMessages(model, character.copy(styleNotes = listOf("长".repeat(40_000))), conversation(UIMessage.user("short")), 20))
        assertNull(styleNoteRefinementMessages(model, character, conversation(UIMessage.user("")), 20))
        assertNull(styleNoteRefinementMessages(model.copy(contextLength = 1_000), character, conversation(UIMessage.user("short")), 20))
    }
}
