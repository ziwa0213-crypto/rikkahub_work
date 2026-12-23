package me.rerere.rikkahub.data.st.preset

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import me.rerere.rikkahub.data.datastore.Settings
import me.rerere.rikkahub.data.st.runtime.TavernScriptCompat
import me.rerere.rikkahub.data.st.runtime.appendGlobalScripts
import me.rerere.rikkahub.data.st.runtime.mergePresetScripts
import me.rerere.rikkahub.data.st.runtime.renameOrRemovePresetScriptsGroup
import java.io.InputStream

private const val LIMIT = 4 * 1024 * 1024

internal fun readTavernJson(input: InputStream): JsonElement {
    val bytes = java.io.ByteArrayOutputStream()
    val buffer = ByteArray(16384)
    while (true) {
        val n = input.read(buffer)
        if (n < 0) break
        require(bytes.size() + n <= LIMIT)
        bytes.write(buffer, 0, n)
    }
    val text = bytes.toString("UTF-8").removePrefix("\uFEFF")
    var depth = 0
    var string = false
    var escaped = false
    for (c in text) {
        when {
            escaped -> escaped = false
            string && c == '\\' -> escaped = true
            c == '"' -> string = !string
            string -> Unit
            c == '[' || c == '{' -> require(++depth <= 48)
            c == ']' || c == '}' -> require(--depth >= 0)
        }
    }
    return Json.parseToJsonElement(text)
}

private fun disabledScripts(source: JsonElement): List<JsonElement> {
    val scripts = TavernScriptCompat.extractScripts(source)
    fun disable(items: List<JsonElement>): List<JsonElement> = items.mapNotNull { el ->
        val obj = el as? JsonObject ?: return@mapNotNull null
        val children = obj["scripts"] as? JsonArray
        if (children != null) {
            JsonObject(obj + ("scripts" to JsonArray(disable(children))))
        } else {
            require(!(obj["content"] as? JsonPrimitive)?.contentOrNull.isNullOrBlank())
            JsonObject(obj + ("enabled" to JsonPrimitive(false)))
        }
    }
    return disable(scripts)
}

internal fun Settings.importTavernScripts(root: JsonElement): Settings {
    val (updated, count) = appendGlobalScripts(tavernGlobalScripts, disabledScripts(root))
    require(count > 0 && updated.length <= 2 * LIMIT)
    return copy(tavernGlobalScripts = updated)
}

internal fun Settings.importTavernPreset(root: JsonObject, fileName: String): Settings {
    val name = (root["name"] as? JsonPrimitive)?.contentOrNull?.trim().orEmpty()
        .ifBlank { fileName.substringBeforeLast('.').trim() }
    require(name.length in 1..128 && name !in tavernPresets && name.none(Char::isISOControl))
    val ext = root["extensions"] as? JsonObject
    val scripts = disabledScripts(ext ?: root).ifEmpty { if (ext != null) disabledScripts(root) else emptyList() }
    require(
        root["prompts"] is JsonArray || root["prompt_order"] is JsonArray ||
            ext?.keys?.any { it.equals("spreset", true) || it == "regex_scripts" } == true ||
            scripts.isNotEmpty() ||
            root.keys.any { it in SpresetCompat.supportedKeys() && it != "enabled" && it != "version" }
    )
    val updated = tavernPresets + (name to root)
    require(JsonObject(updated).toString().length <= 4 * LIMIT)
    return copy(
        tavernPresets = updated,
        tavernPresetScripts = mergePresetScripts(tavernPresetScripts, name, scripts),
    )
}

internal fun Settings.removeTavernPreset(name: String): Settings = copy(
    tavernPresets = tavernPresets - name,
    tavernPresetScripts = renameOrRemovePresetScriptsGroup(tavernPresetScripts, name, null),
    tavernSelectedPreset = tavernSelectedPreset.takeUnless { it == name }.orEmpty(),
)
