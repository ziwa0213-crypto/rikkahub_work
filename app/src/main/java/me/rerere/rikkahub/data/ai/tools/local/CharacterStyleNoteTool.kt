package me.rerere.rikkahub.data.ai.tools.local

import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import me.rerere.ai.core.InputSchema
import me.rerere.ai.core.Tool
import me.rerere.ai.ui.UIMessagePart
import me.rerere.rikkahub.data.datastore.SettingsStore
import me.rerere.rikkahub.data.model.appendStyleNote
import me.rerere.rikkahub.data.model.cleanStyleNote
import me.rerere.rikkahub.data.model.findCharacter
import me.rerere.rikkahub.data.model.styleNoteKey
import kotlin.uuid.Uuid

internal fun buildCharacterStyleNoteTool(characterId: Uuid, settingsStore: SettingsStore): Tool = Tool(
    name = "character_style_note",
    description = "When the user explicitly corrects or expresses dissatisfaction with your reply style, save one concise style rule. Only response style, never facts or private information. One rule per call, at most 60 characters.",
    parameters = { InputSchema.Obj(buildJsonObject {
        put("note", buildJsonObject { put("type", "string"); put("description", "One response-style rule, at most 60 characters") })
    }, required = listOf("note")) },
    // L2, but this character-setting write is explicitly confirmed in Partial/AskAll; AllowAll can waive it.
    needsApproval = { true },
    execute = { value ->
        val note = (value.jsonObject["note"] as? JsonPrimitive)?.takeIf { it.isString }?.content
            ?: error("note must be a string")
        require(styleNoteKey(cleanStyleNote(note)).isNotBlank()) { "note must not be empty" }
        var status = "duplicate"
        settingsStore.update { latest ->
            val character = latest.findCharacter(characterId) ?: error("Character no longer exists")
            val changed = character.appendStyleNote(note, System.currentTimeMillis())
            status = if (changed == character) "duplicate" else "ok"
            latest.copy(characters = latest.characters.map { if (it.id == characterId) changed else it })
        }
        listOf(UIMessagePart.Text(status))
    },
)
