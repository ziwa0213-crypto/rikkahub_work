package me.rerere.rikkahub.service.character

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Process
import kotlinx.coroutines.CancellationException

object PresenceForegroundProbe {
    private var lastQueriedAt = 0L
    private var foregroundPackage: String? = null
    fun hasPermission(context: Context): Boolean = context.getSystemService(AppOpsManager::class.java)
        .checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName) ==
        AppOpsManager.MODE_ALLOWED

    @Synchronized fun current(context: Context): String? {
        if (!hasPermission(context)) {
            lastQueriedAt = 0
            foregroundPackage = null
            return null
        }
        return try {
            val now = System.currentTimeMillis()
            // Retain the last foreground event even when an app remains open for more than a minute.
            // A first lookup (or a clock change) establishes it from the last day of system events.
            if (now < lastQueriedAt) {
                lastQueriedAt = 0
                foregroundPackage = null
            }
            val from = if (lastQueriedAt > 0) lastQueriedAt - 1000 else now - 86_400_000
            val events = context.getSystemService(UsageStatsManager::class.java).queryEvents(from, now)
            val event = UsageEvents.Event()
            while (events.hasNextEvent()) {
                events.getNextEvent(event)
                if (event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND) foregroundPackage = event.packageName
            }
            lastQueriedAt = now
            foregroundPackage
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            null
        }
    }
}
