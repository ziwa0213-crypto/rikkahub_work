package me.rerere.rikkahub.service.character

import me.rerere.rikkahub.data.model.PresenceConfig
import me.rerere.rikkahub.utils.JsonInstant
import org.junit.Assert.*
import org.junit.Test
import java.security.SecureRandom
import java.time.LocalDate
import java.time.ZoneId
import kotlin.uuid.Uuid

class PresenceSchedulingTest {
    private val date = LocalDate.of(2026, 12, 8)
    private fun at(hour: Int, minute: Int = 0): Long = date.atTime(hour, minute)
        .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    private val cfg = PresenceConfig(enabled = true, dailyMin = 5, dailyMax = 5, minGapMinutes = 30)
    private fun state() = PresenceRuntimeState(day = date.toString(), configHash = scheduleHash(cfg), dailyTarget = 5)

    @Test fun `a second stale caller cannot bypass cooldown or quota`() {
        val id = Uuid.random()
        val first = state().claim(id, at(10), 90 * 60_000L, scheduleHash(cfg))
        assertNotNull(first.second)
        assertEquals(1, first.first.used)
        assertEquals(at(10), first.first.lastSpokeAt)
        assertNull(first.first.claim(id, at(10), 90 * 60_000L).second)
        val exhausted = first.first.copy(used = 5)
        assertNull(exhausted.claim(id, at(15), 0).second)
        // A separate character has a separate counter.
        assertNotNull(state().claim(Uuid.random(), at(10), 90 * 60_000L).second)
    }

    @Test fun `failed claim rolls back only its own day and preserves cooldown`() {
        val (claimed, claim) = state().claim(Uuid.random(), at(23), 90 * 60_000L)
        val rolledBack = claimed.rollback(claim!!)
        assertEquals(0, rolledBack.used)
        assertEquals(at(23), rolledBack.lastSpokeAt)
        assertNull(rolledBack.claim(claim.characterId, at(23, 1), 90 * 60_000L).second)
        val tomorrow = claimed.copy(day = date.plusDays(1).toString(), used = 2)
        assertSame(tomorrow, tomorrow.rollback(claim))
    }

    @Test fun `claims reject stale date stale configuration and sleeping state`() {
        val latest = state()
        assertNull(latest.copy(day = date.minusDays(1).toString()).claim(Uuid.random(), at(10), 0).second)
        assertNull(latest.claim(Uuid.random(), at(10), 0, latest.configHash + 1).second)
        assertNull(latest.copy(nightSleeping = true).claim(Uuid.random(), at(10), 0).second)
        assertNull(latest.copy(dailyTarget = 0).claim(Uuid.random(), at(10), 0).second)
    }

    @Test fun `crash serialization retains quota and cooldown before generation`() {
        val (claimed, _) = state().claim(Uuid.random(), at(10), 90 * 60_000L)
        val restored = JsonInstant.decodeFromString<PresenceRuntimeState>(JsonInstant.encodeToString(claimed))
        assertEquals(claimed, restored)
        assertNull(restored.claim(Uuid.random(), at(10, 1), 90 * 60_000L).second)
    }

    @Test fun `configuration replan subtracts the already claimed quota`() {
        val original = state().copy(configHash = 0, used = 2, lastSpokeAt = at(9), consumed = 1)
        val planned = replanPresence(original, cfg, date, at(9, 30), false, SecureRandom())
        assertEquals(2, planned.used)
        assertEquals(5, planned.dailyTarget)
        assertTrue(planned.slots.size <= 3)
        assertTrue(planned.slots.all { it > at(9, 31) && it - at(9) >= 30 * 60_000L })
        val changed = cfg.copy(dailyMin = 1, dailyMax = 1)
        val exhausted = replanPresence(planned, changed, date, at(9, 30), false, SecureRandom())
        assertEquals(2, exhausted.used)
        assertEquals(1, exhausted.dailyTarget)
        assertTrue(exhausted.slots.isEmpty())
    }

    @Test fun `empty invalid plan is initialized once and non scheduling options do not redraw`() {
        val invalid = cfg.copy(activeStartMinutes = 1000, activeEndMinutes = 500)
        val initialized = replanPresence(PresenceRuntimeState(), invalid, date, at(0), false, SecureRandom())
        assertEquals(5, initialized.dailyTarget)
        assertTrue(initialized.slots.isEmpty())
        val cosmetic = invalid.copy(notificationWhitelist = setOf("com.example"), screenshotEnabled = true,
            mediaEnabled = true, moodEnabled = true)
        val noDraw = object : SecureRandom() { override fun nextInt(bound: Int): Int = error("unexpected redraw") }
        assertSame(initialized, replanPresence(initialized, cosmetic, date, at(1), false, noDraw))
    }

    @Test fun `forced wall clock replan preserves drawn target and used count`() {
        val original = state().copy(dailyTarget = 2, used = 1, screenshotUsed = 1, lastMediaKey = "song")
        val planned = replanPresence(original, cfg, date, at(8), true, SecureRandom())
        assertEquals(2, planned.dailyTarget)
        assertEquals(1, planned.used)
        assertEquals(1, planned.screenshotUsed)
        assertEquals("song", planned.lastMediaKey)
        assertTrue(planned.slots.size <= 1)
        assertTrue(planned.slots.all { it > at(8, 1) })
    }

    @Test fun `new day resets only daily counters and retains night and cooldown`() {
        val old = state().copy(day = date.minusDays(1).toString(), used = 5, screenshotUsed = 2,
            lastMediaKey = "song", lastSpokeAt = at(0) - 120_000, nightSleeping = true,
            nightSleepDay = date.minusDays(1).toString(), lastIdleSpokeDay = "older", moodStreak = 3)
        val planned = replanPresence(old, cfg, date, at(0), false, SecureRandom())
        assertEquals(0, planned.used)
        assertEquals(0, planned.screenshotUsed)
        assertEquals("", planned.lastMediaKey)
        assertEquals(old.lastSpokeAt, planned.lastSpokeAt)
        assertTrue(planned.nightSleeping)
        assertEquals(old.nightSleepDay, planned.nightSleepDay)
        assertEquals(old.lastIdleSpokeDay, planned.lastIdleSpokeDay)
        assertEquals(3, planned.moodStreak)
    }

    @Test fun `slot consumption refuses replaced plans and duplicate dispatch`() {
        val snapshot = state().copy(slots = listOf(at(10), at(12)))
        val consumed = snapshot.consumeSlot(snapshot, at(10))
        assertEquals(1, consumed.consumed)
        assertSame(consumed, consumed.consumeSlot(snapshot, at(10)))
        val newTime = snapshot.copy(slots = listOf(at(11), at(13)))
        assertSame(newTime, newTime.consumeSlot(snapshot, at(10)))
        val newHash = snapshot.copy(configHash = snapshot.configHash + 1)
        assertSame(newHash, newHash.consumeSlot(snapshot, at(10)))
        val newDay = snapshot.copy(day = date.plusDays(1).toString())
        assertSame(newDay, newDay.consumeSlot(snapshot, at(10)))
    }

    @Test fun `night alarms advance to the later characters threshold and stop with no pending slots`() {
        val early = cfg.copy(nightIdleAfter22Minutes = 10)
        val late = cfg.copy(nightIdleAfter22Minutes = 20)
        assertEquals(at(22, 10), nextNightCheckAt(listOf(early, late), PresenceScreenState.Screen.OFF, at(22), at(22), at(22)))
        assertEquals(at(22, 20), nextNightCheckAt(listOf(late), PresenceScreenState.Screen.OFF, at(22), at(22), at(22, 10)))
        assertNull(nextNightCheckAt(emptyList(), PresenceScreenState.Screen.OFF, at(22), at(22), at(22)))
        assertNull(nextNightCheckAt(listOf(early), PresenceScreenState.Screen.IN_USE, at(22), at(22), at(22)))
    }

    @Test fun `night sleep cannot clear during the same evening`() {
        assertTrue(nextNightSleeping(true, PresenceScreenState.Screen.IN_USE, at(23, 30), at(22), true,
            10 * 60_000L, at(23), 5 * 60_000L, allowWake = false))
        assertFalse(nextNightSleeping(true, PresenceScreenState.Screen.IN_USE, at(23, 30), at(22), false,
            10 * 60_000L, at(23), 5 * 60_000L, allowWake = true))
    }
}
