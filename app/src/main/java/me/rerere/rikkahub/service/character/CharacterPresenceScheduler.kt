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
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.TimeUnit

internal fun scheduleHash(cfg: PresenceConfig) = listOf(cfg.dailyMin, cfg.dailyMax, cfg.minGapMinutes,
    cfg.activeStartMinutes, cfg.activeEndMinutes, cfg.quietStartMinutes, cfg.quietEndMinutes).hashCode()

internal fun drawTarget(cfg: PresenceConfig, random: SecureRandom): Int {
    val min = cfg.dailyMin.coerceIn(1, 5)
    return min + random.nextInt(cfg.dailyMax.coerceIn(min, 5) - min + 1)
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

/** Only wall-clock minutes in the requested local day; insufficient space means fewer slots. */
internal fun generateSlots(cfg: PresenceConfig, day: LocalDate, target: Int, random: SecureRandom): List<Long> {
    val start = cfg.activeStartMinutes.coerceIn(0, 1439)
    val end = cfg.activeEndMinutes.coerceIn(0, 1439)
    if (start >= end || target <= 0) return emptyList()
    val zone = ZoneId.systemDefault()
    val candidates = (start until end).filterNot { isQuiet(cfg, it) }.map {
        day.atStartOfDay().plusMinutes(it.toLong()).atZone(zone).toInstant().toEpochMilli()
    }.distinct().toMutableList()
    // Fisher-Yates with fresh SecureRandom, never a fixed seed or deterministic fallback.
    for (i in candidates.lastIndex downTo 1) {
        val j = random.nextInt(i + 1)
        val value = candidates[i]; candidates[i] = candidates[j]; candidates[j] = value
    }
    val gap = cfg.minGapMinutes.coerceIn(0, 1439) * 60_000L
    val result = mutableListOf<Long>()
    for (time in candidates) {
        if (result.all { kotlin.math.abs(time - it) >= gap }) result += time
        if (result.size >= target.coerceIn(1, 5)) break
    }
    return result.sorted()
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
    val slots = generateSlots(cfg, date, target, random)
        .filter { it > now + 60_000 }
        .filter { latest.lastSpokeAt <= 0 || it - latest.lastSpokeAt >= cfg.minGapMinutes.coerceIn(0, 1439) * 60_000L }
        .take((target - used).coerceAtLeast(0))
    return latest.copy(
        day = date.toString(), configHash = hash, dailyTarget = target, slots = slots,
        consumed = 0, used = used, screenshotUsed = if (dayChanged) 0 else latest.screenshotUsed,
        lastMediaKey = if (dayChanged) "" else latest.lastMediaKey,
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
                    val minute = (enabled.minOf { it.presence.activeStartMinutes.coerceIn(0, 1439) } - 5).coerceIn(1, 1439)
                    val rollover = LocalDate.now().plusDays(1).atStartOfDay().plusMinutes(minute.toLong())
                        .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                    setAlarm(context, rollover, alarmIntent(context, true))
                }
                val pending = enabled.map { it to PresenceRuntimeStore.load(context, it.id) }.filter { (_, state) ->
                    !state.nightSleeping && state.used < state.dailyTarget && state.consumed < state.slots.size
                }
                val minAt = pending.minOfOrNull { (_, state) -> state.slots[state.consumed] }
                if (minAt == null) {
                    alarms.cancel(alarmIntent(context))
                    alarms.cancel(nightIntent(context))
                    listOf(DISPATCH, "character_presence_signal", "character_presence_night").forEach(wm::cancelUniqueWork)
                    prefs.edit().remove("fallback_at").apply()
                } else {
                    setAlarm(context, minAt, alarmIntent(context))
                    val now = System.currentTimeMillis()
                    val nightStart = LocalDate.now().atTime(22, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                    val nightAt = nextNightCheckAt(
                        pending.map { it.first.presence }, PresenceScreenState.current(context),
                        PresenceScreenState.lastOffAt(context), nightStart, now,
                    )
                    if (nightAt == null) alarms.cancel(nightIntent(context))
                    else setAlarm(context, nightAt, nightIntent(context))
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
        for (char in settings.characters.filter { it.presence.enabled }) {
            PresenceRuntimeStore.update(context, char.id) { latest ->
                replanPresence(latest, char.presence, date, now, force, random)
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
