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
    private val cfg = PresenceConfig(enabled = true, dailyMin = 5, dailyMax = 5, maxGapMinutes = 30)
    private fun state() = PresenceRuntimeState(day = date.toString(), configHash = scheduleHash(cfg), dailyTarget = 5)

    @Test fun `claims share quota without the removed minimum cooldown`() {
        val id = Uuid.random()
        val first = state().claim(id, at(10), scheduleHash(cfg))
        assertNotNull(first.second)
        assertEquals(1, first.first.used)
        assertEquals(at(10), first.first.lastSpokeAt)
        assertEquals(2, first.first.claim(id, at(10)).first.used)
        val exhausted = first.first.copy(used = 5)
        assertNull(exhausted.claim(id, at(15)).second)
        // A separate character has a separate counter.
        assertNotNull(state().claim(Uuid.random(), at(10)).second)
    }

    @Test fun `failed claim rolls back only its own day and preserves cooldown`() {
        val (claimed, claim) = state().claim(Uuid.random(), at(23))
        val rolledBack = claimed.rollback(claim!!)
        assertEquals(0, rolledBack.used)
        assertEquals(at(23), rolledBack.lastSpokeAt)
        assertNotNull(rolledBack.claim(claim.characterId, at(23, 1)).second)
        val tomorrow = claimed.copy(day = date.plusDays(1).toString(), used = 2)
        assertSame(tomorrow, tomorrow.rollback(claim))
    }

    @Test fun `claims reject stale date stale configuration and sleeping state`() {
        val latest = state()
        assertNull(latest.copy(day = date.minusDays(1).toString()).claim(Uuid.random(), at(10)).second)
        assertNull(latest.claim(Uuid.random(), at(10), latest.configHash + 1).second)
        assertNull(latest.copy(nightSleeping = true).claim(Uuid.random(), at(10)).second)
        assertNull(latest.copy(dailyTarget = 0).claim(Uuid.random(), at(10)).second)
    }

    @Test fun `crash serialization retains quota and cooldown before generation`() {
        val (claimed, _) = state().claim(Uuid.random(), at(10))
        val restored = JsonInstant.decodeFromString<PresenceRuntimeState>(JsonInstant.encodeToString(claimed))
        assertEquals(claimed, restored)
        assertNull(restored.copy(used = restored.dailyTarget).claim(Uuid.random(), at(10, 1)).second)
    }

    @Test fun `configuration replan subtracts the already claimed quota`() {
        val original = state().copy(configHash = 0, used = 2, lastSpokeAt = at(9), consumed = 1)
        val planned = replanPresence(original, cfg, date, at(9, 30), false, SecureRandom())
        assertEquals(2, planned.used)
        assertEquals(5, planned.dailyTarget)
        assertTrue(planned.slots.size <= 3)
        assertTrue(planned.slots.all { it > at(9, 31) })
        val changed = cfg.copy(dailyMin = 1, dailyMax = 1)
        val exhausted = replanPresence(planned, changed, date, at(9, 30), false, SecureRandom())
        assertEquals(2, exhausted.used)
        assertEquals(1, exhausted.dailyTarget)
        assertTrue(exhausted.slots.isEmpty())
    }

    @Test fun `zero count plan is initialized once and non scheduling options do not redraw`() {
        val invalid = cfg.copy(dailyMin = 0, dailyMax = 0, activeStartMinutes = 1000, activeEndMinutes = 500)
        val initialized = replanPresence(PresenceRuntimeState(), invalid, date, at(0), false, SecureRandom())
        assertEquals(0, initialized.dailyTarget)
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

    @Test fun `ordinary screen rescheduling preserves a deferred slot without redrawing`() {
        val slot = at(10)
        val original = state().copy(slots = listOf(slot, at(14)), deferredSlotAt = slot)
        val noDraw = object : SecureRandom() { override fun nextInt(bound: Int): Int = error("unexpected redraw") }
        val planned = replanPresence(original, cfg, date, at(10), false, noDraw)
        assertSame(original, planned)
        assertEquals(slot, planned.deferredSlotAt)
        assertEquals(slot, planned.slots.first())
        assertEquals(0, planned.consumed)
        assertEquals(original.used, planned.used)
    }

    @Test fun `new day resets only daily counters and retains night and cooldown`() {
        val old = state().copy(day = date.minusDays(1).toString(), used = 5, screenshotUsed = 2,
            lastMediaKey = "song", lastSpokeAt = at(0) - 120_000, nightSleeping = true,
            nightSleepDay = date.minusDays(1).toString(), lastIdleSpokeDay = "older", moodStreak = 3,
            deferredSlotAt = at(22))
        val planned = replanPresence(old, cfg, date, at(0), false, SecureRandom())
        assertEquals(0, planned.used)
        assertEquals(0, planned.screenshotUsed)
        assertEquals("", planned.lastMediaKey)
        assertEquals(old.lastSpokeAt, planned.lastSpokeAt)
        assertTrue(planned.nightSleeping)
        assertEquals(old.nightSleepDay, planned.nightSleepDay)
        assertEquals(old.lastIdleSpokeDay, planned.lastIdleSpokeDay)
        assertEquals(3, planned.moodStreak)
        assertEquals(0, planned.deferredSlotAt)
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

    @Test fun `screen-off deferral preserves the slot until five unlocked minutes`() {
        val slot = at(10)
        val snapshot = state().copy(slots = listOf(slot, at(14)))
        val deferred = snapshot.deferSlot(snapshot, slot)
        assertEquals(0, deferred.consumed)
        assertEquals(slot, deferred.deferredSlotAt)
        assertNull(nextPlannedSlotAt(deferred, PresenceScreenState.Screen.OFF, 0, at(11)))
        assertNull(nextPlannedSlotAt(deferred, PresenceScreenState.Screen.LOCKED, at(11), at(11)))
        assertEquals(at(11, 5), nextPlannedSlotAt(deferred, PresenceScreenState.Screen.IN_USE, at(11), at(11)))
        assertEquals(slot, nextPlannedSlotAt(deferred, PresenceScreenState.Screen.IN_USE, at(9), at(11)))

        val consumed = deferred.consumeSlot(deferred, slot)
        assertEquals(1, consumed.consumed)
        assertEquals(0, consumed.deferredSlotAt)
    }

    @Test fun `deferral cannot attach to a slot replaced by a concurrent replan`() {
        val snapshot = state().copy(slots = listOf(at(10)))
        val replacement = snapshot.copy(configHash = snapshot.configHash + 1, slots = listOf(at(11)))
        assertSame(replacement, replacement.deferSlot(snapshot, at(10)))
    }

    @Test fun `scheduling hash ignores legacy active times and probability`() {
        assertEquals(scheduleHash(cfg), scheduleHash(cfg.copy(activeStartMinutes = 5, activeEndMinutes = 6)))
        assertNotEquals(scheduleHash(cfg), scheduleHash(cfg.copy(quietStartMinutes = 20)))
        assertEquals(scheduleHash(cfg), scheduleHash(cfg.copy(hitProbability = 99, screenshotProbability = 12)))
        assertEquals(scheduleHash(cfg), scheduleHash(cfg.copy(minGapMinutes = 10080)))
        assertNotEquals(scheduleHash(cfg), scheduleHash(cfg.copy(maxGapMinutes = 60)))
    }

    @Test fun `dispatch defers without consuming then consumes once after continuous unlocked time`() {
        val snapshot = state().copy(slots = listOf(at(10), at(14)))
        val deferred = snapshot.advanceSlot(snapshot, at(10), PresenceScreenState.Screen.OFF, 0, at(10))
        assertEquals(0, deferred.consumed)
        assertEquals(0, deferred.used)
        assertEquals(at(10), deferred.deferredSlotAt)
        assertSame(deferred, deferred.advanceSlot(deferred, at(10), PresenceScreenState.Screen.IN_USE,
            at(11), at(11, 4)))
        val consumed = deferred.advanceSlot(deferred, at(10), PresenceScreenState.Screen.IN_USE,
            at(11), at(11, 5))
        assertEquals(1, consumed.consumed)
        assertEquals(0, consumed.used)
        assertEquals(0L, consumed.deferredSlotAt)
        assertSame(consumed, consumed.advanceSlot(deferred, at(10), PresenceScreenState.Screen.IN_USE,
            at(11), at(11, 5)))
    }

    @Test fun `relocking restarts the deferred wait and missing screen timing never consumes`() {
        val state = state().copy(slots = listOf(at(10)), deferredSlotAt = at(10))
        assertSame(state, state.advanceSlot(state, at(10), PresenceScreenState.Screen.IN_USE, 0, at(11, 5)))
        assertNull(nextPlannedSlotAt(state, PresenceScreenState.Screen.IN_USE, 0, at(11, 5)))
        val relocked = state.advanceSlot(state, at(10), PresenceScreenState.Screen.LOCKED, 0, at(11, 4))
        assertEquals(0, relocked.consumed)
        assertEquals(at(12, 5), nextPlannedSlotAt(relocked, PresenceScreenState.Screen.IN_USE, at(12), at(12)))
        assertSame(relocked, relocked.advanceSlot(relocked, at(10), PresenceScreenState.Screen.IN_USE,
            at(12), at(12, 4)))
    }

    @Test fun `dispatch leaves sleeping exhausted and concurrently replaced plans untouched`() {
        val snapshot = state().copy(slots = listOf(at(10)))
        for (latest in listOf(snapshot.copy(nightSleeping = true), snapshot.copy(used = 5),
            snapshot.copy(configHash = snapshot.configHash + 1), snapshot.copy(slots = listOf(at(11))))) {
            assertSame(latest, latest.advanceSlot(snapshot, at(10), PresenceScreenState.Screen.IN_USE, at(9), at(12)))
        }
    }

    @Test fun `zero and full probability never spend quota before atomic claim`() {
        val state = state().copy(slots = listOf(at(10)))
        val consumed = state.advanceSlot(state, at(10), PresenceScreenState.Screen.IN_USE, at(9), at(10))
        assertEquals(1, consumed.consumed)
        assertEquals(0, consumed.used)
        val noDraw = object : SecureRandom() { override fun nextInt(bound: Int): Int = error("endpoint rolled dice") }
        assertFalse(shouldTriggerSlot(noDraw, 0))
        assertTrue(shouldTriggerSlot(noDraw, 100))
        val claimed = consumed.claim(Uuid.random(), at(10)).first
        assertEquals(1, claimed.used)
        assertEquals(at(10), claimed.lastSpokeAt)
    }

    @Test fun `configuration and wall clock changes replace deferrals and preserve already used quota`() {
        val old = state().copy(slots = listOf(at(10)), deferredSlotAt = at(10), used = 2)
        val forced = replanPresence(old, cfg, date, at(11), true, SecureRandom())
        assertEquals(0L, forced.deferredSlotAt)
        assertEquals(2, forced.used)
        assertEquals(5, forced.dailyTarget)
        assertTrue(forced.slots.all { it > at(11, 1) })
        val zero = replanPresence(old, cfg.copy(dailyMin = 0, dailyMax = 0), date, at(11), false, SecureRandom())
        assertEquals(0L, zero.deferredSlotAt)
        assertEquals(2, zero.used)
        assertEquals(0, zero.dailyTarget)
        assertTrue(zero.slots.isEmpty())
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

    @Test fun `morning wake waits until quiet end even with continuous evening use`() {
        val config = cfg.copy(quietEndMinutes = 8 * 60, morningAwakeMinutes = 5)
        assertTrue(morningBoundaryAt(config, at(23)) > at(23))
        assertEquals(at(8), morningBoundaryAt(config, at(2)))
        assertEquals(at(8), nextMorningCheckAt(config, at(2), at(2, 10)))
        assertEquals(at(9, 5), nextMorningCheckAt(config, at(9), at(9)))
    }

    @Test fun `sleeping screen-off checks stop after the morning boundary`() {
        val config = cfg.copy(quietEndMinutes = 8 * 60)
        assertEquals(at(8), sleepingCheckAt(config, PresenceScreenState.Screen.OFF, 0, at(7)))
        for (screen in listOf(PresenceScreenState.Screen.OFF, PresenceScreenState.Screen.LOCKED)) {
            assertNull(sleepingCheckAt(config, screen, 0, at(8)))
            assertNull(sleepingCheckAt(config, screen, 0, at(12)))
        }
        assertEquals(at(12, 5), sleepingCheckAt(config, PresenceScreenState.Screen.IN_USE, at(12), at(12)))
        assertEquals(at(10), morningBoundaryAt(config.copy(quietEndMinutes = 10 * 60), at(9)))
    }

    @Test fun `quiet boundary spans midnight and recommended interval uses the daily maximum`() {
        val config = cfg.copy(quietStartMinutes = 23 * 60, quietEndMinutes = 8 * 60)
        assertEquals(at(23), quietStartAt(config, at(23, 30)))
        assertEquals(at(23) - 86_400_000, quietStartAt(config, at(2)))
        assertNull(quietStartAt(config.copy(quietStartMinutes = 480), at(9)))
        for ((count, expected) in listOf(0 to 1440, 2 to 720, 3 to 480, 5 to 288, 10 to 144, 1000 to 1)) {
            assertEquals(expected, recommendedMaxGapMinutes(config.copy(dailyMax = count)))
        }
    }
}
