package me.rerere.rikkahub.data.ai.tools.local

import android.content.Context
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import me.rerere.ai.core.InputSchema
import me.rerere.ai.core.Tool
import me.rerere.ai.ui.UIMessagePart
import me.rerere.rikkahub.data.datastore.SettingsStore
import me.rerere.rikkahub.data.model.findCharacter
import me.rerere.rikkahub.service.character.CharacterPresenceRuntime
import org.koin.core.component.KoinComponent
import org.koin.core.component.get
import kotlin.uuid.Uuid

internal fun buildPresenceNowTool(characterId: Uuid, context: Context, settingsStore: SettingsStore): Tool = Tool(
    name = "presence_now",
    description = "Read the currently available, privacy-filtered presence context for this character. It does not consume the proactive quota.",
    parameters = { InputSchema.Obj(buildJsonObject {}, required = emptyList()) },
    needsApproval = { false },
    execute = {
        val settings = settingsStore.awaitLoaded()
        val character = settings.findCharacter(characterId)
        val value = if (character?.presence?.enabled != true) buildJsonObject { put("unavailable", "disabled") }
        else PresenceToolRuntime.get<CharacterPresenceRuntime>().sense(characterId)
        // Each untrusted field is sanitized and bounded by sense(); preserve valid JSON.
        listOf(UIMessagePart.Text(value.toString()))
    },
)

private object PresenceToolRuntime : KoinComponent
