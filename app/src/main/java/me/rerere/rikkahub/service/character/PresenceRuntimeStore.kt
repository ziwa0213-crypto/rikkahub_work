package me.rerere.rikkahub.service.character

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import me.rerere.rikkahub.utils.JsonInstant
import java.time.Instant
import java.time.ZoneId
import kotlin.uuid.Uuid

@Serializable
data class PresenceRuntimeState(
    val day: String = "",
    val configHash: Int = 0,
    val dailyTarget: Int = 0,
    val slots: List<Long> = emptyList(),
    val consumed: Int = 0,
    val used: Int = 0,
    val screenshotUsed: Int = 0,
    val lastSpokeAt: Long = 0,
    val lastMediaKey: String = "",
    val lastIdleSpokeDay: String = "",
    val nightSleeping: Boolean = false,
    val nightSleepDay: String = "",
    val screenOnSince: Long = 0,
    val deferredSlotAt: Long = 0,
    val moodStreak: Int = 0,
)

data class PresenceClaim(val characterId: Uuid, val attemptId: String, val day: String, val configHash: Int)

internal fun PresenceRuntimeState.claim(
    id: Uuid,
    now: Long,
    minGapMs: Long,
    expectedConfigHash: Int? = null,
): Pair<PresenceRuntimeState, PresenceClaim?> {
    val today = Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault()).toLocalDate().toString()
    val tooSoon = lastSpokeAt > 0 && now - lastSpokeAt < minGapMs.coerceAtLeast(0)
    if (day != today || nightSleeping || dailyTarget <= 0 || used >= dailyTarget || tooSoon ||
        (expectedConfigHash != null && configHash != expectedConfigHash)) return this to null
    return copy(used = used + 1, lastSpokeAt = now) to PresenceClaim(id, Uuid.random().toString(), day, configHash)
}

internal fun PresenceRuntimeState.rollback(claim: PresenceClaim): PresenceRuntimeState =
    if (day == claim.day) copy(used = (used - 1).coerceAtLeast(0)) else this

/** The snapshot's slot must still belong to this plan, including after a configuration replan. */
internal fun PresenceRuntimeState.consumeSlot(snapshot: PresenceRuntimeState, slotAt: Long): PresenceRuntimeState =
    if (day != snapshot.day || configHash != snapshot.configHash || consumed != snapshot.consumed ||
        slots.getOrNull(consumed) != slotAt) this else copy(
        consumed = consumed + 1,
        deferredSlotAt = if (deferredSlotAt == slotAt) 0 else deferredSlotAt,
    )

/** Defer only the still-current slot; a concurrent replan makes this a no-op. */
internal fun PresenceRuntimeState.deferSlot(snapshot: PresenceRuntimeState, slotAt: Long): PresenceRuntimeState =
    if (day != snapshot.day || configHash != snapshot.configHash || consumed != snapshot.consumed ||
        slots.getOrNull(consumed) != slotAt) this else copy(deferredSlotAt = slotAt)

/** Screen deferral and consumption share the same atomic snapshot validation. */
internal fun PresenceRuntimeState.advanceSlot(
    snapshot: PresenceRuntimeState,
    slotAt: Long,
    screen: PresenceScreenState.Screen,
    screenOnSince: Long,
    now: Long,
): PresenceRuntimeState {
    if (nightSleeping || used >= dailyTarget || now < slotAt) return this
    if (screen != PresenceScreenState.Screen.IN_USE) return deferSlot(snapshot, slotAt)
    val checkAt = nextPlannedSlotAt(this, screen, screenOnSince, now) ?: return this
    if (now < checkAt) return this
    return consumeSlot(snapshot, slotAt)
}

object PresenceRuntimeStore {
    private val revision = MutableStateFlow(0L)
    val changes = revision.asStateFlow()
    private fun prefs(context: Context) = context.getSharedPreferences("presence_runs", Context.MODE_PRIVATE)

    @Synchronized fun load(context: Context, id: Uuid): PresenceRuntimeState =
        prefs(context).getString(id.toString(), null)?.let {
            JsonInstant.decodeFromString<PresenceRuntimeState>(it)
        } ?: PresenceRuntimeState()

    @Synchronized fun update(context: Context, id: Uuid, block: (PresenceRuntimeState) -> PresenceRuntimeState): PresenceRuntimeState {
        val previous = load(context, id)
        val next = block(previous)
        if (next == previous) return previous
        // Claim + cooldown must be durable before generation starts. A failed write stops the attempt.
        check(prefs(context).edit().putString(id.toString(), JsonInstant.encodeToString(next)).commit())
        revision.value++
        return next
    }

    @Synchronized fun clear(context: Context, id: Uuid) {
        check(prefs(context).edit().remove(id.toString()).commit())
        revision.value++
    }

    @Synchronized fun clearAll(context: Context) {
        check(prefs(context).edit().clear().commit())
        revision.value++
    }

    fun tryClaim(context: Context, id: Uuid, now: Long, minGapMs: Long, expectedConfigHash: Int? = null): PresenceClaim? {
        var claim: PresenceClaim? = null
        update(context, id) { latest ->
            val (next, accepted) = latest.claim(id, now, minGapMs, expectedConfigHash)
            claim = accepted
            next
        }
        return claim
    }

    fun rollbackClaim(context: Context, claim: PresenceClaim) {
        update(context, claim.characterId) { it.rollback(claim) }
    }
}
