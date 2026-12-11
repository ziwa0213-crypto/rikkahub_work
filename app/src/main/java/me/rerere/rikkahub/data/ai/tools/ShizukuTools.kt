package me.rerere.rikkahub.data.ai.tools

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.*
import me.rerere.ai.core.InputSchema
import me.rerere.ai.core.Tool
import me.rerere.ai.ui.UIMessagePart
import me.rerere.rikkahub.data.datastore.SettingsStore
import me.rerere.rikkahub.data.model.AssistantMode
import me.rerere.rikkahub.data.repository.WorkspaceRepository
import me.rerere.rikkahub.service.shizuku.ShizukuBridge
import me.rerere.rikkahub.service.shizuku.ShizukuCommandPolicy
import me.rerere.rikkahub.service.shizuku.ShizukuOutput
import me.rerere.rikkahub.service.shizuku.ShizukuWorkspaceAccess
import me.rerere.workspace.WorkspaceType
import kotlin.uuid.Uuid

internal val shizukuToolCapabilities = mapOf(
    "shizuku_force_stop" to "force_stop", "shizuku_kill_all" to "kill_all",
    "shizuku_settings_put" to "settings_put", "shizuku_install_apk" to "install_apk",
    "shizuku_uninstall_apk" to "install_apk", "shizuku_screen_record" to "screen_record",
    "shizuku_wifi" to "wifi", "shizuku_dumpsys" to "dumpsys",
)

internal fun allowsShizuku(mode: AssistantMode, interactive: Boolean = true): Boolean =
    interactive && mode in setOf(AssistantMode.WORK, AssistantMode.ROLE)

/** Applied outside F004 so a revoked capability cannot produce an empty approval card. */
internal fun gateShizukuApproval(tool: Tool, available: (String) -> Boolean): Tool {
    val key = shizukuToolCapabilities[tool.name] ?: return tool
    return tool.copy(needsApproval = { args -> available(key) && tool.needsApproval(args) })
}

internal interface ShizukuToolBackend {
    fun available(key: String): Boolean
    fun installed(packageName: String): Boolean
    suspend fun execute(argv: List<String>, timeoutMs: Long = 10_000): ShizukuOutput?
    suspend fun install(path: String): ShizukuOutput?
    suspend fun record(seconds: Int, path: String): ShizukuOutput?
}

internal fun buildShizukuTools(
    context: Context,
    store: SettingsStore,
    repository: WorkspaceRepository,
    workspaceId: String?,
    allowedOwners: Set<String?>,
    actorStillBound: suspend () -> Boolean,
): List<Tool> = buildShizukuTools(store.settingsFlow.value.shizukuCapabilities, object : ShizukuToolBackend {
    override fun available(key: String) = key in store.settingsFlow.value.shizukuCapabilities && ShizukuBridge.enabled(key)
    override fun installed(packageName: String): Boolean = try {
        context.packageManager.getPackageInfo(packageName, 0); true
    } catch (e: CancellationException) { throw e }
    catch (_: Exception) { false }
    override suspend fun execute(argv: List<String>, timeoutMs: Long) = ShizukuBridge.execute(argv, timeoutMs)
    private suspend fun workspace(): ShizukuWorkspaceAccess {
        val id = requireNotNull(workspaceId) { "A bound local workspace is required." }
        val workspace = requireNotNull(repository.getById(id))
        require(workspace.type == WorkspaceType.LOCAL.name && workspace.owner in allowedOwners)
        return ShizukuWorkspaceAccess(context, repository, workspace, actorStillBound).also { it.validate() }
    }
    override suspend fun install(path: String) = workspace().install(path)
    override suspend fun record(seconds: Int, path: String) = workspace().record(seconds, path)
})

internal fun buildShizukuTools(enabled: Set<String>, backend: ShizukuToolBackend): List<Tool> {
    fun field(type: String, description: String, choices: List<String>? = null, default: JsonPrimitive? = null) = buildJsonObject {
        put("type", type); put("description", description)
        choices?.let { put("enum", JsonArray(it.map(::JsonPrimitive))) }
        default?.let { put("default", it) }
        if (type == "integer") { put("minimum", 1); put("maximum", 180) }
    }
    fun installed(pkg: String): String {
        require(ShizukuCommandPolicy.packageName(pkg) && backend.installed(pkg)) { "Expected an installed package name." }
        return pkg
    }
    suspend fun exec(argv: List<String>): ShizukuOutput? {
        require(ShizukuCommandPolicy.capability(argv) != null) { "Unsupported command parameters." }
        return backend.execute(argv)
    }
    fun tool(name: String, description: String, properties: JsonObject = JsonObject(emptyMap()), required: List<String> = properties.keys.toList(), limit: Int = 2000, run: suspend (JsonObject) -> ShizukuOutput?): Tool = Tool(
        name = name, description = description,
        parameters = { InputSchema.Obj(properties = properties, required = required) },
        execute = { input ->
            val key = shizukuToolCapabilities.getValue(name)
            val payload = if (!backend.available(key)) unavailable("Shizuku capability disabled or unavailable.") else try {
                val output = run(input.jsonObject)
                if (output == null) buildJsonObject {
                    put("status", "failed"); put("stderr", "Command unavailable, timed out, or transport failed.")
                } else buildJsonObject {
                    put("status", if (output.exitCode == 0) "ok" else "failed")
                    put("exitCode", output.exitCode)
                    put("stdout", output.bytes.decodeToString().take(limit))
                    put("stderr", output.stderr.take(2000))
                    put("truncated", output.truncated || output.bytes.decodeToString().length > limit || output.stderrTruncated || output.stderr.length > 2000)
                }
            } catch (e: CancellationException) { throw e }
            catch (e: IllegalArgumentException) { unavailable(e.message.orEmpty()) }
            catch (e: Exception) { buildJsonObject { put("status", "failed"); put("stderr", (e.message ?: e.javaClass.simpleName).take(2000)) } }
            listOf(UIMessagePart.Text(payload.toString()))
        },
    )
    return buildList {
        if ("force_stop" in enabled) add(tool("shizuku_force_stop", "Force-stop an installed app. Use only when the user explicitly asks to close a specific app. Requires the Shizuku force-stop capability.", buildJsonObject {
            put("package", field("string", "Installed package name"))
        }) { exec(listOf("am", "force-stop", installed(it.string("package")))) })
        if ("kill_all" in enabled) add(tool("shizuku_kill_all", "Kill other apps' background processes. Use only on explicit request to clear background apps. Explain before approval that other apps' processes will be ended.") { exec(listOf("am", "kill-all")) })
        if ("settings_put" in enabled) add(tool("shizuku_settings_put", "Write one allowlisted Android system setting, such as brightness, timeout, font scale or rotation. Use only when the user asks to change that setting; unsupported keys and values are rejected.", buildJsonObject {
            put("namespace", field("string", "Android settings namespace; keys must belong to that namespace", listOf("system", "secure", "global")))
            put("key", field("string", "Allowlisted setting name")); put("value", field("string", "Validated setting value, at most 128 characters"))
        }) { exec(listOf("settings", "put", it.string("namespace"), it.string("key"), it.string("value"))) })
        if ("install_apk" in enabled) {
            add(tool("shizuku_install_apk", "Install a specific APK already in the bound local workspace files area. Use only on explicit request; arbitrary device paths are not accepted.", buildJsonObject {
                put("path", field("string", "APK path within workspace files"))
            }) { backend.install(it.string("path").also { path -> require(ShizukuWorkspaceAccess.relativePath(path).endsWith(".apk", true)) }) })
            add(tool("shizuku_uninstall_apk", "Uninstall an installed app by package name. Use only when the user explicitly asks to uninstall it.", buildJsonObject {
                put("package", field("string", "Installed package name"))
            }) { exec(listOf("pm", "uninstall", installed(it.string("package")))) })
        }
        if ("screen_record" in enabled) add(tool("shizuku_screen_record", "Record the screen for 1 to 180 seconds (default 30) and save an MP4 in workspace recordings. Use only when the user asks to record the screen.", buildJsonObject {
            put("seconds", field("integer", "Recording duration in seconds", default = JsonPrimitive(30)))
        }, required = emptyList()) {
            val seconds = it["seconds"]?.let { value -> require(value is JsonPrimitive && !value.isString); requireNotNull(value.intOrNull) } ?: 30
            require(seconds in 1..180) { "seconds must be between 1 and 180." }
            backend.record(seconds, "recordings/${Uuid.random()}.mp4")
        })
        if ("wifi" in enabled) add(tool("shizuku_wifi", "Turn Wi-Fi or mobile data on or off. Use only when the user explicitly requests that switch; no other network modes are supported.", buildJsonObject {
            put("target", field("string", "Network to switch", listOf("wifi", "data"))); put("enable", field("boolean", "True to enable, false to disable"))
        }) {
            val enable = it["enable"].let { value -> require(value is JsonPrimitive && !value.isString); requireNotNull(value.booleanOrNull) }
            exec(listOf("svc", it.string("target"), if (enable) "enable" else "disable"))
        })
        if ("dumpsys" in enabled) add(tool("shizuku_dumpsys", "Read a whitelisted system snapshot of current activities or windows. Read only; use for system-level screen diagnostics. Output is limited to 8000 characters.", buildJsonObject {
            put("section", field("string", "Diagnostic section", listOf("activity activities", "window windows"), JsonPrimitive("activity activities")))
        }, required = emptyList(), limit = 8000) {
            val section = if ("section" in it) it.string("section") else "activity activities"
            require(section in setOf("activity activities", "window windows"))
            exec(listOf("dumpsys") + section.split(' '))
        })
    }
}

private fun JsonObject.string(key: String): String {
    val value = this[key]
    require(value is JsonPrimitive && value.isString) { "$key must be a string." }
    return value.content
}
private fun unavailable(reason: String) = buildJsonObject { put("status", "unavailable"); put("reason", reason.take(2000)) }
