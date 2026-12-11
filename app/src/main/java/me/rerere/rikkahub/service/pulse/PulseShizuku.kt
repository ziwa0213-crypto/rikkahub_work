package me.rerere.rikkahub.service.pulse

import android.content.Context
import android.os.PowerManager
import kotlinx.coroutines.CancellationException
import me.rerere.rikkahub.service.shizuku.ShizukuBridge

/** Keeps Pulse's once-per-process, foreground-only Doze reinforcement behind the common bridge. */
object PulseShizuku {
    enum class State { UNAVAILABLE, UNAUTHORIZED, READY }
    const val PERMISSION_CODE = ShizukuBridge.PERMISSION_CODE
    const val PLUS_PACKAGE = ShizukuBridge.PLUS_PACKAGE
    val revisions get() = ShizukuBridge.revisions
    private val commands = PulseShizukuCommands(
        ready = { ShizukuBridge.enabled("doze") },
        execute = { ShizukuBridge.execText(it) != null },
    )
    fun start() = ShizukuBridge.start()
    fun state() = State.valueOf(ShizukuBridge.state().name)
    fun managerInstalled(context: Context) = ShizukuBridge.managerInstalled(context)
    fun plusInstalled(context: Context) = ShizukuBridge.plusInstalled(context)
    fun requestPermission() = ShizukuBridge.requestPermission()
    suspend fun ensureDozeWhitelist(context: Context, enabled: () -> Boolean): Boolean = try {
        commands.ensureDozeWhitelist(context.packageName, enabled) {
            context.getSystemService(PowerManager::class.java)?.isIgnoringBatteryOptimizations(context.packageName) ==
                true
        }.also { ShizukuBridge.notifyChange() }
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        false
    }
}
