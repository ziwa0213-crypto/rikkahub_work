package me.rerere.rikkahub.plugin.data

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption

internal fun File.savePluginData(value: String) {
    val parent = parentFile!!
    check(parent.isDirectory || parent.mkdirs())
    val temp = File.createTempFile(".writing-", ".json", parent)
    try {
        temp.writeText(value)
        Files.move(temp.toPath(), toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
    } finally {
        temp.delete()
    }
}

/** Only one bounded JSON object per plugin. A key is data and is never interpreted as a path. */
internal class PluginDataStore(private val file: File) {
    fun handle(action: String, params: JsonObject): String {
        require(!file.exists() || (file.isFile && file.length() <= 1024 * 1024))
        val data = if (file.isFile) {
            Json.parseToJsonElement(
                file.readText()
            ).jsonObject.toMutableMap()
        } else {
            mutableMapOf()
        }
        val key = params["key"]?.jsonPrimitive?.content.orEmpty()
        if (action != "list") require(key.isNotBlank() && key.length <= 192)
        return buildJsonObject {
            put("success", true)
            when (action) {
                "set", "delete" -> {
                    if (action == "set") data[key] = params["value"] ?: JsonNull else data.remove(key)
                    val value = JsonObject(data).toString()
                    require(data.size <= 512 && value.encodeToByteArray().size <= 1024 * 1024)
                    file.savePluginData(value)
                }
                "get" -> put("value", data[key] ?: JsonNull)
                "list" -> {
                    val prefix = params["prefix"]?.jsonPrimitive?.content.orEmpty()
                    put("keys", JsonArray(data.keys.filter { it.startsWith(prefix) }.map(::JsonPrimitive)))
                }
                else -> error("Unsupported operation")
            }
        }.toString()
    }
}
