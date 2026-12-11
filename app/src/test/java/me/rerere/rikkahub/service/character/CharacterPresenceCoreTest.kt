package me.rerere.rikkahub.service.character

import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import me.rerere.rikkahub.data.model.Character
import me.rerere.rikkahub.data.model.PresenceConfig
import me.rerere.rikkahub.service.ConversationSession
import me.rerere.rikkahub.service.FakeConversationStore
import me.rerere.rikkahub.utils.JsonInstant
import org.junit.Assert.*
import org.junit.Test
import java.security.SecureRandom
import java.time.Instant
import java.time.LocalDate
import kotlin.uuid.Uuid

class CharacterPresenceCoreTest {
    @Test fun `text cleaning redacts long digit sequences and truncates`() {
        assertEquals("order *** ok", PresenceText.clean(" order 123456789 ok ", 40))
        assertEquals("abc", PresenceText.clean("abcdef", 3))
    }

    @Test fun `capture sampling stays in the specified probability band`() {
        val random = SecureRandom()
        val hits = (0 until 10_000).count { shouldCapture(random, 50) }
        assertTrue("unexpected sample rate $hits", hits in 4_500..5_500)
    }

    @Test fun `draw target honors zero to one thousand with safe range normalization`() {
        val random = SecureRandom()
        repeat(1000) { assertTrue(drawTarget(PresenceConfig(), random) in 2..5) }
        assertEquals(0, drawTarget(PresenceConfig(dailyMin = 0, dailyMax = 0), random))
        assertEquals(1000, drawTarget(PresenceConfig(dailyMin = 1000, dailyMax = 1000), random))
        assertEquals(1000, drawTarget(PresenceConfig(dailyMin = 2000, dailyMax = -1), random))
        assertEquals(0, screenshotDailyLimit(PresenceConfig(screenshotDailyMax = -1)))
        assertEquals(1000, screenshotDailyLimit(PresenceConfig(screenshotDailyMax = 5000)))
        assertFalse(shouldCapture(random, -1))
        assertTrue(shouldCapture(random, 200))
    }

    @Test fun `generated slots cover the whole day and clamp consecutive maximum gaps`() {
        val day = LocalDate.of(2026, 12, 7)
        val cfg = PresenceConfig(minGapMinutes = 10080, maxGapMinutes = 60,
            activeStartMinutes = 1000, activeEndMinutes = 500,
            quietStartMinutes = 0, quietEndMinutes = 1439)
        val random = object : SecureRandom() { override fun nextInt(bound: Int) = bound - 1 }
        val slots = generateSlots(cfg, day, 10, random)
        assertEquals(10, slots.size)
        assertTrue(slots.zipWithNext().all { (a, b) -> b >= a && b - a <= 60 * 60_000L })
        val free = generateSlots(cfg.copy(maxGapMinutes = 0), day, 10, random)
        assertEquals(10, free.size)
        assertTrue(free.zipWithNext().any { (a, b) -> b - a > 60 * 60_000L })
        assertTrue(slots.all { isQuiet(cfg, Instant.ofEpochMilli(it).atZone(java.time.ZoneId.systemDefault()).let { z -> z.hour * 60 + z.minute }) })
        assertEquals(slots, generateSlots(cfg.copy(minGapMinutes = 0, quietStartMinutes = 0,
            quietEndMinutes = 0, activeStartMinutes = 0, activeEndMinutes = 1439), day, 10, random))
    }

    @Test fun `available windows remove cross-day and same-day quiet intervals`() {
        val day = LocalDate.of(2026, 12, 7)
        val crossDay = availableWindows(PresenceConfig(quietStartMinutes = 1380, quietEndMinutes = 480), day)
        assertEquals(1, crossDay.size)
        assertEquals(480, Instant.ofEpochMilli(crossDay.single().first).atZone(java.time.ZoneId.systemDefault()).hour * 60 +
            Instant.ofEpochMilli(crossDay.single().first).atZone(java.time.ZoneId.systemDefault()).minute)
        assertEquals(1380, Instant.ofEpochMilli(crossDay.single().last + 1).atZone(java.time.ZoneId.systemDefault()).hour * 60 +
            Instant.ofEpochMilli(crossDay.single().last + 1).atZone(java.time.ZoneId.systemDefault()).minute)

        val split = availableWindows(PresenceConfig(quietStartMinutes = 720, quietEndMinutes = 840), day)
        assertEquals(2, split.size)
        assertEquals(6, generateSlots(PresenceConfig(quietStartMinutes = 720, quietEndMinutes = 840,
            minGapMinutes = 0), day, 6, SecureRandom()).size)
        val times = generateSlots(PresenceConfig(quietStartMinutes = 720, quietEndMinutes = 840,
            minGapMinutes = 0), day, 6, SecureRandom()).map { Instant.ofEpochMilli(it).atZone(java.time.ZoneId.systemDefault()) }
        assertTrue(times.any { it.hour < 12 })
        assertTrue(times.any { it.hour >= 14 })
    }

    @Test fun `slot probability endpoints are deterministic`() {
        val random = SecureRandom()
        repeat(10) {
            assertTrue(shouldTriggerSlot(random, 100))
            assertFalse(shouldTriggerSlot(random, 0))
        }
        assertTrue(shouldTriggerSlot(random, 200))
        assertFalse(shouldTriggerSlot(random, -1))
    }

    @Test fun `probability threshold and safe slot count are exact`() {
        val low = object : SecureRandom() { override fun nextInt(bound: Int): Int = 24 }
        val boundary = object : SecureRandom() { override fun nextInt(bound: Int): Int = 25 }
        assertTrue(shouldTriggerSlot(low, 25))
        assertFalse(shouldTriggerSlot(boundary, 25))
        val config = PresenceConfig(minGapMinutes = 0, quietStartMinutes = 0, quietEndMinutes = 0)
        assertEquals(1000, generateSlots(config, LocalDate.of(2026, 12, 9), Int.MAX_VALUE, SecureRandom()).size)
        assertTrue(generateSlots(config, LocalDate.of(2026, 12, 9), 0, SecureRandom()).isEmpty())
    }

    @Test fun `quiet windows follow local wall time through daylight saving transitions`() {
        val previous = java.util.TimeZone.getDefault()
        try {
            java.util.TimeZone.setDefault(java.util.TimeZone.getTimeZone("America/New_York"))
            val config = PresenceConfig(quietStartMinutes = 60, quietEndMinutes = 150, minGapMinutes = 0)
            for (day in listOf(LocalDate.of(2026, 3, 8), LocalDate.of(2026, 11, 1))) {
                val windows = availableWindows(config, day)
                for (window in windows) {
                    var at = window.first
                    while (at <= window.last) {
                        val local = Instant.ofEpochMilli(at).atZone(java.time.ZoneId.systemDefault())
                        assertFalse(isQuiet(config, local.hour * 60 + local.minute))
                        at += 60_000
                    }
                }
                val times = generateSlots(config, day, 20, SecureRandom())
                assertEquals(20, times.size)
                val zone = java.time.ZoneId.systemDefault()
                val start = day.atStartOfDay(zone).toInstant().toEpochMilli()
                val end = day.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
                assertTrue(times.all { it in start until end })
            }
        } finally {
            java.util.TimeZone.setDefault(previous)
        }
    }

    @Test fun `bulk app selection supports all presence lists including sensitive defaults`() {
        val apps = setOf("reader.app", "mail.app") + SensitiveAppPolicy.BUILT_IN
        val notifications = updatePresenceAppSelection(PresenceConfig(notificationWhitelist = setOf("old.app")),
            "notifications", apps, selected = true)
        assertEquals(setOf("old.app") + apps, notifications.notificationWhitelist)
        assertTrue(updatePresenceAppSelection(notifications, "notifications", apps, selected = false)
            .notificationWhitelist.isEmpty())

        val screenshots = updatePresenceAppSelection(PresenceConfig(), "screenshots", apps, selected = true)
        assertEquals(apps, screenshots.screenshotWhitelist)
        assertTrue(updatePresenceAppSelection(screenshots, "screenshots", apps, selected = false)
            .screenshotWhitelist.isEmpty())

        val sensitive = updatePresenceAppSelection(PresenceConfig(disabledSensitivePackages = SensitiveAppPolicy.BUILT_IN),
            "sensitive", apps, selected = true)
        assertEquals(setOf("reader.app", "mail.app"), sensitive.sensitivePackages)
        assertTrue(sensitive.disabledSensitivePackages.isEmpty())
        val cleared = updatePresenceAppSelection(sensitive, "sensitive", apps, selected = false)
        assertTrue(cleared.sensitivePackages.isEmpty())
        assertEquals(SensitiveAppPolicy.BUILT_IN, cleared.disabledSensitivePackages)
        val old = PresenceConfig(sensitivePackages = setOf("hidden.app"), disabledSensitivePackages = SensitiveAppPolicy.BUILT_IN)
        assertEquals(old, updatePresenceAppSelection(old, "sensitive", emptySet(), selected = true))
        assertTrue("hidden.app" in updatePresenceAppSelection(old, "sensitive", apps, selected = true).sensitivePackages)
    }

    @Test fun `old character json gets disabled presence defaults`() {
        val json = JsonInstant.encodeToString(buildJsonObject { put("id", Uuid.random().toString()) })
        val character = JsonInstant.decodeFromString<Character>(json)
        assertEquals(PresenceConfig(), character.presence)
    }

    @Test fun `night sleep enters after ten minutes and clears only after awake threshold`() {
        val base = 1_000_000L
        assertFalse(nextNightSleeping(false, PresenceScreenState.Screen.OFF, base + 9 * 60_000, base, true,
            10 * 60_000L, 0, 5 * 60_000L))
        assertTrue(nextNightSleeping(false, PresenceScreenState.Screen.OFF, base + 10 * 60_000, base, true,
            10 * 60_000L, 0, 5 * 60_000L))
        assertTrue(nextNightSleeping(true, PresenceScreenState.Screen.OFF, base + 86_400_000, base, false,
            10 * 60_000L, 0, 5 * 60_000L)) // crossing midnight alone does not wake it
        assertTrue(nextNightSleeping(true, PresenceScreenState.Screen.IN_USE, base + 4 * 60_000, base, false,
            10 * 60_000L, base, 5 * 60_000L))
        assertFalse(nextNightSleeping(true, PresenceScreenState.Screen.IN_USE, base + 5 * 60_000, base, false,
            10 * 60_000L, base, 5 * 60_000L))
    }

    @Test fun `sensitive matching is exact prefix and does not block common messengers`() {
        assertTrue(SensitiveAppPolicy.matches("com.icbc.mobile", setOf("com.icbc")))
        assertFalse(SensitiveAppPolicy.matches("com.icbcfoo", setOf("com.icbc")))
        assertFalse(SensitiveAppPolicy.matches("com.tencent.mm", SensitiveAppPolicy.BUILT_IN))
        assertFalse(SensitiveAppPolicy.matches("com.tencent.mobileqq", SensitiveAppPolicy.BUILT_IN))
    }

    @Test fun `flush post-commit failure is resolved from exact message row`() = runBlocking {
        val id = Uuid.random()
        val store = FakeConversationStore()
        store.afterWrite = { throw IllegalStateException("FTS failed after durable transcript write") }
        val session = ConversationSession(id, me.rerere.rikkahub.data.model.Conversation.ofId(id), this, store, {})
        session.initialize(load = { null }, create = { me.rerere.rikkahub.data.model.Conversation.ofId(id) })
        val message = me.rerere.ai.ui.UIMessage.assistant("hello")
        val result = session.persistPresenceMessage(message, session.incarnation) { cid, nodeId, messageId ->
            val row = store.persisted?.messageNodes?.firstOrNull { it.id == nodeId }
            cid == id && row?.messages?.any { it.id == messageId } == true
        }
        assertEquals(ConversationSession.PresenceCommitState.COMMITTED, result)
        assertTrue(store.persisted!!.currentMessages.any { it.id == message.id })
    }

    @Test fun `database verification failure is unknown and leaves message in memory`() = runBlocking {
        val id = Uuid.random()
        val store = FakeConversationStore()
        val session = ConversationSession(id, me.rerere.rikkahub.data.model.Conversation.ofId(id), this, store, {})
        session.initialize(load = { null }, create = { me.rerere.rikkahub.data.model.Conversation.ofId(id) })
        val message = me.rerere.ai.ui.UIMessage.assistant("verification unavailable")
        val result = session.persistPresenceMessage(message, session.incarnation) { _, _, _ ->
            throw IllegalStateException("database verification unavailable")
        }
        assertEquals(ConversationSession.PresenceCommitState.UNKNOWN, result)
        assertTrue(session.state.value.messageNodes.any { node -> node.messages.any { it.id == message.id } })
    }

    @Test fun `confirmed failed write removes in-memory message before later idle flush`() = runBlocking {
        val id = Uuid.random()
        val store = FakeConversationStore()
        store.beforeWrite = { throw IllegalStateException("transaction failed") }
        val session = ConversationSession(id, me.rerere.rikkahub.data.model.Conversation.ofId(id), this, store, {})
        session.initialize(load = { null }, create = { me.rerere.rikkahub.data.model.Conversation.ofId(id) })
        val message = me.rerere.ai.ui.UIMessage.assistant("not durable")
        val result = session.persistPresenceMessage(message, session.incarnation) { _, _, _ -> false }
        assertEquals(ConversationSession.PresenceCommitState.NOT_COMMITTED, result)
        assertFalse(session.state.value.messageNodes.any { node -> node.messages.any { it.id == message.id } })
        session.flush()
        assertNull(store.persisted)
    }
}
