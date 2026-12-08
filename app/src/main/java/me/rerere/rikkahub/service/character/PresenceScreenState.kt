package me.rerere.rikkahub.service.character

import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.PowerManager
import androidx.core.content.ContextCompat
import me.rerere.rikkahub.data.model.PresenceConfig

object PresenceScreenState {
    enum class Screen { IN_USE, LOCKED, OFF }

    @Volatile var onChanged: (() -> Unit)? = null
    private var registered = false
    fun current(context: Context): Screen = when {
        !context.getSystemService(PowerManager::class.java).isInteractive -> Screen.OFF
        context.getSystemService(KeyguardManager::class.java).isKeyguardLocked -> Screen.LOCKED
        else -> Screen.IN_USE
    }
    private fun prefs(context: Context) = context.getSharedPreferences("presence_screen", Context.MODE_PRIVATE)
    fun screenOnSince(context: Context): Long = if (current(context) ==
        Screen.IN_USE) {
        prefs(context).getLong("on_since", 0)
    } else {
        0
    }
    fun lastOffAt(context: Context): Long = prefs(context).getLong("off_at", 0)

    @Synchronized fun ensureRegistered(context: Context) {
        if (registered) return
        val app = context.applicationContext
        // A stopped process cannot prove continuous unlocked time; start conservatively again.
        prefs(app).edit().putLong("on_since", 0).apply()
        refresh(app)
        ContextCompat.registerReceiver(app, object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                refresh(context, intent.action == Intent.ACTION_SCREEN_OFF)
                onChanged?.invoke()
            }
        }, IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_USER_PRESENT)
        }, ContextCompat.RECEIVER_NOT_EXPORTED)
        registered = true
    }

    @Synchronized fun refresh(context: Context, justOff: Boolean = false) {
        val prefs = prefs(context)
        val now = System.currentTimeMillis()
        val screen = current(context)
        prefs.edit().apply {
            if (screen == Screen.IN_USE) {
                if (prefs.getLong("on_since", 0) <= 0) putLong("on_since", now)
            } else {
                putLong("on_since", 0)
            }
            if (justOff || (screen == Screen.OFF && prefs.getLong("off_at", 0) <= 0)) putLong("off_at", now)
        }.apply()
    }
}

internal fun nextNightSleeping(
    currentlySleeping: Boolean,
    screen: PresenceScreenState.Screen,
    now: Long,
    lastScreenOffAt: Long,
    afterNightStart: Boolean,
    nightIdleAfterMs: Long,
    screenOnSince: Long,
    morningAwakeMs: Long,
    allowWake: Boolean = true,
): Boolean = if (!currentlySleeping) {
    screen == PresenceScreenState.Screen.OFF && afterNightStart && lastScreenOffAt > 0 &&
        now - lastScreenOffAt >= nightIdleAfterMs
} else {
    !(allowWake && screen == PresenceScreenState.Screen.IN_USE && screenOnSince > 0 &&
        now - screenOnSince >= morningAwakeMs)
}

/** Called only with characters that still have a usable slot and quota today. */
internal fun nextNightCheckAt(
    configs: List<PresenceConfig>,
    screen: PresenceScreenState.Screen,
    offAt: Long,
    nightStart: Long,
    now: Long,
): Long? {
    if (screen != PresenceScreenState.Screen.OFF || offAt <= 0) return null
    return configs.minOfOrNull { cfg ->
        maxOf(nightStart, offAt + cfg.nightIdleAfter22Minutes.coerceIn(0, 1439) * 60_000L, now + 1000)
    }
}
