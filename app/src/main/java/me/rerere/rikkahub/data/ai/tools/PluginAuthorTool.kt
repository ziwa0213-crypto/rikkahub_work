package me.rerere.rikkahub.data.ai.tools

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import me.rerere.ai.core.InputSchema
import me.rerere.ai.core.Tool
import me.rerere.ai.ui.UIMessagePart
import me.rerere.rikkahub.plugin.manager.PluginManager
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** Only the user may grant capabilities. Model-authored packages must pass the same checks as an imported ZIP. */
internal fun buildPluginAuthorTool(manager: PluginManager, permitted: suspend () -> Boolean): Tool = Tool(
    name = "plugin_author",
    description =
    "Draft a new disabled plugin. Use guide, list, or create with files (manifest.json and UTF-8 sources). " +
        "Cannot overwrite, enable, delete or read user data. Ask the user to review it in Plugin manager.",
    parameters = {
        InputSchema.Obj(buildJsonObject {
            put("action", buildJsonObject { put("type", "string") })
            put("files", buildJsonObject { put("type", "object") })
        }, listOf("action"))
    },
    needsApproval = { true },
    execute = { params ->
        check(permitted() && manager.isEnabled())
        val text = when (params.jsonObject["action"]?.jsonPrimitive?.content) {
            "guide" -> """Use manifest.json with id, name, entry ("main.js"), tools:[{name,description,parameters:[{name,type,required}]}],
                |config, allowedHosts (HTTPS, default none), systemPrompt or sections. Implement exports.toolName = async (args) => ...
                |Available: config, dataStore.get/set/del/list and allowed fetch/http. No host API. Mini apps must be self-contained HTML.
            """.trimMargin()
            "list" -> manager.refresh().plugins.joinToString("\n") { it.manifest.id }
            "create" -> {
                val files = params.jsonObject["files"] as? JsonObject ?: error("files required")
                require(files.size <= 32 && files.toString().length <= 512 * 1024)
                val zip = ByteArrayOutputStream()
                ZipOutputStream(zip).use { out ->
                    files.forEach { (path, content) ->
                        out.putNextEntry(ZipEntry(path))
                        out.write(content.jsonPrimitive.content.encodeToByteArray())
                        out.closeEntry()
                    }
                }
                "Disabled draft: " + manager.install { zip.toByteArray().inputStream() }
            }
            else -> error("Unsupported author action")
        }
        listOf(UIMessagePart.Text(text))
    }
)
