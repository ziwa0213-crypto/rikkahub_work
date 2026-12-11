package me.rerere.rikkahub.service.shizuku

import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Test
import java.io.ByteArrayInputStream
import java.util.concurrent.TimeUnit

class ShizukuProcessTest {
    @Test fun `fallback success rejects truncated stdout and stderr`() {
        val complete = ShizukuOutput(0, byteArrayOf(), false)
        assertTrue(complete.isCompleteSuccess)
        assertFalse(complete.copy(exitCode = 1).isCompleteSuccess)
        assertFalse(complete.copy(truncated = true).isCompleteSuccess)
        assertFalse(complete.copy(stderrTruncated = true).isCompleteSuccess)
    }
    @Test(timeout = 10000) fun `both pipes drain beyond output limits without blocking`() = runBlocking {
        val process = ProcessBuilder("sh", "-c", "head -c 262144 /dev/zero; head -c 262144 /dev/zero >&2; exit 7").start()
        val output = requireNotNull(runShizukuProcess(process, 5000, maxBytes = 1024))
        assertEquals(7, output.exitCode)
        assertEquals(1024, output.bytes.size)
        assertTrue(output.truncated)
        assertEquals(65536, output.stderr.length)
        assertTrue(output.stderrTruncated)
        assertFalse(process.isAlive)
    }
    @Test(timeout = 10000) fun `timeout destroys the process and returns unavailable`() = runBlocking {
        val process = ProcessBuilder("sleep", "10").start()
        assertNull(runShizukuProcess(process, 100))
        assertTrue(process.waitFor(2, TimeUnit.SECONDS))
    }
    @Test(timeout = 10000) fun `cancellation propagates and releases the process`() = runBlocking {
        val process = ProcessBuilder("sleep", "10").start()
        val started = CompletableDeferred<Unit>()
        val job = launch(Dispatchers.IO) {
            runShizukuProcess(process, 10000, isAlive = { started.complete(Unit); process.isAlive })
        }
        started.await()
        job.cancelAndJoin()
        assertTrue(job.isCancelled)
        assertTrue(process.waitFor(2, TimeUnit.SECONDS))
    }
    @Test(timeout = 10000) fun `input is transferred exactly and oversize input aborts`() = runBlocking {
        val bytes = "apk-binary\u0000test".toByteArray()
        val process = ProcessBuilder("cat").start()
        assertArrayEquals(bytes, runShizukuProcess(process, 5000, input = ByteArrayInputStream(bytes))?.bytes)
        val oversized = ProcessBuilder("cat").start()
        try {
            runShizukuProcess(oversized, 5000, input = ByteArrayInputStream(ByteArray(100)), maxInputBytes = 10)
            fail("Oversized input must fail")
        } catch (_: IllegalArgumentException) { }
        assertTrue(oversized.waitFor(2, TimeUnit.SECONDS))
    }
}
