package me.rerere.rikkahub.plugin.provider

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import me.rerere.ai.core.InputSchema
import me.rerere.ai.core.Tool
import me.rerere.ai.ui.UIMessagePart
import me.rerere.rikkahub.plugin.loader.PluginToolNaming
import me.rerere.rikkahub.plugin.manager.PluginManager
import me.rerere.rikkahub.plugin.model.PluginInfo
import me.rerere.rikkahub.plugin.model.PluginToolDefinition
import me.rerere.rikkahub.plugin.scanner.PluginScanner

internal object PluginToolProvider {
    fun tools(info: PluginInfo, manager: PluginManager): List<Tool> = info.manifest.tools.map { definition ->
        val plugin = info.manifest
        Tool(
            name = PluginToolNaming.buildToolName(plugin.id, definition.name),
            description = "${definition.description}\nProvided by plugin: ${plugin.name} (${plugin.id})",
            parameters = {
                InputSchema.Obj(
                    buildParameters(definition),
                    definition.parameters.filter { it.required }.map { it.name }
                )
            },
            needsApproval = { true },
            execute = { params -> listOf(UIMessagePart.Text(manager.invoke(info, definition.name, params))) },
        )
    }

    fun prompt(info: PluginInfo): String {
        fun enabled(name: String) = (info.getConfigValue("enable_$name") as? JsonPrimitive)?.content == "true"
        fun resolve(ref: String): String {
            if (!ref.startsWith("file:")) return ref
            val file = PluginScanner.resolve(info.directory, ref.removePrefix("file:"))
            require(file.length() <= 256 * 1024)
            return file.readText()
        }
        val parts = mutableListOf<String>()
        val m = info.manifest
        m.systemPrompt?.let { parts.add(resolve(it)) }
        m.sections.forEach { section ->
            if (section.name == "skills") {
                parseSkillChunks(resolve(section.file)).filter { enabled(it.first) }.forEach { parts.add(it.second) }
            } else if (enabled(section.name)) {
                parts.add("【${section.label}】\n${resolve(section.file)}")
            }
        }
        m.injections.forEach { parts.add(resolve(it.file.ifBlank { it.content })) }
        val text = parts.filter(String::isNotBlank).joinToString("\n\n")
        require(text.length <= 256 * 1024)
        return if (text.isBlank()) "" else "[Plugin: ${m.name}]\n$text"
    }

    private fun parseSkillChunks(content: String): List<Pair<String, String>> {
        val chunks = mutableListOf<Pair<String, String>>()
        // 新版技能包用唯一分隔符 <<<SKILL_SPLIT>>> 切分（技能正文里可能含 --- 干扰行）；
        // 旧版技能包用 --- 行分隔，保持兼容
        val parts = if (content.contains("<<<SKILL_SPLIT>>>")) {
            content.split(Regex("\r?\n<<<SKILL_SPLIT>>>\r?\n"))
        } else {
            content.split(Regex("\r?\n---\r?\n"))
        }
        for (part in parts) {
            val trimmed = part.trim()
            if (trimmed.isEmpty()) continue
            val nameMatch = Regex("^name:\\s*(.+)", RegexOption.MULTILINE).find(trimmed)
            if (nameMatch != null) {
                val skillName = nameMatch.groupValues[1].trim().trim('"', '\'')
                // 新版技能块自带 frontmatter 的 --- 包裹；旧版是裸 name: 开头需补
                val body = if (trimmed.startsWith("---")) trimmed else "---\n$trimmed"
                chunks.add(skillName to body)
            }
        }
        return chunks
    }

    private fun buildParameters(toolDef: PluginToolDefinition): JsonObject {
        return buildJsonObject {
            toolDef.parameters.forEach { param ->
                put(param.name, buildJsonObject {
                    put("type", param.type)
                    if (param.description != null) {
                        put("description", param.description)
                    }
                    // 根据类型添加额外信息
                    when (param.type) {
                        "array" -> {
                            put("items", buildJsonObject {
                                put("type", "string")
                            })
                        }
                        // object 类型暂不展开 properties 定义
                    }
                })
            }
        }
    }
}
