package me.rerere.rikkahub.service.shizuku

import android.content.Context
import android.content.pm.PackageManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import me.rerere.rikkahub.data.datastore.SettingsStore
import rikka.shizuku.Shizuku
import java.io.InputStream
import java.util.concurrent.CopyOnWriteArraySet
import java.util.concurrent.atomic.AtomicBoolean

object ShizukuBridge {
    enum class State { UNAVAILABLE, UNAUTHORIZED, READY }
    const val PERMISSION_CODE = 4331
    const val PLUS_PACKAGE = "af.shizuku.plus.api"
    private const val MANAGER_PACKAGE = "moe.shizuku.privileged.api"

    @Volatile var settingsProvider: (() -> SettingsStore)? = null
    private val started = AtomicBoolean()
    private val listeners = CopyOnWriteArraySet<() -> Unit>()
    private val revision = MutableStateFlow(0L)
    val revisions = revision.asStateFlow()
    private fun changed() {
        revision.update { it + 1 }
        listeners.forEach { it() }
    }
    private val received = Shizuku.OnBinderReceivedListener { changed() }
    private val died = Shizuku.OnBinderDeadListener { changed() }
    private val permission = Shizuku.OnRequestPermissionResultListener { code, _ ->
        if (code ==
            PERMISSION_CODE) {
            changed()
        }
    }

    fun start() {
        if (!started.compareAndSet(false, true)) return
        try {
            Shizuku.addBinderDeadListener(died)
            Shizuku.addRequestPermissionResultListener(permission)
            Shizuku.addBinderReceivedListenerSticky(received)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            runCatching { Shizuku.removeBinderDeadListener(died) }
            runCatching { Shizuku.removeBinderReceivedListener(received) }
            runCatching { Shizuku.removeRequestPermissionResultListener(permission) }
            started.set(false)
        }
    }
    fun state(): State = try {
        if (!Shizuku.pingBinder()) {
            State.UNAVAILABLE
        } else if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
            State.READY
        } else {
            State.UNAUTHORIZED
        }
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        State.UNAVAILABLE
    }
    fun enabled(key: String): Boolean =
        key in settingsProvider?.invoke()?.settingsFlow?.value?.shizukuCapabilities.orEmpty() && state() == State.READY
    fun managerInstalled(context: Context) = installed(context, MANAGER_PACKAGE)
    fun plusInstalled(context: Context) = installed(context, PLUS_PACKAGE)
    private fun installed(context: Context, name: String) = try {
        context.packageManager.getPackageInfo(name, 0)
        true
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        false
    }
    fun requestPermission() {
        if (state() == State.UNAUTHORIZED) {
            try {
                Shizuku.requestPermission(PERMISSION_CODE)
            } catch (
                e: CancellationException
            ) {
                throw e
            } catch (_: Exception) { }
        }
    }
    fun addStateListener(listener: () -> Unit) {
        listeners += listener
    }
    fun removeStateListener(listener: () -> Unit) {
        listeners -= listener
    }
    fun notifyChange() = changed()

    suspend fun execText(command: List<String>, timeoutMs: Long = 10_000): String? =
        execute(command, timeoutMs, 4 * 1024 * 1024)?.takeIf { it.isCompleteSuccess }?.bytes?.decodeToString()
    suspend fun execBytes(command: List<String>, timeoutMs: Long = 10_000): ByteArray? =
        execute(command, timeoutMs, 32 * 1024 * 1024)?.takeIf { it.isCompleteSuccess }?.bytes
    internal suspend fun execute(
        command: List<String>,
        timeoutMs: Long = 10_000,
        limit: Int = 4 * 1024 * 1024
    ): ShizukuOutput? {
        val key = ShizukuCommandPolicy.capability(command) ?: return null
        if (!enabled(key)) return null
        return executeInternal(command, timeoutMs, limit)
    }
    private suspend fun executeInternal(
        command: List<String>,
        timeoutMs: Long,
        limit: Int,
        input: InputStream? = null
    ): ShizukuOutput? {
        return try {
            val process = Shizuku.newProcess(command.toTypedArray(), null, null)
            try {
                runShizukuProcess(process, timeoutMs, limit, input, isAlive = { process.alive() })
            } finally {
                runCatching { process.destroy() }
            }
        } catch (
            e: CancellationException
        ) {
            throw e
        } catch (
            e: Exception
        ) {
            ShizukuOutput(1, byteArrayOf(), false, e.message ?: e.javaClass.simpleName)
        } finally {
            runCatching { input?.close() }
        }
    }

    /** Transfer scripts accept only application-generated temporary names, never user shell text. */
    internal suspend fun uploadApk(input: InputStream, destination: String): Boolean = input.use {
        if (!enabled("install_apk") || !ShizukuCommandPolicy.temporaryPath(destination) ||
            !destination.endsWith(".apk")) {
            return false
        }
        executeInternal(listOf("sh", "-c", "cat > '$destination'"), 60_000, 1024, input)?.isCompleteSuccess == true
    }
    internal suspend fun downloadRecording(source: String): ByteArray? {
        if (!enabled("screen_record") || !ShizukuCommandPolicy.temporaryPath(source) ||
            !source.endsWith(".mp4")) {
            return null
        }
        return executeInternal(listOf("cat", source), 30_000, 128 * 1024 * 1024)
            ?.takeIf { it.isCompleteSuccess }?.bytes
    }
    internal suspend fun removeTemporary(path: String) {
        if (ShizukuCommandPolicy.temporaryPath(path) &&
            state() == State.READY) {
            executeInternal(listOf("rm", "-f", path), 10_000, 1024)
        }
    }
}
