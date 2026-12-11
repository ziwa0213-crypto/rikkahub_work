package me.rerere.rikkahub.data.ai.tools.local

import android.content.Context
import kotlinx.serialization.json.*
import me.rerere.ai.core.InputSchema
import me.rerere.ai.core.Tool
import me.rerere.ai.ui.UIMessagePart
import me.rerere.rikkahub.data.datastore.SettingsStore
import me.rerere.rikkahub.service.character.CharacterPresenceRuntime
import me.rerere.rikkahub.service.character.PresenceRead
import me.rerere.rikkahub.service.character.presenceUnavailable
import org.koin.core.component.KoinComponent
import org.koin.core.component.get
import kotlin.uuid.Uuid

internal fun buildPresenceNowTool(characterId: Uuid, context: Context, settingsStore: SettingsStore): Tool =
    buildIndependentPresenceNow(characterId)

internal fun buildPresenceTools(characterId: Uuid): List<Tool> = buildPresenceTools { kind, argument ->
    PresenceToolRuntime.get<CharacterPresenceRuntime>().readPresence(characterId, kind, argument)
}

internal fun buildAutomaticPresenceTools(characterId: Uuid): List<Tool> = buildPresenceToolDefinitions(
    read = { kind, argument, _ ->
        PresenceToolRuntime.get<CharacterPresenceRuntime>().readPresence(characterId, kind, argument)
    },
    kinds = setOf(PresenceRead.MEDIA, PresenceRead.SCREEN, PresenceRead.SCREENSHOT),
)

internal fun buildIndependentPresenceNow(characterId: Uuid): Tool = buildIndependentPresenceTools(characterId)
    .first { it.name == "presence_now" }

internal fun buildIndependentPresenceNotifications(characterId: Uuid): Tool = buildIndependentPresenceTools(characterId)
    .first { it.name == "presence_notifications" }

private fun buildIndependentPresenceTools(characterId: Uuid): List<Tool> = buildPresenceToolDefinitions(
    read = { kind, argument, _ ->
        PresenceToolRuntime.get<CharacterPresenceRuntime>().readPresence(characterId, kind, argument, independent = true)
    },
    kinds = setOf(PresenceRead.NOW, PresenceRead.NOTIFICATIONS),
)

internal fun buildPresenceTools(read: suspend (PresenceRead, Int) -> JsonObject): List<Tool> =
    buildPresenceToolDefinitions(read = { kind, argument, _ -> read(kind, argument) })

private fun buildPresenceToolDefinitions(
    read: suspend (PresenceRead, Int, Boolean) -> JsonObject,
    kinds: Set<PresenceRead> = PresenceRead.entries.toSet(),
): List<Tool> {
    fun tool(name: String, kind: PresenceRead, description: String, parameter: String? = null, default: Int = 0, min: Int = 0, max: Int = 0) = Tool(
        name = name,
        description = description.trimIndent().replace("\n", " "),
        parameters = { InputSchema.Obj(buildJsonObject {
            if (parameter != null) put(parameter, buildJsonObject {
                put("type", "integer"); put("minimum", min); put("maximum", max); put("default", default)
            })
        }, required = emptyList()) },
        needsApproval = { false },
        execute = { args ->
            val value = (args as? JsonObject)?.let { obj -> parameter?.let { obj[it] as? JsonPrimitive } }
                ?.takeUnless { it.isString }?.content?.toBigIntegerOrNull()
                ?.coerceIn(min.toBigInteger(), max.toBigInteger())?.toInt() ?: default
            val result = if (args !is JsonObject) presenceUnavailable("invalid_arguments")
            else read(kind, if (parameter == null) 0 else value.coerceIn(min, max), kind in setOf(PresenceRead.NOW, PresenceRead.NOTIFICATIONS))
            listOf(UIMessagePart.Text(result.toString()))
        },
    )
    return listOf(
        tool("presence_now", PresenceRead.NOW, """
            Read a combined snapshot of the user's current context: local time, screen state,
            foreground app, currently playing media, recent whitelisted notifications and time
            since the last chat. Use when the user asks broadly what you know about what they
            are doing. Does not consume the proactive quota.
        """),
        tool("presence_notifications", PresenceRead.NOTIFICATIONS, """
            Read the most recent notifications from apps the user whitelisted. Use when the
            user mentions a message, delivery, or something that just popped up. Returns an
            empty list when nothing is available. Does not consume the proactive quota.
        """, "limit", 5, 1, 10),
        tool("presence_media", PresenceRead.MEDIA, """
            Read what is currently playing on the device (app, title, artist). Use when the
            user talks about "this song", "what I'm listening to", or similar. Does not
            consume the proactive quota.
        """),
        tool("presence_screen", PresenceRead.SCREEN, """
            Read the screen state (in use / locked / off), the foreground app, and minutes
            since the last chat. Use when the user asks what you can tell about their current
            situation. Does not consume the proactive quota.
        """),
        tool("presence_screenshot", PresenceRead.SCREENSHOT, """
            Capture the current screen and extract its main text or a short description.
            Only works when the foreground app is on the user's screenshot whitelist and the
            screen is in use. The image is sent to the OCR model configured in settings and
            is never saved. Use only when the user explicitly asks you to look at their screen.
        """, "max_chars", 500, 200, 800),
    ).filter { tool ->
        when (tool.name) {
            "presence_now" -> PresenceRead.NOW in kinds
            "presence_notifications" -> PresenceRead.NOTIFICATIONS in kinds
            "presence_media" -> PresenceRead.MEDIA in kinds
            "presence_screen" -> PresenceRead.SCREEN in kinds
            "presence_screenshot" -> PresenceRead.SCREENSHOT in kinds
            else -> false
        }
    }
}

private object PresenceToolRuntime : KoinComponent
