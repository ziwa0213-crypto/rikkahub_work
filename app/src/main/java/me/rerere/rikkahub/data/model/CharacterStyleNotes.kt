package me.rerere.rikkahub.data.model

import java.util.Locale

internal const val MAX_STYLE_NOTE_LENGTH = 60

internal fun cleanStyleNote(note: String): String {
    val trimmed = note.trim()
    val length = trimmed.codePointCount(0, trimmed.length)
    return if (length <= MAX_STYLE_NOTE_LENGTH) {
        trimmed
    } else {
        trimmed.substring(0, trimmed.offsetByCodePoints(0, MAX_STYLE_NOTE_LENGTH))
    }
}

internal fun styleNoteKey(note: String): String = buildString {
    note.codePoints().forEach { cp ->
        val type = java.lang.Character.getType(cp)
        if (!java.lang.Character.isWhitespace(cp) && !java.lang.Character.isSpaceChar(cp) &&
            type !in setOf(20, 21, 22, 23, 24, 29, 30)) {
            appendCodePoint(cp)
        }
    }
}.lowercase(Locale.ROOT)

/** Every actual change stores the immediately preceding list, including an empty list. */
internal fun Character.withStyleNotes(notes: List<String>, now: Long): Character =
    if (notes == styleNotes) {
        this
    } else {
        copy(
            styleNotes = notes,
            styleNotesBackup = styleNotes.toList(),
            styleNotesUpdatedAt = now,
            updatedAt = now,
        )
    }

internal fun Character.appendStyleNote(raw: String, now: Long): Character {
    val note = cleanStyleNote(raw)
    val key = styleNoteKey(note)
    if (key.isBlank() || styleNotes.any { styleNoteKey(it) == key }) return this
    return withStyleNotes((styleNotes + note).takeLast(MAX_STYLE_PACK_RULES), now)
}

internal fun Character.editStyleNote(original: String, raw: String, now: Long): Character {
    val index = styleNotes.indexOf(original)
    val note = cleanStyleNote(raw)
    val key = styleNoteKey(note)
    if (index < 0 || key.isBlank() ||
        styleNotes.withIndex().any { it.index != index && styleNoteKey(it.value) == key }) {
        return this
    }
    return withStyleNotes(styleNotes.toMutableList().apply { set(index, note) }, now)
}

internal fun Character.undoStyleNotes(now: Long): Character = copy(
    styleNotes = styleNotesBackup.toList(),
    styleNotesBackup = styleNotes.toList(),
    styleNotesUpdatedAt = now,
    updatedAt = now,
)
