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
        val hits = (0 until 10_000).count { shouldCapture(random) }
        assertTrue("unexpected sample rate $hits", hits in 4_500..5_500)
    }

    @Test fun `draw target stays between one and five with requested default range`() {
        val random = SecureRandom()
        repeat(1000) { assertTrue(drawTarget(PresenceConfig(), random) in 2..5) }
        assertTrue(drawTarget(PresenceConfig(dailyMin = 0, dailyMax = 0), random) in 1..5)
    }

    @Test fun `generated slots honor active and quiet periods and minimum gap`() {
        val cfg = PresenceConfig(dailyMin = 4, dailyMax = 4, minGapMinutes = 35,
            activeStartMinutes = 8 * 60, activeEndMinutes = 20 * 60,
            quietStartMinutes = 13 * 60, quietEndMinutes = 14 * 60)
        val slots = generateSlots(cfg, LocalDate.of(2026, 12, 7), 4, SecureRandom())
        assertEquals(4, slots.size)
        val minutes = slots.map { Instant.ofEpochMilli(it).atZone(java.time.ZoneId.systemDefault()).let { z -> z.hour * 60 + z.minute } }
        assertTrue(minutes.all { it in 480 until 1200 && it !in 780 until 840 })
        assertTrue(slots.zipWithNext().all { (a, b) -> b - a >= 35 * 60_000L })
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
