package me.rerere.rikkahub.service.shizuku

import kotlinx.coroutines.*
import java.io.ByteArrayOutputStream
import java.io.InputStream

internal data class ShizukuOutput(val exitCode: Int, val bytes: ByteArray, val truncated: Boolean, val stderr: String = "", val stderrTruncated: Boolean = false) {
    val isCompleteSuccess: Boolean get() = exitCode == 0 && !truncated && !stderrTruncated
}

/** Drain both pipes after reaching the limit. Destroy before joining cancelled readers. */
internal suspend fun runShizukuProcess(
    process: Process,
    timeoutMs: Long,
    maxBytes: Int = 4 * 1024 * 1024,
    input: InputStream? = null,
    maxInputBytes: Long = 128L * 1024 * 1024,
    isAlive: () -> Boolean = { process.isAlive },
): ShizukuOutput? = withContext(Dispatchers.IO) {
    try {
        withTimeoutOrNull(timeoutMs.coerceIn(1, 240_000)) {
            coroutineScope {
                val stdout = async { runInterruptible { process.inputStream.boundedOutput(maxBytes) } }
                val stderr = async { runInterruptible { process.errorStream.boundedOutput(64 * 1024) } }
                val writer = async { runInterruptible {
                    process.outputStream.use { output -> input?.use { source ->
                        val buffer = ByteArray(8192)
                        var total = 0L
                        while (true) {
                            val size = source.read(buffer)
                            if (size < 0) break
                            total += size
                            require(total <= maxInputBytes) { "Input exceeds transfer limit." }
                            output.write(buffer, 0, size)
                        }
                    } }
                } }
                try {
                    while (isAlive()) delay(25)
                    writer.await()
                    val (bytes, truncated) = stdout.await()
                    val (errors, errorsTruncated) = stderr.await()
                    ShizukuOutput(process.exitValue(), bytes, truncated, errors.decodeToString(), errorsTruncated)
                } finally {
                    runCatching { process.destroy() }
                    runCatching { process.inputStream.close() }
                    runCatching { process.errorStream.close() }
                    runCatching { process.outputStream.close() }
                    runCatching { input?.close() }
                    stdout.cancel(); stderr.cancel(); writer.cancel()
                }
            }
        }
    } finally {
        runCatching { process.destroy() }
        runCatching { input?.close() }
    }
}

private fun InputStream.boundedOutput(limit: Int): Pair<ByteArray, Boolean> {
    val output = ByteArrayOutputStream()
    val buffer = ByteArray(8192)
    var truncated = false
    while (true) {
        val size = read(buffer)
        if (size < 0) break
        val keep = minOf(size, (limit - output.size()).coerceAtLeast(0))
        if (keep < size) truncated = true
        output.write(buffer, 0, keep)
    }
    return output.toByteArray() to truncated
}
