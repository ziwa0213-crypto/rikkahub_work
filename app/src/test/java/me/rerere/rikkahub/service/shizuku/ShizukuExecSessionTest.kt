package me.rerere.rikkahub.service.shizuku

import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayOutputStream
import java.net.Socket
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

class ShizukuExecSessionTest {
    @get:Rule val temporary = TemporaryFolder()
    private fun request(session: ShizukuExecSession, token: String = session.token, args: List<String>? = listOf("screencap", "-p")): ByteArray =
        Socket("127.0.0.1", session.port).use { socket ->
            socket.soTimeout = 5000
            val frame = ByteArrayOutputStream().apply {
                write("$token\n".toByteArray())
                args?.let { argv ->
                    write("${argv.size}\n".toByteArray())
                    argv.forEach { write(it.toByteArray()); write(0) }
                }
            }.toByteArray()
            socket.getOutputStream().apply {
                write(frame)
                flush()
            }
            socket.getInputStream().readBytes()
        }
    @Test(timeout = 10000) fun `authentication and live authorization protect binary transport`() {
        val authorized = AtomicBoolean(true)
        val calls = AtomicInteger()
        val binary = byteArrayOf(0, 1, 10, -1, 0, 5)
        val session = ShizukuExecSession.open(temporary.root, { authorized.get() && ShizukuCommandPolicy.capability(it) != null }, {
            calls.incrementAndGet(); ShizukuOutput(0, binary, false)
        })
        session.use {
            assertArrayEquals("0\n".toByteArray() + binary, request(it))
            // Authentication is rejected before argc/argv is read. Do not race the intentional
            // server close by continuing to write arguments after an invalid token.
            assertTrue(request(it, token = "wrong", args = null).decodeToString().startsWith("1\n"))
            assertTrue(request(it, args = listOf("sh", "-c", "id")).decodeToString().startsWith("1\n"))
            authorized.set(false)
            assertTrue(request(it).decodeToString().startsWith("1\n"))
            assertEquals(1, calls.get())
        }
        assertFalse(session.directory.exists())
    }
    @Test(timeout = 10000) fun `malformed argument count cannot execute and does not kill the endpoint`() {
        val calls = AtomicInteger()
        ShizukuExecSession.open(temporary.root, { true }, { calls.incrementAndGet(); ShizukuOutput(0, byteArrayOf(), false) }).use { session ->
            Socket("127.0.0.1", session.port).use { socket ->
                socket.soTimeout = 3000
                socket.getOutputStream().apply { write("${session.token}\n33\n".toByteArray()); flush() }
                assertTrue(socket.getInputStream().readBytes().decodeToString().startsWith("1\n"))
            }
            assertEquals(0, calls.get())
            assertArrayEquals("0\n".toByteArray(), request(session))
        }
    }
    @Test(timeout = 10000) fun `helper preserves argv boundaries binary output and exit code`() = runBlocking {
        var received = emptyList<String>()
        ShizukuExecSession.open(temporary.root, { true }, {
            received = it
            ShizukuOutput(7, byteArrayOf(0, 2, 10, -1), false, "diagnostic")
        }).use { session ->
            val helper = java.io.File(session.directory, "shizuku-exec")
            val process = ProcessBuilder(helper.absolutePath, "input", "text", "literal ' ; $ text").start()
            val result = requireNotNull(runShizukuProcess(process, 5000))
            assertEquals(listOf("input", "text", "literal ' ; $ text"), received)
            assertEquals(7, result.exitCode)
            assertArrayEquals(byteArrayOf(0, 2, 10, -1) + "diagnostic".toByteArray(), result.bytes)
        }
    }
    @Test(timeout = 10000) fun `truncation is failure and close cancels in-flight work`() = runBlocking {
        ShizukuExecSession.open(temporary.root, { true }, { ShizukuOutput(0, byteArrayOf(1), true) }).use { session ->
            assertTrue(request(session).decodeToString().startsWith("1\nshizuku-exec: output exceeded limit"))
        }
        val started = CompletableDeferred<Unit>()
        val ended = CompletableDeferred<Unit>()
        val session = ShizukuExecSession.open(temporary.root, { true }, {
            started.complete(Unit)
            try { awaitCancellation() } finally { ended.complete(Unit) }
        })
        val client = async(Dispatchers.IO) { runCatching { request(session) } }
        started.await()
        session.close()
        withTimeout(3000) { ended.await(); client.await() }
        assertFalse(session.directory.exists())
    }
}
