package me.rerere.rikkahub.data.ai.tools.local

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import me.rerere.ai.core.InputSchema
import me.rerere.ai.core.Tool
import me.rerere.ai.ui.UIMessagePart
import me.rerere.rikkahub.service.shizuku.ShizukuBridge

internal fun buildClipboardTool(context: Context, allowShizuku: Boolean = false): Tool = Tool(
    name = "clipboard_tool",
    description = """
        Read or write plain text from the device clipboard.
        Use action: read or write. For write, provide text.
        Do NOT write to the clipboard unless the user has explicitly requested it.
    """.trimIndent().replace("\n", " "),
    parameters = {
        InputSchema.Obj(
            properties = buildJsonObject {
                put("action", buildJsonObject {
                    put("type", "string")
                    put(
                        "enum",
                        buildJsonArray {
                            add("read")
                            add("write")
                        }
                    )
                    put("description", "Operation to perform: read or write")
                })
                put("text", buildJsonObject {
                    put("type", "string")
                    put("description", "Text to write to the clipboard (required for write)")
                })
            },
            required = listOf("action")
        )
    },
    execute = {
        val params = it.jsonObject
        val action = params["action"]?.jsonPrimitive?.contentOrNull ?: error("action is required")
        when (action) {
            "read" -> {
                val payload = buildJsonObject {
                    put("text", readClipboard(context, allowShizuku))
                }
                listOf(UIMessagePart.Text(payload.toString()))
            }

            "write" -> {
                val text = params["text"]?.jsonPrimitive?.contentOrNull ?: error("text is required")
                writeClipboard(context, text, allowShizuku)
                val payload = buildJsonObject {
                    put("success", true)
                    put("text", text)
                }
                listOf(UIMessagePart.Text(payload.toString()))
            }

            else -> error("unknown action: $action, must be one of [read, write]")
        }
    }
)

private suspend fun readClipboard(context: Context, allowShizuku: Boolean): String {
    if (allowShizuku) ShizukuBridge.execText(listOf("cmd", "clipboard", "get"))?.let { return it }
    return withContext(Dispatchers.Main.immediate) {
        val clipboard = context.getSystemService(ClipboardManager::class.java)
        clipboard.primaryClip?.let { clip ->
            if (clip.itemCount == 0) "" else clip.getItemAt(0).coerceToText(context)?.toString().orEmpty()
        } ?: ""
    }
}

private suspend fun writeClipboard(context: Context, text: String, allowShizuku: Boolean) {
    if (allowShizuku && ShizukuBridge.execText(listOf("cmd", "clipboard", "set", text)) != null) return
    withContext(Dispatchers.Main.immediate) {
        context.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("", text))
    }
}
