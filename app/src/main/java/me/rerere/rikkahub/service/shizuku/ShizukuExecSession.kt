package me.rerere.rikkahub.service.shizuku

import kotlinx.coroutines.*
import java.io.ByteArrayOutputStream
import java.io.Closeable
import java.io.InputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.security.MessageDigest
import java.security.SecureRandom
import java.io.File
import java.util.UUID

/** A single foreground shell owns this endpoint. Nothing is installed in the shared rootfs. */
internal class ShizukuExecSession private constructor(
    val directory: File,
    private val server: ServerSocket,
    internal val token: String,
    private val scope: CoroutineScope,
    private val authorize: suspend (List<String>) -> Boolean,
    private val execute: suspend (List<String>) -> ShizukuOutput?,
) : Closeable {
    val guestPath = "/tmp/rikkahub/${directory.name}"
    internal val port: Int get() = server.localPort
    @Volatile private var client: Socket? = null

    private fun start() {
        File(directory, "shizuku-exec").apply {
            writeText(script(port, token))
            check(setExecutable(true, true)) { "Cannot prepare shizuku-exec" }
        }
        scope.launch {
            while (isActive) {
                val socket = try {
                    runInterruptible { server.accept() }
                } catch (e: CancellationException) { throw e }
                catch (_: Exception) { break }
                client = socket
                try {
                    socket.use {
                        it.soTimeout = 5_000
                        val argv = runInterruptible { readRequest(it.getInputStream()) }
                        val result = if (argv != null && authorize(argv)) execute(argv) else null
                        val code = if (result?.truncated == true || result?.stderrTruncated == true) 1
                            else result?.exitCode?.takeIf { n -> n in 0..255 } ?: 1
                        val output = when {
                            result == null -> "shizuku-exec: command denied, disabled or unavailable\n".toByteArray()
                            result.truncated || result.stderrTruncated -> "shizuku-exec: output exceeded limit\n${result.stderr}".toByteArray()
                            code != 0 -> result.bytes + result.stderr.toByteArray()
                            else -> result.bytes
                        }
                        runInterruptible {
                            it.getOutputStream().apply {
                                write("$code\n".toByteArray())
                                write(output)
                                flush()
                            }
                        }
                    }
                } catch (e: CancellationException) { throw e }
                catch (_: Exception) { /* Malformed/disconnected clients never execute shell text. */ }
                finally { client = null }
            }
        }
    }

    private fun readRequest(input: InputStream): List<String>? {
        val supplied = input.field('\n'.code, 128)
        if (!MessageDigest.isEqual(token.toByteArray(), supplied)) return null
        val count = input.field('\n'.code, 3).decodeToString().toIntOrNull()?.takeIf { it in 1..32 } ?: return null
        var total = 0
        return List(count) {
            val bytes = input.field(0, 65_536)
            total += bytes.size
            require(total <= 131_072) { "Request too large" }
            bytes.toString(Charsets.UTF_8).also { value -> require(value.toByteArray().contentEquals(bytes)) }
        }
    }

    override fun close() {
        scope.cancel()
        try { server.close() } catch (_: Exception) { }
        try { client?.close() } catch (_: Exception) { }
        directory.deleteRecursively()
    }

    companion object {
        fun open(
            cacheDir: File,
            authorize: suspend (List<String>) -> Boolean,
            execute: suspend (List<String>) -> ShizukuOutput?,
        ): ShizukuExecSession {
            val directory = File(cacheDir, "shizuku-${UUID.randomUUID()}")
            var server: ServerSocket? = null
            var session: ShizukuExecSession? = null
            try {
            check(directory.mkdirs())
            directory.setReadable(false, false)
            directory.setWritable(false, false)
            directory.setExecutable(false, false)
            check(directory.setReadable(true, true) && directory.setWritable(true, true) && directory.setExecutable(true, true))
            server = ServerSocket(0, 4, InetAddress.getByName("127.0.0.1"))
            // The caller closes in finally; an independent job avoids retaining a withContext child.
            val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
            val token = ByteArray(32).also(SecureRandom()::nextBytes).joinToString("") { "%02x".format(it) }
            session = ShizukuExecSession(directory, server, token, scope, authorize, execute)
            session.start()
            return session
            } catch (e: Exception) {
                session?.close()
                server?.close()
                directory.deleteRecursively()
                throw e
            }
        }

        private fun InputStream.field(delimiter: Int, max: Int): ByteArray {
            val out = ByteArrayOutputStream()
            while (true) {
                val byte = read()
                require(byte >= 0) { "Incomplete request" }
                if (byte == delimiter) return out.toByteArray()
                require(out.size() < max) { "Field too large" }
                out.write(byte)
            }
        }

        internal fun script(port: Int, token: String): String = """
            #!/bin/sh
            # This endpoint expires as soon as the owning foreground command returns.
            if [ "${'$'}#" -eq 0 ]; then
              printf '%s\n' 'Usage: shizuku-exec <allowlisted Android command> [args...]' >&2
              exit 2
            fi
            if command -v nc >/dev/null 2>&1; then
              { printf '%s\n%s\n' '$token' "${'$'}#"; printf '%s\000' "${'$'}@"; } |
                nc -w 245 127.0.0.1 $port | (
                  IFS= read -r code || exit 1
                  case "${'$'}code" in ''|*[!0-9]*) exit 1 ;; esac
                  cat
                  exit "${'$'}code"
                )
            elif command -v bash >/dev/null 2>&1; then
              exec bash -c '
                exec 3<>/dev/tcp/127.0.0.1/$port || exit 1
                printf "%s\n%s\n" "$token" "${'$'}#" >&3
                printf "%s\000" "${'$'}@" >&3
                IFS= read -r -t 245 code <&3 || exit 1
                case "${'$'}code" in ""|*[!0-9]*) exit 1 ;; esac
                cat <&3
                exit "${'$'}code"
              ' shizuku-exec "${'$'}@"
            else
              printf '%s\n' 'shizuku-exec requires nc (BusyBox is supported) or bash in this rootfs.' >&2
              exit 127
            fi
        """.trimIndent() + "\n"
    }
}
