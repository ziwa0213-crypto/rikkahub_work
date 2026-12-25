package me.rerere.rikkahub.data.st.runtime

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import java.util.zip.ZipInputStream

/** Downloads the large Tavern runtime outside the APK and installs it atomically. */
internal object TavernRuntimeAssets : KoinComponent {
    const val ZIP_URL = "https://raw.githubusercontent.com/ziwa0213-crypto/rikkahub_work/3a66bc454d2cc83e9558004ef9ed2d8da4697207/st-runtime.zip"
    const val ZIP_SHA256 = "fc0a43d12b083f13c87da0967678111f37e14f98aac3fc5a4de306c22195ed20"
    const val ZIP_SIZE = 5_603_751L

    sealed interface State {
        data object Idle : State
        data class Downloading(val progress: Int?) : State
        data object Installed : State
        data class Failed(val message: String) : State
    }

    private val client: OkHttpClient by inject()
    private val mutex = Mutex()
    private val mutableState = MutableStateFlow<State>(State.Idle)
    val state: StateFlow<State> = mutableState

    fun runtimeDir(context: Context): File = File(context.applicationContext.filesDir, "st-runtime")

    fun isInstalled(context: Context): Boolean {
        val dir = runtimeDir(context)
        return File(dir, "index.html").isFile &&
            File(dir, ".asset-sha256").runCatching { readText().trim() == ZIP_SHA256 }.getOrDefault(false)
    }

    fun fileFor(context: Context, assetPath: String): File? {
        if (!assetPath.startsWith("st-runtime/") || !TavernResourceRoute.safePath(assetPath)) return null
        val root = runtimeDir(context).canonicalFile
        val file = File(context.applicationContext.filesDir, assetPath).canonicalFile
        val prefix = root.path + File.separator
        return file.takeIf { it.path.startsWith(prefix) && it.isFile }
    }

    suspend fun ensure(context: Context) {
        mutex.withLock {
            val app = context.applicationContext
            if (isInstalled(app)) {
                mutableState.value = State.Installed
                return@withLock
            }
            val temp = File(app.cacheDir, "st-runtime.zip.tmp")
            mutableState.value = State.Downloading(null)
            try {
                withContext(Dispatchers.IO) {
                    download(temp)
                    install(temp, app)
                }
                mutableState.value = State.Installed
            } catch (e: CancellationException) {
                temp.delete()
                mutableState.value = State.Idle
                throw e
            } catch (e: Exception) {
                temp.delete()
                mutableState.value = State.Failed(e.message ?: "runtime asset download failed")
                throw e
            } finally {
                temp.delete()
            }
        }
    }

    suspend fun retry(context: Context) = ensure(context)

    private fun download(temp: File) {
        temp.parentFile?.mkdirs()
        val request = Request.Builder().url(ZIP_URL).get().build()
        client.newBuilder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .build()
            .newCall(request)
            .execute()
            .use { response ->
                check(response.isSuccessful) { "HTTP ${response.code}" }
                val body = response.body ?: error("empty runtime asset response")
                val total = body.contentLength().takeIf { it > 0 } ?: ZIP_SIZE
                var downloaded = 0L
                body.byteStream().use { input ->
                    temp.outputStream().buffered().use { output ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            val count = input.read(buffer)
                            if (count < 0) break
                            output.write(buffer, 0, count)
                            downloaded += count
                            val progress = ((downloaded * 100L) / total).toInt().coerceIn(0, 100)
                            mutableState.value = State.Downloading(progress)
                        }
                    }
                }
                check(downloaded == ZIP_SIZE) { "runtime asset size mismatch: $downloaded" }
            }
    }

    private fun install(zip: File, context: Context) {
        val digest = MessageDigest.getInstance("SHA-256")
        zip.inputStream().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                digest.update(buffer, 0, count)
            }
        }
        check(digest.digest().toHexString() == ZIP_SHA256) { "runtime asset SHA-256 mismatch" }

        val target = runtimeDir(context)
        val partial = File(context.filesDir, "st-runtime.partial")
        partial.deleteRecursively()
        check(partial.mkdirs())
        val root = partial.canonicalFile
        val rootPrefix = root.path + File.separator
        try {
            ZipInputStream(zip.inputStream().buffered()).use { input ->
                while (true) {
                    val entry = input.nextEntry ?: break
                    val normalized = entry.name.replace('\\', '/')
                    val parts = normalized.split('/')
                    check(parts.firstOrNull() == "st-runtime") { "unexpected runtime archive root" }
                    val relative = parts.drop(1).filter { it.isNotEmpty() }
                    check(relative.none { it == "." || it == ".." }) { "unsafe runtime archive path" }
                    if (relative.isEmpty()) {
                        input.closeEntry()
                        continue
                    }
                    val destination = File(partial, relative.joinToString(File.separator)).canonicalFile
                    check(destination.path.startsWith(rootPrefix)) { "unsafe runtime archive path" }
                    if (entry.isDirectory) {
                        check(destination.mkdirs() || destination.isDirectory)
                    } else {
                        check(destination.parentFile?.mkdirs() != false)
                        destination.outputStream().buffered().use { output -> input.copyTo(output) }
                    }
                    input.closeEntry()
                }
            }
            check(File(partial, "index.html").isFile) { "runtime archive has no index.html" }
            target.deleteRecursively()
            check(partial.renameTo(target)) { "cannot install runtime assets" }
            File(target, ".asset-sha256").writeText(ZIP_SHA256)
        } catch (e: Throwable) {
            partial.deleteRecursively()
            throw e
        }
    }

    private fun ByteArray.toHexString(): String = joinToString("") { "%02x".format(it.toInt() and 0xff) }
}
