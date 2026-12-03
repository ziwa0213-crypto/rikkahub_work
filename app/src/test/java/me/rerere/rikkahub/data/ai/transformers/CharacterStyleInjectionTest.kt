package me.rerere.rikkahub.data.ai.transformers

import me.rerere.ai.core.MessageRole
import me.rerere.ai.ui.UIMessage
import me.rerere.rikkahub.data.model.Character
import me.rerere.rikkahub.data.model.StylePack
import org.junit.Assert.*
import org.junit.Test

class CharacterStyleInjectionTest {
    private val messages = listOf(UIMessage.system("system"), UIMessage.user("older"), UIMessage.assistant("answer"), UIMessage.user("latest"))
    @Test fun notesUseExistingUserDepthInjectionWithoutAPack() {
        val result = applyCharacterInjections(messages, Character(styleNotes = listOf("Speak naturally")), emptyList(), "Style")
        val injected = result.single { it.toText().contains("- Speak naturally") }
        assertEquals(MessageRole.USER, injected.role)
        assertEquals("## Style\n- Speak naturally", injected.toText())
        assertEquals(messages.size + 1, result.size)
        assertEquals(messages.first(), result.first())
        assertEquals(messages.last(), result.last())
    }
    @Test fun packAndNotesCombineUpToTwelveWithPackDepthAndDisableTogether() {
        val pack = StylePack(rules = (1..10).map { "pack $it" }, injectDepth = 1)
        val role = Character(stylePackId = pack.id, styleNotes = listOf("own 1", "own 2", "own 3"))
        val result = applyCharacterInjections(messages, role, listOf(pack), "Style")
        val text = result.single { it.toText().startsWith("## Style") }.toText()
        assertTrue("- own 2" in text)
        assertFalse("own 3" in text)
        assertEquals(12, text.lineSequence().count { it.startsWith("- ") })
        assertEquals(messages, applyCharacterInjections(messages, role.copy(styleNotesEnabled = false), listOf(pack), "Style"))
        assertEquals(messages, applyCharacterInjections(messages, null, listOf(pack), "Style"))
    }
    @Test fun disabledPackStillAllowsOwnRulesAndPostHistoryBehaviorIsUnchanged() {
        val pack = StylePack(enabled = false, rules = listOf("hidden"))
        val role = Character(stylePackId = pack.id, styleNotes = listOf("own"), postHistoryInstructions = "post history")
        val result = applyCharacterInjections(messages, role, listOf(pack), "Style")
        assertTrue(result.any { "- own" in it.toText() })
        assertTrue(result.none { "hidden" in it.toText() })
        val postHistory = result.single { it.toText() == "post history" }
        // Existing applyInjections converts non-ASSISTANT depth/bottom injections to USER.
        assertEquals(MessageRole.USER, postHistory.role)
        // Existing BOTTOM_OF_CHAT semantics insert before the final message, not after it.
        assertEquals(messages.last(), result.last())
        assertEquals(result.lastIndex - 1, result.indexOf(postHistory))
    }
}
