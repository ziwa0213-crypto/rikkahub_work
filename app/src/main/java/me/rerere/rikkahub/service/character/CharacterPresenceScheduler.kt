package me.rerere.rikkahub.service.character

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import me.rerere.rikkahub.data.datastore.Settings
import me.rerere.rikkahub.data.datastore.SettingsStore
import me.rerere.rikkahub.data.model.PresenceConfig
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import java.security.SecureRandom
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.TimeUnit

internal fun scheduleHash(cfg: PresenceConfig) = listOf(
    cfg.dailyMin,
    cfg.dailyMax,
    cfg.maxGapMinutes,
    cfg.quietStartMinutes,
    cfg.quietEndMinutes,
).hashCode()

/** The night beginning at 22:00 can resume only after the following morning boundary. */
internal fun morningBoundaryAt(cfg: PresenceConfig, now: Long): Long {
    val zone = ZoneId.systemDefault()
    val local = Instant.ofEpochMilli(now).atZone(zone)
    val date = if (local.hour >= 22) local.toLocalDate().plusDays(1) else local.toLocalDate()
    return date.atStartOfDay().plusMinutes(cfg.quietEndMinutes.coerceIn(0, 1439).toLong())
        .atZone(zone).toInstant().toEpochMilli()
}

internal fun nextMorningCheckAt(cfg: PresenceConfig, since: Long, now: Long): Long =
    maxOf(since + cfg.morningAwakeMinutes.coerceIn(0, 1439) * 60_000L, morningBoundaryAt(cfg, now), now + 1_000)

internal fun sleepingCheckAt(cfg: PresenceConfig, screen: PresenceScreenState.Screen, since: Long, now: Long): Long? =
    if (screen == PresenceScreenState.Screen.IN_USE && since > 0) nextMorningCheckAt(cfg, since, now)
    else morningBoundaryAt(cfg, now).takeIf { it > now }

internal fun recommendedMaxGapMinutes(cfg: PresenceConfig): Int =
    (1440 / cfg.dailyMax.coerceIn(1, 1000)).coerceIn(1, 1440)

internal fun quietStartAt(cfg: PresenceConfig, now: Long): Long? {
    val start = cfg.quietStartMinutes.coerceIn(0, 1439)
    val end = cfg.quietEndMinutes.coerceIn(0, 1439)
    if (start == end) return null
    val zone = ZoneId.systemDefault()
    val current = Instant.ofEpochMilli(now).atZone(zone)
    val minute = current.hour * 60 + current.minute
    val date = if (start > end && minute < end) current.toLocalDate().minusDays(1) else current.toLocalDate()
    return date.atStartOfDay().plusMinutes(start.toLong()).atZone(zone).toInstant().toEpochMilli()
}

internal fun screenshotDailyLimit(cfg: PresenceConfig): Int = cfg.screenshotDailyMax.coerceIn(0, 1000)

internal fun drawTarget(cfg: PresenceConfig, random: SecureRandom): Int {
    val min = cfg.dailyMin.coerceIn(0, 1000)
    val max = cfg.dailyMax.coerceIn(min, 1000)
    return min + random.nextInt(max - min + 1)
}

internal fun isQuiet(cfg: PresenceConfig, minute: Int): Boolean {
    val start = cfg.quietStartMinutes.coerceIn(0, 1439)
    val end = cfg.quietEndMinutes.coerceIn(0, 1439)
    return when {
        start == end -> false
        start < end -> minute in start until end
        else -> minute >= start || minute < end
    }
}

/** Available instant ranges in a local calendar day, excluding the quiet interval. */
internal fun availableWindows(cfg: PresenceConfig, day: LocalDate): List<LongRange> {
    val zone = ZoneId.systemDefault()
    val dayStart = day.atStartOfDay(zone).toInstant().toEpochMilli()
    val dayEnd = day.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
    // Walk real minutes so skipped/repeated wall-clock hours follow the same isQuiet gate.
    return buildList {
        var windowStart: Long? = null
        var at = dayStart
        while (at < dayEnd) {
            val local = Instant.ofEpochMilli(at).atZone(zone)
            if (!isQuiet(cfg, local.hour * 60 + local.minute)) {
                if (windowStart == null) windowStart = at
            } else {
                windowStart?.let { add(it until at) }
                windowStart = null
            }
            at += 60_000L
        }
        windowStart?.let { add(it until dayEnd) }
    }
}

internal fun offsetToTime(windows: List<LongRange>, offset: Long): Long {
    var remaining = offset.coerceAtLeast(0)
    for (window in windows) {
        val length = window.last - window.first + 1
        if (remaining < length) return window.first + remaining
        remaining -= length
    }
    return windows.last().last
}

/** Draws [target] points across the whole local day, then applies the optional maximum gap. */
internal fun generateSlots(cfg: PresenceConfig, day: LocalDate, target: Int, random: SecureRandom): List<Long> {
    val count = target.coerceIn(0, 1000)
    if (count == 0) return emptyList()
    val zone = ZoneId.systemDefault()
    val dayStart = day.atStartOfDay(zone).toInstant().toEpochMilli()
    val dayEnd = day.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
    val total = dayEnd - dayStart
    if (total <= 0) return emptyList()
    val segment = total / count
    if (segment <= 0) return emptyList()
    val points = (0 until count).map { index ->
        val start = index * segment
        val width = if (index == count - 1) total - start else segment
        dayStart + start + random.nextInt(width.toInt()).toLong()
    }.sorted()
    val maxGap = cfg.maxGapMinutes.coerceIn(0, 1440) * 60_000L
    return buildList {
        points.forEach { point ->
            add(if (isEmpty() || maxGap <= 0) point else minOf(point, last() + maxGap))
        }
    }
}

internal fun shouldTriggerSlot(random: SecureRandom, probability: Int): Boolean = when (probability.coerceIn(0, 100)) {
    0 -> false
    100 -> true
    else -> random.nextInt(100) < probability.coerceIn(0, 100)
}

/** Returns the next check time; deferred slots wait for five continuous unlocked minutes. */
internal fun nextPlannedSlotAt(
    state: PresenceRuntimeState,
    screen: PresenceScreenState.Screen,
    screenOnSince: Long,
    now: Long,
): Long? {
    if (state.nightSleeping || state.used >= state.dailyTarget || state.consumed >= state.slots.size) return null
    if (state.deferredSlotAt > 0) {
        if (screen != PresenceScreenState.Screen.IN_USE) return null
        val awakeSince = screenOnSince.takeIf { it in 1..now } ?: return null
        return maxOf(state.deferredSlotAt, awakeSince + 5 * 60_000L)
    }
    return state.slots[state.consumed]
}

internal fun earliestAvailableMinute(cfg: PresenceConfig): Int {
    val start = cfg.quietStartMinutes.coerceIn(0, 1439)
    val end = cfg.quietEndMinutes.coerceIn(0, 1439)
    return when {
        start == end -> 0
        start < end -> if (start == 0) end else 0
        else -> end
    }
}

/** Idempotent by local day and the scheduling-only fingerprint; forcing never redraws today's quota. */
internal fun replanPresence(
    latest: PresenceRuntimeState,
    cfg: PresenceConfig,
    date: LocalDate,
    now: Long,
    force: Boolean,
    random: SecureRandom,
): PresenceRuntimeState {
    val dayChanged = latest.day != date.toString()
    val hash = scheduleHash(cfg)
    val changed = latest.configHash != hash
    if (!dayChanged && !changed && !force) return latest
    val target = if (dayChanged || changed) drawTarget(cfg, random) else latest.dailyTarget
    val used = if (dayChanged) 0 else latest.used
    val remaining = (target - used).coerceAtLeast(0)
    val slots = generateSlots(cfg, date, target, random)
        .filter { it > now + 60_000 }
        .take(remaining)
    return latest.copy(
        day = date.toString(), configHash = hash, dailyTarget = target, slots = slots,
        consumed = 0, used = used, screenshotUsed = if (dayChanged) 0 else latest.screenshotUsed,
        lastMediaKey = if (dayChanged) "" else latest.lastMediaKey,
        deferredSlotAt = 0,
    )
}

object CharacterPresenceScheduler : KoinComponent {
    private val settingsStore: SettingsStore by inject()
    private val mutex = Mutex()
    private val random = SecureRandom()
    private const val DISPATCH = "character_presence_dispatch"
    internal fun alarmIntent(context: Context, rollover: Boolean = false): PendingIntent = PendingIntent.getBroadcast(
        context, if (rollover) 4104 else 4102,
        Intent(context, CharacterPresenceAlarmReceiver::class.java).setPackage(context.packageName)
            .putExtra("kind", if (rollover) "rollover" else "slot"),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
    internal fun nightIntent(context: Context): PendingIntent = PendingIntent.getBroadcast(context, 4103,
        Intent(context, CharacterPresenceNightReceiver::class.java).setPackage(context.packageName),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    internal fun setAlarm(context: Context, at: Long, intent: PendingIntent) {
        val alarms = context.getSystemService(AlarmManager::class.java)
        val time = at.coerceAtLeast(System.currentTimeMillis() + 1000)
        try { alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time, intent) }
        catch (_: SecurityException) { alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time, intent) }
    }

    suspend fun scheduleNext(context: Context, forceReplan: Boolean = false) {
        withContext(Dispatchers.IO) {
            mutex.withLock {
                // Read inside the scheduling lock so an older queued call cannot restore stale settings.
                val settings = settingsStore.awaitLoaded()
                ensureToday(context, settings, forceReplan)
                val enabled = settings.characters.filter { it.presence.enabled }
                val alarms = context.getSystemService(AlarmManager::class.java)
                val wm = WorkManager.getInstance(context)
                val prefs = context.getSharedPreferences("presence_schedule", Context.MODE_PRIVATE)
                if (enabled.isEmpty()) {
                    alarms.cancel(alarmIntent(context, true))
                    wm.cancelUniqueWork("character_presence_reschedule")
                } else {
                    val minute = (enabled.minOf { earliestAvailableMinute(it.presence) } - 5).coerceIn(1, 1439)
                    val rollover = LocalDate.now().plusDays(1).atStartOfDay().plusMinutes(minute.toLong())
                        .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                    setAlarm(context, rollover, alarmIntent(context, true))
                }
                val now = System.currentTimeMillis()
                val screen = PresenceScreenState.current(context)
                val screenOnSince = PresenceScreenState.screenOnSince(context)
                val pending = enabled.map { it to PresenceRuntimeStore.load(context, it.id) }.filter { (_, state) ->
                    !state.nightSleeping && state.used < state.dailyTarget && state.consumed < state.slots.size
                }
                val minAt = pending.minOfOrNull { (_, state) ->
                    nextPlannedSlotAt(state, screen, screenOnSince, now) ?: Long.MAX_VALUE
                }?.takeIf { it != Long.MAX_VALUE }
                val nightStart = LocalDate.now().atTime(22, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                val nightAt = nextNightCheckAt(
                    pending.map { it.first.presence }, screen,
                    PresenceScreenState.lastOffAt(context), nightStart, now,
                )
                val sleeping = enabled.map { it to PresenceRuntimeStore.load(context, it.id) }
                    .filter { (_, state) -> state.nightSleeping }
                val wakeAt = sleeping.mapNotNull { (character, _) ->
                    sleepingCheckAt(character.presence, screen, screenOnSince, now)
                }.minOrNull()
                val effectiveNightAt = listOfNotNull(nightAt, wakeAt).minOrNull()
                if (effectiveNightAt == null) {
                    alarms.cancel(nightIntent(context))
                    wm.cancelUniqueWork("character_presence_night")
                } else {
                    setAlarm(context, effectiveNightAt, nightIntent(context))
                }
                if (minAt == null) {
                    alarms.cancel(alarmIntent(context))
                    listOf(DISPATCH, "character_presence_signal").forEach(wm::cancelUniqueWork)
                    prefs.edit().remove("fallback_at").apply()
                } else {
                    setAlarm(context, minAt, alarmIntent(context))
                    val fallbackAt = minAt + 120_000
                    if (prefs.getLong("fallback_at", -1) != fallbackAt) {
                        wm.enqueueUniqueWork(DISPATCH, ExistingWorkPolicy.REPLACE,
                            OneTimeWorkRequestBuilder<CharacterPresenceFallbackWorker>()
                                .setInitialDelay((fallbackAt - System.currentTimeMillis()).coerceAtLeast(0), TimeUnit.MILLISECONDS).build())
                        prefs.edit().putLong("fallback_at", fallbackAt).apply()
                    }
                }
            }
        }
    }

    /** Initializes runtime state without touching alarms or WorkManager from an event callback. */
    suspend fun ensureCurrentDay(context: Context) = withContext(Dispatchers.IO) {
        mutex.withLock { ensureToday(context, settingsStore.awaitLoaded(), false) }
    }

    private fun ensureToday(context: Context, settings: Settings, force: Boolean) {
        val date = LocalDate.now()
        val now = System.currentTimeMillis()
        for (char in settings.characters) {
            PresenceRuntimeStore.update(context, char.id) { latest ->
                if (char.presence.enabled) replanPresence(latest, char.presence, date, now, force, random)
                else if (latest.day != date.toString()) latest.copy(
                    day = date.toString(), dailyTarget = 0, slots = emptyList(), consumed = 0,
                    used = 0, screenshotUsed = 0, lastMediaKey = "", configHash = 0, deferredSlotAt = 0,
                ) else latest
            }
        }
    }

}

class CharacterPresenceAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val wm = WorkManager.getInstance(context)
        if (intent.getStringExtra("kind") == "rollover") wm.enqueueUniqueWork("character_presence_reschedule", ExistingWorkPolicy.KEEP,
            OneTimeWorkRequestBuilder<CharacterPresenceRescheduleWorker>().build())
        else wm.enqueueUniqueWork("character_presence_signal", ExistingWorkPolicy.KEEP,
            OneTimeWorkRequestBuilder<CharacterPresenceSignalWorker>().build())
    }
}
class CharacterPresenceNightReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        WorkManager.getInstance(context).enqueueUniqueWork("character_presence_night", ExistingWorkPolicy.KEEP,
            OneTimeWorkRequestBuilder<CharacterPresenceNightWorker>().build())
    }
}
class CharacterPresenceBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in setOf(Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED)) return
        val forceReplan = intent.action != Intent.ACTION_BOOT_COMPLETED
        // A time-change signal must survive a boot/rollover worker that is already running.
        WorkManager.getInstance(context).enqueueUniqueWork("character_presence_reschedule",
            if (forceReplan) ExistingWorkPolicy.APPEND_OR_REPLACE else ExistingWorkPolicy.KEEP,
            OneTimeWorkRequestBuilder<CharacterPresenceRescheduleWorker>()
                .setInputData(workDataOf("force_replan" to forceReplan)).build())
    }
}
class CharacterPresenceRescheduleWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params), KoinComponent {
    private val settingsStore: SettingsStore by inject()
    override suspend fun doWork(): Result {
        settingsStore.awaitLoaded()
        CharacterPresenceScheduler.scheduleNext(applicationContext, inputData.getBoolean("force_replan", false))
        return Result.success()
    }
}
class CharacterPresenceSignalWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params), KoinComponent {
    private val runtime: CharacterPresenceRuntime by inject()
    override suspend fun doWork(): Result { runtime.onDispatch(); return Result.success() }
}
class CharacterPresenceFallbackWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params), KoinComponent {
    private val runtime: CharacterPresenceRuntime by inject()
    override suspend fun doWork(): Result { runtime.onDispatch(); return Result.success() }
}
class CharacterPresenceNightWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params), KoinComponent {
    private val runtime: CharacterPresenceRuntime by inject()
    override suspend fun doWork(): Result { runtime.onNightCheck(); return Result.success() }
}
