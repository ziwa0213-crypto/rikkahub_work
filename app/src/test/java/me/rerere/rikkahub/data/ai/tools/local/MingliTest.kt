package me.rerere.rikkahub.data.ai.tools.local

import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import me.rerere.ai.ui.UIMessagePart
import me.rerere.rikkahub.data.ai.tools.ToolTier
import me.rerere.rikkahub.data.ai.tools.shouldOfferMingli
import me.rerere.rikkahub.data.ai.tools.tierOf
import me.rerere.rikkahub.data.model.AssistantMode
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.nio.file.Files

class MingliTest {
    @get:Rule
    val temp = TemporaryFolder()

    private val root = File("src/main/assets").takeIf(File::isDirectory) ?: File("app/src/main/assets")
    private fun manifest() = MingliFiles(root.resolve("mingli/files.sha256").readLines()) { root.resolve(it).inputStream() }

    @Test
    fun toolsRequireOrdinaryOptedInSingleChat() {
        for (mode in AssistantMode.entries) {
            val selected = listOf(LocalToolOption.Mingli)
            assertEquals(mode == AssistantMode.WORK || mode == AssistantMode.ROLE,
                shouldOfferMingli(mode, true, true, selected))
            assertFalse(shouldOfferMingli(mode, true, false, selected))
            assertFalse(shouldOfferMingli(mode, false, true, selected))
            assertFalse(shouldOfferMingli(mode, true, true, emptyList()))
        }
        for (tool in listOf("mingli", "mingli_guide")) assertEquals(ToolTier.L0_READ, tierOf(tool, JsonNull))
    }

    @Test
    fun fullGuideForEveryTemplate() = runBlocking {
        val tool = createMingliGuideTool { root.resolve(it).readText() }
        val all = root.resolve("mingli/templates").listFiles()!!.filter { it.extension == "md" }
        assertEquals(14, all.size)
        all.forEach { file ->
            val response = tool.execute(buildJsonObject { put("system", file.nameWithoutExtension) })
            val text = (response.single() as UIMessagePart.Text).text
            assertEquals(file.readText(), text)
            assertFalse(text.contains("[Tool output truncated"))
            val length = text.codePointCount(0, text.length)
            if (file.name == "吠陀.md") assertEquals(33720, length)
            if (file.name == "六爻.md") assertEquals(40065, length)
        }
    }

    @Test
    fun chartUsesObjectsAndJsonLiterals() = runBlocking {
        val tool = createMingliTool { system, params ->
            assertEquals("八字", system)
            assertEquals("""{"year":1990}""", params.toString())
            "ok"
        }
        for (params in listOf("""{"year":1990}""", """"{\"year\":1990}"""")) {
            val reply = tool.execute(Json.parseToJsonElement("""{"system":"八字","params":$params}"""))
            assertEquals("ok", (reply.single() as UIMessagePart.Text).text)
        }
    }

    @Test
    fun shellOnlyAcceptsLiteralSystemName() {
        assertTrue(mingliCommand("八字").contains("--params-file -"))
        for (bad in listOf("a b", "../", "foo'bar", "x\ny", "", "a;b")) {
            assertThrows(IllegalArgumentException::class.java) { mingliCommand(bad) }
        }
    }

    @Test
    fun signedAssetsDeployedMissingOnlyAndRejectUnexpectedModules() {
        val files = manifest()
        val dir = temp.newFolder()
        files.install(dir)
        assertTrue(files.isInstalled(dir))
        files.verify(dir)
        val changed = dir.resolve(".rikkahub/mingli/py/other.py")
        changed.writeText("changed")
        assertThrows(MingliConflict::class.java) { files.verify(dir) }
        changed.delete()
        val router = dir.resolve(".rikkahub/mingli/py/mingli_router.py")
        router.writeText("your changes")
        files.install(dir)
        assertEquals("your changes", router.readText())
        assertThrows(MingliConflict::class.java) { files.verify(dir) }
    }

    @Test
    fun refusesSymlinksAndEscapes() {
        val outside = temp.newFolder()
        val dir = temp.newFolder()
        Files.createSymbolicLink(dir.resolve(".rikkahub").toPath(), outside.toPath())
        assertThrows(MingliConflict::class.java) { manifest().install(dir) }
        assertEquals(0, outside.listFiles()!!.size)
        assertThrows(IllegalArgumentException::class.java) {
            MingliFiles(listOf("fake  mingli/py/../bad.py")) { error("must not open") }
        }
    }
}
