package me.rerere.rikkahub.service.character

import kotlinx.coroutines.*
import kotlinx.serialization.json.*
import me.rerere.ai.core.InputSchema
import me.rerere.ai.ui.UIMessagePart
import me.rerere.rikkahub.data.ai.tools.*
import me.rerere.rikkahub.data.ai.tools.local.buildPresenceTools
import me.rerere.rikkahub.data.datastore.Settings
import me.rerere.rikkahub.data.model.AssistantMode
import me.rerere.rikkahub.data.model.Character
import me.rerere.rikkahub.data.model.PresenceConfig
import me.rerere.rikkahub.data.model.ToolApprovalMode
import org.junit.Assert.*
import org.junit.Test
import kotlin.uuid.Uuid

class PresenceToolsTest {
    private val id = Uuid.random()
    private val now = 12_000_000L
    private val names = listOf("presence_now", "presence_notifications", "presence_media", "presence_screen", "presence_screenshot")
    private class Source : PresenceSenseSource {
        var cfg: PresenceConfig? = PresenceConfig(enabled = true, mediaEnabled = true,
            notificationWhitelist = setOf("chat"), screenshotEnabled = true, screenshotWhitelist = setOf("reader"))
        var pkg: String? = "reader"
        var blocked = false
        var screenState = "in_use"
        var permission = true
        var sampled = false
        var sampleCalls = 0
        var contentReads = 0
        var captures = 0
        var screenshotCount = 0
        var accessible = true
        var description: String? = "A screen 123456 title"
        var playing: PresenceMedia? = PresenceMedia("player", "Song 123456", "Artist")
        var items = emptyList<CharacterNotification>()
        var afterRead: suspend () -> Unit = {}
        var afterCapture: suspend () -> Unit = {}
        override suspend fun config(id: Uuid) = cfg
        override suspend fun foregroundPackage() = pkg
        override fun sensitive(config: PresenceConfig, packageName: String?) = blocked
        override fun screen() = screenState
        override fun foregroundPermission() = permission
        override fun appLabel(packageName: String): String { contentReads++; return "Label $packageName 123456" }
        override fun notifications(config: PresenceConfig, limit: Int): List<CharacterNotification> {
            contentReads++
            return items.filter { it.packageName in config.notificationWhitelist }.takeLast(limit)
        }
        override fun media(): PresenceMedia? { contentReads++; return playing }
        override suspend fun lastChatAt(id: Uuid): Long { contentReads++; afterRead(); return 11_880_000L }
        override fun sampleScreenshot(config: PresenceConfig): Boolean { sampleCalls++; return sampled }
        override suspend fun ensureScreenshotDay() {}
        override fun screenshotUsed(id: Uuid) = screenshotCount
        override fun screenshotAvailable() = accessible
        override fun recordScreenshot(id: Uuid) { screenshotCount++ }
        override suspend fun screenshot(id: Uuid, config: PresenceConfig, maxChars: Int, explicit: Boolean, onCaptured: suspend () -> Boolean): String? {
            captures++
            if (!onCaptured()) return null
            afterCapture()
            return description
        }
    }
    private fun reader(source: Source) = PresenceSenseReader(source) { now }
    private suspend fun execute(source: Source, name: String, args: JsonObject = buildJsonObject {}): JsonObject {
        val reader = reader(source)
        val tool = buildPresenceTools { kind, argument -> reader.read(id, kind, argument) }.single { it.name == name }
        val part = tool.execute(args).single() as UIMessagePart.Text
        return Json.parseToJsonElement(part.text).jsonObject
    }

    @Test fun `only ordinary enabled role requests register presence tools`() {
        val role = Character(presence = PresenceConfig(enabled = true))
        val settings = Settings(characters = listOf(role))
        for (mode in AssistantMode.entries) {
            assertEquals(mode == AssistantMode.ROLE, shouldOfferPresenceTool(mode, role.id, settings))
            assertFalse(shouldOfferPresenceTool(mode, role.id, settings, presenceToolsEnabled = false))
        }
        assertFalse(shouldOfferPresenceTool(AssistantMode.ROLE, Uuid.random(), settings))
        assertFalse(shouldOfferPresenceTool(AssistantMode.ROLE, role.id, settings.copy(characters = listOf(role.copy(presence = PresenceConfig())))))
    }

    @Test fun `all five tools are L0 and retain the normal approval policy`() {
        val tools = buildPresenceTools { _, _ -> buildJsonObject {} }
        assertEquals(names, tools.map { it.name })
        for (tool in tools) {
            val args = buildJsonObject {}
            assertEquals(ToolTier.L0_READ, tierOf(tool.name, args))
            assertFalse(applyApprovalMode(listOf(tool), ToolApprovalMode.Partial).single().needsApproval(args))
            assertTrue(applyApprovalMode(listOf(tool), ToolApprovalMode.AskAll).single().needsApproval(args))
            assertFalse(applyApprovalMode(listOf(tool), ToolApprovalMode.AllowAll).single().needsApproval(args))
            assertTrue(tool.description.isNotBlank())
        }
        val limit = (tools[1].parameters() as InputSchema.Obj).properties.getValue("limit").jsonObject
        assertEquals(listOf(1, 10, 5), listOf("minimum", "maximum", "default").map { limit.getValue(it).jsonPrimitive.int })
        val max = (tools[4].parameters() as InputSchema.Obj).properties.getValue("max_chars").jsonObject
        assertEquals(listOf(200, 800, 500), listOf("minimum", "maximum", "default").map { max.getValue(it).jsonPrimitive.int })
    }

    @Test fun `integer arguments default clamp and malformed outer input never reads`() = runBlocking {
        val calls = mutableListOf<Pair<PresenceRead, Int>>()
        val tools = buildPresenceTools { kind, argument -> calls.add(kind to argument); buildJsonObject {} }
        val notifications = tools[1]
        for (args in listOf(buildJsonObject {}, buildJsonObject { put("limit", -5) }, buildJsonObject { put("limit", 99) },
            buildJsonObject { put("limit", false) }, buildJsonObject { put("limit", 1.5) },
            buildJsonObject { put("limit", Long.MAX_VALUE) }, buildJsonObject { put("limit", "10") })) notifications.execute(args)
        assertEquals(listOf(5, 1, 10, 5, 5, 10, 5), calls.map { it.second })
        calls.clear()
        for (args in listOf(buildJsonObject {}, buildJsonObject { put("max_chars", 0) }, buildJsonObject { put("max_chars", 5000) })) tools[4].execute(args)
        assertEquals(listOf(500, 200, 800), calls.map { it.second })
        calls.clear()
        assertTrue((notifications.execute(JsonNull).single() as UIMessagePart.Text).text.contains("invalid_arguments"))
        assertTrue(calls.isEmpty())
    }

    @Test fun `disabled subfeatures return unavailability without content reads`() = runBlocking {
        val source = Source().apply { cfg = cfg!!.copy(notificationEnabled = false, mediaEnabled = false, screenshotEnabled = false) }
        assertEquals(presenceUnavailable("notification_disabled"), execute(source, names[1]))
        assertEquals(presenceUnavailable("media_disabled"), execute(source, names[2]))
        assertEquals(presenceUnavailable("screenshot_disabled"), execute(source, names[4]))
        assertEquals(0, source.contentReads)
        assertEquals(0, source.captures)
        source.cfg = source.cfg!!.copy(enabled = false)
        for (name in names) assertEquals(presenceUnavailable("settings_changed"), execute(source, name))
        assertEquals(0, source.contentReads)
    }

    @Test fun `sensitive app pauses every tool before any content access`() = runBlocking {
        val source = Source().apply { blocked = true }
        for (name in names) assertEquals(buildJsonObject { put("paused", "sensitive_app") }, execute(source, name))
        assertEquals(0, source.contentReads)
        assertEquals(0, source.captures)
    }

    @Test fun `empty notification whitelist never reads and notification results are bounded sanitized and relative`() = runBlocking {
        val source = Source().apply { cfg = cfg!!.copy(notificationWhitelist = emptySet()) }
        assertEquals(buildJsonObject { put("items", buildJsonArray {}); put("unavailable", "no_whitelist") }, execute(source, names[1]))
        assertEquals(0, source.contentReads)
        source.cfg = source.cfg!!.copy(notificationWhitelist = setOf("chat"))
        source.items = (1..12).map { CharacterNotification("chat", "chat", now - (13 - it) * 60_000L, "  title 123456 ", "body\n1234567") } +
            CharacterNotification("secret", "secret", now, "private", "private")
        val items = execute(source, names[1], buildJsonObject { put("limit", 50) }).getValue("items").jsonArray
        assertEquals(10, items.size)
        val first = items.first().jsonObject
        assertEquals(1, first.getValue("posted_minutes_ago").jsonPrimitive.int)
        assertEquals(setOf("app", "title", "text", "posted_minutes_ago"), first.keys)
        assertEquals("title ***", first.getValue("title").jsonPrimitive.content)
        assertEquals("body ***", first.getValue("text").jsonPrimitive.content)
        assertEquals("chat", first.getValue("app").jsonObject.getValue("package").jsonPrimitive.content)
        assertFalse(items.toString().contains("private"))
        assertFalse(items.toString().contains("123456"))
    }

    @Test fun `inbox enforces whitelist retention and requested count`() {
        CharacterPresenceInbox.clear()
        try {
            val source = Source()
            val cfg = source.cfg!!
            val character = Character(presence = cfg)
            val timestamp = System.currentTimeMillis()
            for (n in 1..12) CharacterPresenceInbox.offer(CharacterNotification("chat", "app", timestamp, "title", "$n"), listOf(character))
            CharacterPresenceInbox.offer(CharacterNotification("secret", "secret", timestamp, "secret", "secret"), listOf(character))
            CharacterPresenceInbox.offer(CharacterNotification("chat", "expired", timestamp - 73 * 3_600_000L, "expired", "expired"), listOf(character))
            assertEquals(10, CharacterPresenceInbox.snapshot(cfg, 99).size)
            assertEquals(5, CharacterPresenceInbox.snapshot(cfg).size)
            assertEquals("12", CharacterPresenceInbox.snapshot(cfg, 0).single().text)
            assertTrue(CharacterPresenceInbox.snapshot(cfg.copy(notificationEnabled = false), 10).isEmpty())
            assertTrue(CharacterPresenceInbox.snapshot(cfg, 10).all { it.packageName == "chat" && it.at == timestamp })
        } finally { CharacterPresenceInbox.clear() }
    }

    @Test fun `media distinguishes playing and paused and sanitizes app metadata`() = runBlocking {
        val source = Source()
        val playing = execute(source, names[2])
        assertTrue(playing.getValue("playing").jsonPrimitive.boolean)
        assertEquals("Song ***", playing.getValue("title").jsonPrimitive.content)
        assertEquals("Label player ***", playing.getValue("app").jsonObject.getValue("label").jsonPrimitive.content)
        source.playing = null
        assertEquals(buildJsonObject { put("playing", false) }, execute(source, names[2]))
    }

    @Test fun `screen omits disabled foreground detection and reports missing permission`() = runBlocking {
        val source = Source()
        val screen = execute(source, names[3])
        assertEquals("in_use", screen.getValue("screen").jsonPrimitive.content)
        assertEquals("reader", screen.getValue("foreground_app").jsonObject.getValue("package").jsonPrimitive.content)
        assertEquals(2, screen.getValue("since_last_chat_minutes").jsonPrimitive.int)
        source.cfg = source.cfg!!.copy(foregroundDetect = false)
        assertFalse(execute(source, names[3]).containsKey("foreground_app"))
        source.cfg = source.cfg!!.copy(foregroundDetect = true)
        source.pkg = null; source.permission = false; source.screenState = "locked"
        val unavailable = execute(source, names[3])
        assertEquals("permission", unavailable.getValue("foreground_unavailable").jsonPrimitive.content)
        assertEquals("locked", unavailable.getValue("screen").jsonPrimitive.content)
    }

    @Test fun `explicit screenshot bypasses sampling and counts exactly one successful OCR`() = runBlocking {
        val source = Source()
        val screenshot = execute(source, names[4])
        assertEquals("A screen *** title", screenshot.getValue("text").jsonPrimitive.content)
        assertFalse(screenshot.getValue("truncated").jsonPrimitive.boolean)
        assertEquals(0, source.sampleCalls)
        assertEquals(1, source.captures)
        assertEquals(1, source.screenshotCount)
    }

    @Test fun `explicit screenshot gates deny without capture and failures do not count success`() = runBlocking {
        val source = Source()
        source.cfg = source.cfg!!.copy(screenshotWhitelist = emptySet())
        assertEquals(presenceUnavailable("app_not_whitelisted"), execute(source, names[4]))
        source.cfg = source.cfg!!.copy(screenshotWhitelist = setOf("reader")); source.screenState = "off"
        assertEquals(presenceUnavailable("screen_not_in_use"), execute(source, names[4]))
        source.screenState = "in_use"; source.screenshotCount = 2
        assertEquals(presenceUnavailable("daily_limit"), execute(source, names[4]))
        source.screenshotCount = 0; source.accessible = false
        assertEquals(presenceUnavailable("no_accessibility"), execute(source, names[4]))
        assertEquals(0, source.captures)
        source.accessible = true; source.description = null
        assertEquals(presenceUnavailable("ocr_failed"), execute(source, names[4]))
        assertEquals(0, source.screenshotCount)
    }

    @Test fun `concurrent screenshot tools serialize daily cap`() = runBlocking {
        val source = Source().apply { cfg = cfg!!.copy(screenshotDailyMax = 1); afterCapture = { yield() } }
        val reader = reader(source)
        val results = coroutineScope { (1..2).map { async { reader.read(id, PresenceRead.SCREENSHOT, 500) } }.awaitAll() }
        assertEquals(1, source.captures)
        assertEquals(1, source.screenshotCount)
        assertEquals(1, results.count { it == presenceUnavailable("daily_limit") })
    }

    @Test fun `screenshot zero disables capture and expanded cap passes the old five limit`() = runBlocking {
        val source = Source().apply { cfg = cfg!!.copy(screenshotDailyMax = 0, hitProbability = 0) }
        assertEquals(presenceUnavailable("daily_limit"), execute(source, names[4]))
        assertEquals(0, source.captures)
        source.cfg = source.cfg!!.copy(screenshotDailyMax = 1000)
        source.screenshotCount = 999
        assertTrue(execute(source, names[4]).containsKey("text"))
        assertEquals(1000, source.screenshotCount)
        assertEquals(presenceUnavailable("daily_limit"), execute(source, names[4]))
        assertEquals(1, source.captures)
        // Zero proactive probability does not disable the existing read-only aggregate.
        assertTrue(execute(source, names[0]).containsKey("screen"))
    }

    @Test fun `screenshots sanitize before truncating and allow up to eight hundred characters`() {
        val text = "123456\n" + "文".repeat(810)
        val small = presenceScreenshotText(text, 0)
        val large = presenceScreenshotText(text, 5000)
        assertEquals(200, small.getValue("text").jsonPrimitive.content.length)
        assertEquals(800, large.getValue("text").jsonPrimitive.content.length)
        assertTrue(small.getValue("text").jsonPrimitive.content.startsWith("*** "))
        assertTrue(large.getValue("truncated").jsonPrimitive.boolean)
    }

    @Test fun `aggregate keeps existing field names and string app types with automatic sampling`() = runBlocking {
        val source = Source().apply { items = listOf(CharacterNotification("chat", "Chat", now, "Title", "Text")) }
        val snapshot = execute(source, names[0])
        assertEquals(setOf("time", "screen", "foreground_app", "media", "recent_notifications", "since_last_chat_minutes"), snapshot.keys)
        assertEquals("reader", snapshot.getValue("foreground_app").jsonPrimitive.content)
        assertEquals("player", snapshot.getValue("media").jsonObject.getValue("app").jsonPrimitive.content)
        assertEquals("Chat", snapshot.getValue("recent_notifications").jsonArray.single().jsonObject.getValue("app").jsonPrimitive.content)
        assertEquals(0, source.captures)
        assertEquals(1, source.sampleCalls)
        source.sampled = true
        assertTrue(execute(source, names[0]).containsKey("vision"))
        assertEquals(1, source.screenshotCount)
    }

    @Test fun `revoked config or sensitive foreground during suspending reads never leaks content`() = runBlocking {
        val source = Source()
        source.afterRead = { source.cfg = source.cfg!!.copy(enabled = false) }
        assertEquals(presenceUnavailable("settings_changed"), execute(source, names[3]))
        source.cfg = PresenceConfig(enabled = true, screenshotEnabled = true, screenshotWhitelist = setOf("reader"))
        source.afterCapture = { source.blocked = true }
        assertEquals(buildJsonObject { put("paused", "sensitive_app") }, execute(source, names[4]))
        source.blocked = false
        source.afterCapture = { source.cfg = source.cfg!!.copy(screenshotEnabled = false) }
        assertEquals(presenceUnavailable("settings_changed"), execute(source, names[4]))
    }

    @Test fun `OCR cancellation propagates through tool without counting a success`() = runBlocking {
        val source = Source().apply { afterCapture = { throw CancellationException("cancel OCR") } }
        try {
            execute(source, names[4])
            fail("Expected cancellation")
        } catch (expected: CancellationException) { assertEquals("cancel OCR", expected.message) }
        assertEquals(0, source.screenshotCount)
    }
}
