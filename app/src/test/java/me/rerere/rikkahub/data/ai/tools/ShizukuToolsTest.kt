package me.rerere.rikkahub.data.ai.tools

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.*
import me.rerere.ai.core.InputSchema
import me.rerere.ai.ui.UIMessagePart
import me.rerere.rikkahub.data.model.AssistantMode
import me.rerere.rikkahub.data.model.ToolApprovalMode
import me.rerere.rikkahub.service.shizuku.ShizukuOutput
import org.junit.Assert.*
import org.junit.Test

class ShizukuToolsTest {
    private class Backend : ShizukuToolBackend {
        var ready = true
        var calls = 0
        var argv = emptyList<String>()
        var seconds = 0
        var path = ""
        var cancel = false
        var output = ShizukuOutput(0, "done".toByteArray(), false)
        override fun available(key: String) = ready
        override fun installed(packageName: String) = packageName == "com.example.app"
        override suspend fun execute(argv: List<String>, timeoutMs: Long): ShizukuOutput {
            if (cancel) throw CancellationException("test")
            calls++; this.argv = argv; return output
        }
        override suspend fun install(path: String): ShizukuOutput { calls++; this.path = path; return output }
        override suspend fun record(seconds: Int, path: String): ShizukuOutput { calls++; this.seconds = seconds; this.path = path; return output }
    }
    private val keys = shizukuToolCapabilities.values.toSet()
    private suspend fun invoke(backend: Backend, name: String, args: JsonObject = buildJsonObject {}): JsonObject {
        val response = buildShizukuTools(keys, backend).single { it.name == name }.execute(args).single() as UIMessagePart.Text
        return Json.parseToJsonElement(response.text).jsonObject
    }
    @Test fun `capability switches register exactly their tools in supported interactive modes`() {
        val backend = Backend()
        assertTrue(buildShizukuTools(emptySet(), backend).isEmpty())
        assertEquals(shizukuToolCapabilities.keys, buildShizukuTools(keys, backend).map { it.name }.toSet())
        assertEquals(setOf("shizuku_install_apk", "shizuku_uninstall_apk"), buildShizukuTools(setOf("install_apk"), backend).map { it.name }.toSet())
        for (mode in AssistantMode.entries) {
            assertEquals(mode == AssistantMode.ROLE || mode == AssistantMode.WORK, allowsShizuku(mode))
            assertFalse(allowsShizuku(mode, interactive = false))
        }
    }
    @Test fun `approval respects risk and revocation before showing cards`() {
        val backend = Backend()
        val args = buildJsonObject {}
        for (mode in ToolApprovalMode.entries) for (tool in buildShizukuTools(keys, backend)) {
            val read = tool.name == "shizuku_dumpsys"
            assertEquals(if (read) ToolTier.L0_READ else ToolTier.L3_REWRITE, tierOf(tool.name, args))
            val gated = gateShizukuApproval(applyApprovalMode(listOf(tool), mode).single(), backend::available)
            backend.ready = true
            assertEquals(mode == ToolApprovalMode.AskAll || (mode == ToolApprovalMode.Partial && !read), gated.needsApproval(args))
            backend.ready = false
            assertFalse(gated.needsApproval(args))
        }
    }
    @Test fun `unavailable and invalid parameters never execute`() = runBlocking {
        val backend = Backend()
        backend.ready = false
        assertEquals("unavailable", invoke(backend, "shizuku_kill_all")["status"]?.jsonPrimitive?.content)
        backend.ready = true
        for (pkg in listOf("not.installed", "com.example.app;id")) {
            assertEquals("unavailable", invoke(backend, "shizuku_force_stop", buildJsonObject { put("package", pkg) })["status"]?.jsonPrimitive?.content)
        }
        assertEquals("unavailable", invoke(backend, "shizuku_settings_put", buildJsonObject {
            put("namespace", "secure"); put("key", "enabled_accessibility_services"); put("value", "x")
        })["status"]?.jsonPrimitive?.content)
        assertEquals("unavailable", invoke(backend, "shizuku_wifi", buildJsonObject { put("target", "wifi"); put("enable", "true") })["status"]?.jsonPrimitive?.content)
        assertEquals("unavailable", invoke(backend, "shizuku_install_apk", buildJsonObject { put("path", "../app.apk") })["status"]?.jsonPrimitive?.content)
        assertEquals(0, backend.calls)
    }
    @Test fun `commands preserve diagnostics and mark truncation`() = runBlocking {
        val backend = Backend()
        backend.output = ShizukuOutput(7, "x".repeat(9000).toByteArray(), false, "specific failure")
        val result = invoke(backend, "shizuku_dumpsys")
        assertEquals(listOf("dumpsys", "activity", "activities"), backend.argv)
        assertEquals("failed", result["status"]?.jsonPrimitive?.content)
        assertEquals(7, result["exitCode"]?.jsonPrimitive?.int)
        assertEquals(8000, result["stdout"]?.jsonPrimitive?.content?.length)
        assertEquals("specific failure", result["stderr"]?.jsonPrimitive?.content)
        assertEquals(true, result["truncated"]?.jsonPrimitive?.boolean)
        val install = invoke(backend, "shizuku_install_apk", buildJsonObject { put("path", "app.apk") })
        assertEquals(2000, install["stdout"]?.jsonPrimitive?.content?.length)
        assertEquals("app.apk", backend.path)
    }
    @Test fun `recording defaults and numeric boundaries are enforced`() = runBlocking {
        val backend = Backend()
        val tool = buildShizukuTools(keys, backend).single { it.name == "shizuku_screen_record" }
        val schema = tool.parameters() as InputSchema.Obj
        assertTrue(schema.required.isNullOrEmpty())
        assertEquals(30, schema.properties["seconds"]?.jsonObject?.get("default")?.jsonPrimitive?.int)
        invoke(backend, tool.name)
        assertEquals(30, backend.seconds)
        assertTrue(backend.path.startsWith("recordings/") && backend.path.endsWith(".mp4"))
        invoke(backend, tool.name, buildJsonObject { put("seconds", 180) })
        assertEquals(180, backend.seconds)
        for (value in listOf(JsonPrimitive(0), JsonPrimitive(181), JsonPrimitive("30"), JsonPrimitive(1.5), JsonPrimitive(Long.MAX_VALUE))) {
            assertEquals("unavailable", invoke(backend, tool.name, buildJsonObject { put("seconds", value) })["status"]?.jsonPrimitive?.content)
        }
        assertEquals(2, backend.calls)
    }
    @Test fun `cancellation propagates`() = runBlocking {
        val backend = Backend().apply { cancel = true }
        try { invoke(backend, "shizuku_kill_all"); fail("Expected cancellation") } catch (_: CancellationException) { }
    }
}
