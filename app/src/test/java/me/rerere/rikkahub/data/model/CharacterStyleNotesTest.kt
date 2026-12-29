package me.rerere.rikkahub.data.model

import me.rerere.rikkahub.utils.JsonInstant
import org.junit.Assert.*
import org.junit.Test

class CharacterStyleNotesTest {
    @Test fun legacyJsonHasCompatibleDefaults() {
        val old = JsonInstant.decodeFromString<Character>("{}")
        assertTrue(old.styleNotes.isEmpty() && old.styleNotesBackup.isEmpty())
        assertEquals(0L, old.styleNotesUpdatedAt)
        assertTrue(old.styleNotesEnabled)
        assertEquals(0, old.refineEveryTurns)
    }
    @Test fun trimsAndDeduplicatesCaseWhitespaceAndPunctuationWithoutMutatingBackup() {
        val first = Character().appendStyleNote("  Speak, naturally!  ", 1)
        assertEquals(listOf("Speak, naturally!"), first.styleNotes)
        assertSame(first, first.appendStyleNote("speak naturally", 2))
        assertSame(first, first.appendStyleNote(" \n、！？ ", 2))
        assertSame(first, first.appendStyleNote("SPEAK\u3000naturally。", 2))
    }
    @Test fun truncatesToSixtyUnicodeCodePointsAndDropsOldestRule() {
        assertEquals(60, cleanStyleNote("🙂".repeat(61)).codePointCount(0, cleanStyleNote("🙂".repeat(61)).length))
        assertEquals("字".repeat(60), cleanStyleNote("字".repeat(62)))
        var current = Character()
        repeat(MAX_STYLE_PACK_RULES + 1) { current = current.appendStyleNote("Rule $it", it.toLong() + 1) }
        assertEquals(MAX_STYLE_PACK_RULES, current.styleNotes.size)
        assertEquals("Rule 1", current.styleNotes.first())
        assertEquals("Rule $MAX_STYLE_PACK_RULES", current.styleNotes.last())
        assertEquals((0 until MAX_STYLE_PACK_RULES).map { "Rule $it" }, current.styleNotesBackup)
    }
    @Test fun everyWriteBacksUpAndUndoCanReturnToEmptyAndToggle() {
        val original = Character(description = "card", referencedMemoryScopes = setOf("scope"))
        val first = original.appendStyleNote("Speak naturally", 1)
        val undone = first.undoStyleNotes(2)
        assertTrue(undone.styleNotes.isEmpty())
        assertEquals(first.styleNotes, undone.styleNotesBackup)
        assertEquals(first.styleNotes, undone.undoStyleNotes(3).styleNotes)
        assertEquals(original.description, undone.description)
        assertEquals(original.referencedMemoryScopes, undone.referencedMemoryScopes)
    }
    @Test fun editRejectsDuplicatesAndStaleTargetsAndDeleteCanBeUndone() {
        val source = Character(styleNotes = listOf("A", "B"))
        assertSame(source, source.editStyleNote("A", "b!", 1))
        assertSame(source, source.editStyleNote("missing", "new", 1))
        val changed = source.editStyleNote("A", "new", 1)
        assertEquals(listOf("new", "B"), changed.styleNotes)
        assertEquals(source.styleNotes, changed.styleNotesBackup)
        val deleted = changed.withStyleNotes(changed.styleNotes - "B", 2)
        assertEquals(changed.styleNotes, deleted.undoStyleNotes(3).styleNotes)
    }
}
