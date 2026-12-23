package me.rerere.rikkahub.data.st.preset

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import me.rerere.ai.core.MessageRole
import me.rerere.rikkahub.data.datastore.Settings
import me.rerere.rikkahub.data.model.InjectionPosition
import me.rerere.rikkahub.data.model.PromptInjection
import me.rerere.rikkahub.data.st.regex.RegexScript
import me.rerere.rikkahub.data.st.regex.parseCardRegexScripts

/**
 * Parse request-only injections and regexes without changing existing user settings.
 * ST「OpenAI Settings」预设 → 模式注入 + 全局正则分组。
 */
internal data class StPresetBundleCompat(
    val name: String,
    val injections: List<PromptInjection.ModeInjection>,
    val regexScripts: List<RegexScript>,
)

private val stPresetJson = Json {
    ignoreUnknownKeys = true
    isLenient = true
}

internal fun parseStPresetBundleCompat(json: String, fileName: String?): StPresetBundleCompat? {
    val root = runCatching { stPresetJson.parseToJsonElement(json) as? JsonObject }.getOrNull() ?: return null
    val name = fileName?.takeIf { it.isNotBlank() }
        ?: str(root["name"])?.takeIf { it.isNotBlank() }
        ?: return null
    val byId = (root["prompts"] as? JsonArray).orEmpty().mapNotNull { it as? JsonObject }
        .associateBy { str(it["identifier"]).orEmpty() }
    val order = (root["prompt_order"] as? JsonArray)?.lastOrNull()?.let { it as? JsonObject }?.get(
        "order"
    ) as? JsonArray
    val prompts = if (order == null) {
        (root["prompts"] as? JsonArray).orEmpty()
    } else {
        order.mapNotNull { item ->
            val entry = item as? JsonObject ?: return@mapNotNull null
            if (bool(entry["enabled"]) == false) return@mapNotNull null
            byId[str(entry["identifier"])]?.let { JsonObject(it + ("enabled" to JsonPrimitive(true))) }
        }
    }
    val injections = prompts.orEmpty().mapNotNull { element ->
        val prompt = element as? JsonObject ?: return@mapNotNull null
        val content = str(prompt["content"]).orEmpty()
        if (content.isBlank()) return@mapNotNull null
        PromptInjection.ModeInjection(
            name = str(prompt["name"]).orEmpty(),
            enabled = bool(prompt["enabled"]) ?: true,
            position = if ((int(prompt["injection_position"]) ?: 0) == 1) {
                InjectionPosition.AT_DEPTH
            } else {
                InjectionPosition.AFTER_SYSTEM_PROMPT
            },
            content = content,
            injectDepth = int(prompt["injection_depth"]) ?: 4,
            role = when (str(prompt["role"])?.lowercase()) {
                "system" -> MessageRole.SYSTEM
                "assistant" -> MessageRole.ASSISTANT
                else -> MessageRole.USER
            },
        )
    }
    val regexScripts = parseCardRegexScripts(root["extensions"] as? JsonObject ?: root)
    return StPresetBundleCompat(name = name, injections = injections, regexScripts = regexScripts)
}

private fun str(element: kotlinx.serialization.json.JsonElement?): String? =
    (element as? JsonPrimitive)?.contentOrNull

private fun bool(element: kotlinx.serialization.json.JsonElement?): Boolean? =
    (element as? JsonPrimitive)?.booleanOrNull

private fun int(element: kotlinx.serialization.json.JsonElement?): Int? =
    (element as? JsonPrimitive)?.intOrNull
