package me.rerere.rikkahub.plugin

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import me.rerere.ai.ui.UIMessagePart
import me.rerere.rikkahub.data.ai.tools.applyApprovalMode
import me.rerere.rikkahub.data.model.ToolApprovalMode
import me.rerere.rikkahub.plugin.loader.FetchPolicy
import me.rerere.rikkahub.plugin.manager.PluginManager
import me.rerere.rikkahub.plugin.repository.PluginRepository
import me.rerere.rikkahub.plugin.scanner.PluginScanner
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.net.InetAddress
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class PluginTest {
    @get:Rule val temp = TemporaryFolder()
    private val root by lazy { temp.newFolder() }
    private var allowed = true
    private fun manager() = PluginManager(PluginRepository(root)) { allowed }
    private val manifest = """{"id":"calc","name":"Calculator","entry":"main.js",
        "tools":[{"name":"add","description":"add","parameters":[{"name":"n","type":"integer","required":true}]}],
        "systemPrompt":"summary","sections":[{"name":"details","label":"More","file":"file:extra.md"}],
        "config":[{"name":"offset","type":"number","label":"Offset","default":2}]}"""

    private fun zip(script: String, extra: String = "pkg/extra.md"): ByteArrayInputStream {
        val output = ByteArrayOutputStream()
        ZipOutputStream(output).use { zip ->
            for ((name, contents) in listOf("pkg/manifest.json" to manifest, "pkg/main.js" to script, extra to "full prompt")) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(contents.encodeToByteArray())
                zip.closeEntry()
            }
        }
        return output.toByteArray().inputStream()
    }

    @Test
    fun normalImportConfigRegistrationJsAndDeletion() = runBlocking {
        val m = manager()
        val id = m.install { zip("""
            exports.add = async function(p) {
              dataStore.set("last",(dataStore.get("last")||0)+1);
              return (await Promise.resolve(p.n)) + config.offset + dataStore.get("last");
            }
        """) }
        assertTrue(m.tools().isEmpty())
        m.configure(id, true, emptyMap(), null)
        assertEquals("[Plugin: Calculator]\nsummary", m.prompts())
        m.folder("Utilities")
        val folder = m.entries.value.folders.single().id
        m.configure(id, true, mapOf("offset" to JsonPrimitive(4), "enable_details" to JsonPrimitive(true)), folder)
        val next = manager()
        assertTrue(next.prompts().contains("full prompt"))
        assertEquals(folder, next.entries.value.plugins.single().folderId)
        val tool = applyApprovalMode(next.tools(), ToolApprovalMode.Partial).single()
        assertTrue(tool.needsApproval(JsonNull))
        assertEquals("plugin_calc_add", tool.name)
        repeat(2) {
            val result = tool.execute(buildJsonObject { put("n", 3) })
            assertEquals((8 + it).toString(), (result.single() as UIMessagePart.Text).text)
        }
        assertEquals(0, next.activeCount)
        next.delete(id)
        assertTrue(next.tools().isEmpty())
        assertTrue(runCatching { tool.execute(JsonNull) }.isFailure)
    }

    @Test
    fun noManifestNetworkByDefault() = runBlocking {
        val m = manager()
        val id = m.install { zip("""
            exports.add = () => {
              let rejected=0;
              try { fetch("https://example.org"); } catch (_) { rejected++ }
              try { http.get("https://example.org"); } catch (_) { rejected++ }
              return [typeof require, typeof process, rejected];
            };
        """) }
        m.configure(id, true, emptyMap(), null)
        val result = m.tools().single().execute(JsonNull)
        assertEquals("""["undefined","undefined",2]""", (result.single() as UIMessagePart.Text).text)
    }

    @Test
    fun integrityFailureDisablesEvenWithRewrittenStamp() = runBlocking {
        val m = manager()
        m.install { zip("exports.add=()=>1") }
        m.configure("calc", true, emptyMap(), null)
        val tool = m.tools().single()
        val dir = root.resolve("packages/calc")
        dir.resolve("main.js").writeText("exports.add=()=>2")
        dir.resolve(".integrity").writeText(PluginScanner.digest(dir))
        assertTrue(runCatching { tool.execute(JsonNull) }.isFailure)
        assertFalse(PluginRepository(root).read().plugins.single().enabled)
        assertTrue(m.prompts().isEmpty())
        assertTrue(m.tools().isEmpty())
    }

    @Test
    fun rejectsEscapedZipAndUnsafePaths() {
        for (bad in listOf("../x", "pkg/../../x", "/bad", "pkg/..\\bad", "pkg/.integrity", "x:y")) {
            assertThrows(IllegalArgumentException::class.java) { PluginScanner.install(root, zip("", bad)) }
        }
    }

    @Test
    fun failClosedIncludingRedirect() {
        val hosts = listOf("example.com")
        val origin = "https://example.com".toHttpUrl()
        assertFalse(FetchPolicy.isUrlAllowed(origin.toString(), emptyList()))
        assertFalse(FetchPolicy.isUrlAllowed("https://example.com", listOf("*")))
        assertTrue(FetchPolicy.isUrlAllowed("https://api.example.com", hosts))
        assertFalse(FetchPolicy.isUrlAllowed("https://notexample.com", hosts))
        assertFalse(FetchPolicy.isUrlAllowed("file:///etc", hosts))
        assertFalse(FetchPolicy.publicAddress(InetAddress.getByName("127.0.0.1")))
        assertFalse(FetchPolicy.publicAddress(InetAddress.getByName("192.168.1.1")))
        assertThrows(IllegalArgumentException::class.java) { FetchPolicy.redirect(origin, "//example.net", hosts) }
        assertEquals("example.com", FetchPolicy.redirect(origin, "/entry", hosts).host)
    }

    @Test(timeout = 20_000)
    fun disablingCancelsExecutionAndDropsStaleTools() = runBlocking {
        val m = manager()
        m.install { zip("exports.add=()=>{while(true){}}") }
        m.configure("calc", true, emptyMap(), null)
        val tool = m.tools().single()
        val task = async { tool.execute(JsonNull) }
        withTimeout(4000) { while (m.activeCount == 0) delay(5) }
        allowed = false
        m.shutdown()
        withTimeout(5000) {
            try { task.await(); fail() } catch (_: CancellationException) {}
        }
        assertEquals(0, m.activeCount)
        assertTrue(m.tools().isEmpty())
        assertTrue(m.prompts().isBlank())
        assertTrue(runCatching { tool.execute(JsonNull) }.isFailure)
        allowed = true
        assertEquals(1, m.tools().size)
    }
}
