package me.rerere.rikkahub.data.st.runtime

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.rerere.rikkahub.data.datastore.Settings
import me.rerere.rikkahub.data.datastore.SettingsStore
import me.rerere.rikkahub.data.datastore.tavernActive
import me.rerere.rikkahub.data.model.WorkspaceOwnerScope
import me.rerere.rikkahub.data.repository.WorkspaceRepository
import me.rerere.workspace.WorkspaceBackgroundCommand
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.URL
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

internal enum class NodeState { STOPPED, INSTALLING, STARTING, BUILTIN, READY, FAILED }
internal data class NodeStatus(val state: NodeState = NodeState.STOPPED, val binding: NodeBinding? = null)

/** One loopback endpoint. Queue user actions; storage/process exclusion is the repository's WorkspaceActivityGate. */
internal object TavernNodeServiceManager {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeRequests = ConcurrentHashMap<String, Job>()
    private val actions = Channel<Action>(Channel.UNLIMITED)
    private val status = MutableStateFlow(NodeStatus())
    val statusFlow = status.asStateFlow()
    private val PROTECTED_HEADER_NAMES = setOf(
        "authorization",
        "x-csrf-token",
        "host",
        "cookie",
        "set-cookie",
        "content-length",
        "transfer-encoding",
    )
    private const val PORT = NodeRuntimeManager.DEFAULT_PORT
    private enum class Command { START, STOP, INSTALL, DISABLE, CHECK }
    private data class Action(
        val command: Command,
        val binding: NodeBinding?,
        val done: CompletableDeferred<Unit>? = null
    )
    private var builtin: BuiltinNodeCompanionServer? = null
    private var process: Pair<String, WorkspaceBackgroundCommand>? = null

    @Volatile private var token = ""
    private lateinit var settings: SettingsStore
    private lateinit var workspaces: WorkspaceRepository
    private lateinit var runtime: NodeRuntimeManager

    fun observe(context: Context, store: SettingsStore, repository: WorkspaceRepository) {
        settings = store
        workspaces = repository
        runtime = NodeRuntimeManager(context.applicationContext, repository)
        scope.launch {
            for (action in actions) {
                try {
                    handle(action)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    try {
                        stop()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {}
                    status.value = NodeStatus(NodeState.FAILED, action.binding)
                } finally {
                    action.done?.complete(Unit)
                }
            }
        }
        scope.launch {
            combine(store.settingsFlow, repository.listFlow()) { latest, entities ->
                if (latest.init || !latest.experimentalNodeService) return@combine Command.DISABLE
                val bound = status.value.binding
                if (bound != null && (!latest.matches(bound) || entities.none {
                        it.id == bound.id && bound.scope.includes(it)
                    })) {
                    Command.DISABLE
                } else {
                    Command.CHECK
                }
            }.collect { command ->
                if (command == Command.DISABLE) {
                    activeRequests.values.forEach { it.cancel() }
                    actions.send(Action(command, null))
                }
            }
        }
        scope.launch {
            while (true) {
                delay(15_000)
                val current = status.value
                if (current.state in setOf(NodeState.READY, NodeState.BUILTIN)) {
                    actions.send(Action(Command.CHECK, current.binding))
                }
            }
        }
    }

    private fun Settings.matches(binding: NodeBinding): Boolean =
        if (binding.scope == WorkspaceOwnerScope.GROUP) {
            groups.any { it.id.toString() == binding.actor && it.workspaceId?.toString() == binding.id }
        } else {
            nodeBinding(binding.actor) == binding
        }

    private fun enabled(binding: NodeBinding?): Boolean {
        val current = settings.settingsFlow.value
        return !current.init && current.experimentalNodeService && (binding == null || current.matches(binding))
    }

    fun install(binding: NodeBinding) {
        actions.trySend(Action(Command.INSTALL, binding))
    }
    fun startService(binding: NodeBinding?) {
        actions.trySend(Action(Command.START, binding))
    }
    fun stopService() {
        actions.trySend(Action(Command.STOP, null))
    }

    private suspend fun stop() {
        token = ""
        builtin?.stop()
        builtin = null
        process?.let { (id, command) -> workspaces.stopRuntime(id, command) }
        process = null
        status.value = NodeStatus()
    }

    private suspend fun handle(action: Action) {
        val binding = action.binding
        if (action.command in setOf(Command.STOP, Command.DISABLE) || !enabled(binding)) {
            stop()
            return
        }
        if (action.command == Command.CHECK && status.value.binding == binding &&
            status.value.state in setOf(NodeState.READY, NodeState.BUILTIN)) {
            if (healthy()) return
            stop()
            status.value = NodeStatus(NodeState.FAILED, binding)
            return
        }
        stop()
        val workspace = runtime.resolve(binding)
        val authorize: suspend () -> Boolean = { enabled(binding) }
        if (action.command == Command.INSTALL) {
            status.value = NodeStatus(NodeState.INSTALLING, binding)
            runtime.install(requireNotNull(workspace), authorize)
        }
        status.value = NodeStatus(NodeState.STARTING, binding)
        check(enabled(binding))
        token = UUID.randomUUID().toString().replace("-", "") + UUID.randomUUID().toString().replace("-", "")
        if (workspace != null && runtime.probe(workspace, authorize)) {
            // Do not send the credential to another listener if the port is occupied.
            ServerSocket(PORT, 1, InetAddress.getByName("127.0.0.1")).close()
            runtime.start(workspace, token, authorize) { process = workspace.id to it }
            repeat(60) {
                delay(250)
                check(enabled(binding))
                if (healthy()) {
                    status.value = NodeStatus(NodeState.READY, binding)
                    return
                }
            }
            error("Node startup timed out")
        }
        check(enabled(binding))
        builtin = BuiltinNodeCompanionServer(PORT, token).also { it.start() }
        check(healthy())
        status.value = NodeStatus(NodeState.BUILTIN, binding)
    }

    private fun healthy(): Boolean = try {
        val result = JSONObject(executeLoopbackRequest(PORT, "GET", "/health", "{}", "", null, null, "", 1500))
        result.getInt("status") == 200 && JSONObject(result.getString("body")).optBoolean("ok")
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        false
    }

    fun dispatchPluginHttpRequestAsync(
        reqId: String,
        method: String,
        pathWithQuery: String,
        headersJson: String,
        body: String,
        assistantId: String?,
        conversationId: String?,
        onComplete: (String) -> Unit,
    ) {
        val task = scope.launch(start = CoroutineStart.LAZY) {
            val response = try {
                val current = settings.awaitLoaded()
                check(current.experimentalNodeService && current.tavernActive)
                val binding = current.nodeBinding(requireNotNull(assistantId), requireNotNull(conversationId))
                val done = CompletableDeferred<Unit>()
                actions.send(Action(Command.CHECK, binding, done))
                done.await()
                val credential = token
                check(
                    credential.isNotBlank() && status.value.binding == binding &&
                        status.value.state in setOf(NodeState.BUILTIN, NodeState.READY) && enabled(binding) &&
                        settings.settingsFlow.value.tavernActive
                )
                val reply = executeLoopbackRequest(
                    PORT,
                    method,
                    pathWithQuery,
                    headersJson,
                    body,
                    assistantId,
                    conversationId,
                    credential
                )
                check(enabled(binding) && credential == token && settings.settingsFlow.value.tavernActive)
                reply
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                """{"status":503,"headers":{},"body":"Node unavailable"}"""
            }
            currentCoroutineContext().ensureActive()
            onComplete(response)
        }
        activeRequests.put(reqId, task)?.cancel()
        task.invokeOnCompletion { activeRequests.remove(reqId, task) }
        task.start()
    }

    fun abortPluginHttpRequest(reqId: String) {
        activeRequests.remove(reqId)?.cancel()
    }

    internal fun isProtectedHeader(headerName: String): Boolean {
        val lower = headerName.trim().lowercase(Locale.ROOT)
        if (lower.isEmpty()) return true
        return lower in PROTECTED_HEADER_NAMES || lower.startsWith("x-rikka-")
    }

    /**
     * Computes the canonical profile handle from the host-trusted [assistantId] and [conversationId].
     */
    internal fun canonicalProfileHandle(assistantId: String?, conversationId: String?): String {
        val effAssistant = assistantId?.trim().orEmpty().ifBlank { "default-assistant" }
        val effConversation = conversationId?.trim().orEmpty().ifBlank { "default-conversation" }
        return if (effAssistant != "default-assistant" || effConversation != "default-conversation") {
            "${effAssistant}_$effConversation".replace(Regex("[^A-Za-z0-9._:-]"), "_")
        } else {
            "default-user"
        }
    }

    /**
     * Builds the final outgoing header map for a loopback request, stripping any spoofed
     * auth or identity headers from [headersJson] and enforcing host-derived identity headers.
     */
    internal fun buildSanitizedRequestHeaders(
        headersJson: String,
        token: String,
        assistantId: String?,
        conversationId: String?,
    ): Map<String, String> {
        val result = LinkedHashMap<String, String>()
        runCatching {
            val hdrs = JSONObject(headersJson.ifBlank { "{}" })
            val keys = hdrs.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                if (!isProtectedHeader(k) && k.lowercase(Locale.ROOT) in setOf("content-type", "accept")) {
                    result[k] = hdrs.optString(k, "")
                }
            }
        }
        val effAssistant = assistantId?.trim().orEmpty().ifBlank { "default-assistant" }
        val effConversation = conversationId?.trim().orEmpty().ifBlank { "default-conversation" }
        val profileHandle = canonicalProfileHandle(effAssistant, effConversation)
        result["Authorization"] = "Bearer $token"
        result["X-CSRF-Token"] = token
        result["X-Rikka-Assistant-Id"] = effAssistant
        result["X-Rikka-Conversation-Id"] = effConversation
        result["X-Rikka-Profile-Handle"] = profileHandle
        return result
    }

    internal fun executeLoopbackRequest(
        port: Int,
        method: String,
        pathWithQuery: String,
        headersJson: String,
        body: String,
        assistantId: String?,
        conversationId: String?,
        token: String,
        timeoutMs: Int = 60_000,
    ): String {
        val safePath = if (pathWithQuery.startsWith("/")) pathWithQuery else "/$pathWithQuery"
        require(
            safePath.matches(
                Regex("/(?:health|api/host/context|api/plugins/littlewhitebox-server/[a-zA-Z0-9_/-]+)(?:[?][^#\\s]*)?")
            )
        )
        require(method.uppercase(Locale.ROOT) in setOf("GET", "POST", "PUT", "DELETE"))
        require(body.length <= 1024 * 1024 && headersJson.length <= 8192)
        val url = URL("http://127.0.0.1:$port$safePath")
        val finalHeaders = buildSanitizedRequestHeaders(
            headersJson = headersJson,
            token = token,
            assistantId = assistantId,
            conversationId = conversationId,
        )
        val conn = (url.openConnection(java.net.Proxy.NO_PROXY) as HttpURLConnection).apply {
            requestMethod = method.uppercase(Locale.ROOT)
            connectTimeout = 5_000
            readTimeout = timeoutMs
            instanceFollowRedirects = false
            for ((k, v) in finalHeaders) {
                setRequestProperty(k, v)
            }
        }
        return try {
            val upperMethod = method.uppercase(Locale.ROOT)
            if (upperMethod != "GET" && upperMethod != "HEAD" && body.isNotEmpty()) {
                conn.doOutput = true
                if (conn.getRequestProperty("Content-Type").isNullOrBlank()) {
                    conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                }
                val bytes = body.toByteArray(Charsets.UTF_8)
                conn.setFixedLengthStreamingMode(bytes.size)
                conn.outputStream.use { it.write(bytes) }
            }
            val statusCode = conn.responseCode
            val stream = if (statusCode in 200..399) conn.inputStream else conn.errorStream
            val respBody = stream?.use { input ->
                val out = ByteArrayOutputStream()
                val buffer = ByteArray(8192)
                while (true) {
                    val n = input.read(buffer)
                    if (n < 0) break
                    require(out.size() + n <= 4 * 1024 * 1024)
                    out.write(buffer, 0, n)
                }
                out.toString("UTF-8")
            }.orEmpty()
            val contentType = conn.getHeaderField("Content-Type") ?: "application/json"
            JSONObject().apply {
                put("status", statusCode)
                put("headers", JSONObject().put("Content-Type", contentType))
                put("body", respBody)
            }.toString()
        } finally {
            conn.disconnect()
        }
    }
}

internal class BuiltinNodeCompanionServer(
    private val port: Int,
    private val expectedToken: String,
) {
    private val running = AtomicBoolean(false)
    private var serverSocket: ServerSocket? = null
    private val executor = Executors.newFixedThreadPool(4) { r ->
        Thread(r, "rikka-companion-http").apply { isDaemon = true }
    }
    private val sessionContexts = ConcurrentHashMap<String, JSONObject>()

    fun start() {
        require(expectedToken.isNotBlank())
        if (!running.compareAndSet(false, true)) return
        val ss = ServerSocket(port, 50, InetAddress.getByName("127.0.0.1"))
        serverSocket = ss
        Thread({
            while (running.get()) {
                val client = try {
                    ss.accept()
                } catch (_: Exception) {
                    break
                }
                executor.execute {
                    try {
                        handleClient(client)
                    } catch (_: IOException) {} catch (_: IllegalArgumentException) {}
                }
            }
        }, "rikka-companion-acceptor").apply { isDaemon = true }.start()
    }

    fun stop() {
        running.set(false)
        runCatching { serverSocket?.close() }
        serverSocket = null
        runCatching { executor.shutdownNow() }
    }

    private fun handleClient(socket: Socket) {
        socket.use { sock ->
            sock.soTimeout = 30_000
            val input = BufferedInputStream(sock.getInputStream())
            val requestLine = readAsciiLine(input) ?: return
            val parts = requestLine.split(' ')
            if (parts.size < 2) return
            val method = parts[0].uppercase(Locale.ROOT)
            val fullPath = parts[1]
            val path = fullPath.substringBefore('?')

            val headers = LinkedHashMap<String, String>()
            var lines = 0
            while (true) {
                if (++lines > 64) return
                val line = readAsciiLine(input) ?: break
                if (line.isEmpty()) break
                val colon = line.indexOf(':')
                if (colon > 0) {
                    val k = line.substring(0, colon).trim().lowercase(Locale.ROOT)
                    val v = line.substring(colon + 1).trim()
                    headers[k] = v
                }
            }

            val contentLength = headers["content-length"]?.toIntOrNull()?.coerceIn(0, 2 * 1024 * 1024) ?: 0

            // 1. Public /health endpoint
            if (path == "/health" || path == "/api/health") {
                val payload = JSONObject()
                    .put("ok", true)
                    .put("status", "healthy")
                    .put("mode", "builtin-jvm-companion")
                    .put("version", "v20.18.1-compat")
                    .put("port", port)
                    .put(
                        "plugins",
                        JSONArray().put(
                            JSONObject()
                                .put("id", "littlewhitebox-server")
                                .put("name", "LittleWhiteBox Companion Server")
                                .put("version", "3.0.0")
                        ),
                    )
                writeJsonResponse(sock, 200, payload.toString())
                return
            }

            // 2. Auth verification
            if (expectedToken.isNotBlank()) {
                val auth = headers["authorization"].orEmpty()
                val csrf = headers["x-csrf-token"].orEmpty()
                val rikkaTok = headers["x-rikka-token"].orEmpty()
                val valid = auth == "Bearer $expectedToken" || csrf == expectedToken || rikkaTok == expectedToken
                if (!valid) {
                    writeJsonResponse(
                        sock,
                        401,
                        JSONObject().put("ok", false).put("error", "Unauthorized").toString(),
                    )
                    return
                }
            }

            val bodyBytes = if (contentLength > 0) readExactBytes(input, contentLength) else ByteArray(0)
            val bodyStr = bodyBytes.toString(Charsets.UTF_8)
            // 3. Anti-spoofing session identity check
            val assistantId = headers["x-rikka-assistant-id"]?.takeIf { it.isNotBlank() } ?: "default-assistant"
            val conversationId =
                headers["x-rikka-conversation-id"]?.takeIf { it.isNotBlank() } ?: "default-conversation"
            val expectedHandle = TavernNodeServiceManager.canonicalProfileHandle(assistantId, conversationId)
            val providedHandle = headers["x-rikka-profile-handle"]
            if (!providedHandle.isNullOrBlank() && providedHandle != expectedHandle) {
                writeJsonResponse(
                    sock,
                    403,
                    JSONObject().put("ok", false).put("error", "Forbidden: profile handle mismatch").toString(),
                )
                return
            }

            // 4. Route handling
            when {
                path == "/api/host/context" -> {
                    val sessionKey = "$assistantId::$conversationId"
                    if (method == "POST" || method == "PUT") {
                        val parsed = runCatching { JSONObject(bodyStr.ifBlank { "{}" }) }.getOrDefault(JSONObject())
                        val bodyAst = parsed.optString("assistantId", "")
                        val bodyConv = parsed.optString("conversationId", "")
                        val bodyHandle = parsed.optString("profileHandle", "")
                        if ((bodyAst.isNotBlank() && bodyAst != assistantId) ||
                            (bodyConv.isNotBlank() && bodyConv != conversationId) ||
                            (bodyHandle.isNotBlank() && bodyHandle != expectedHandle)
                        ) {
                            writeJsonResponse(
                                sock,
                                403,
                                JSONObject().put(
                                    "ok",
                                    false
                                ).put("error", "Forbidden: session identity override").toString(),
                            )
                            return
                        }
                        val next = JSONObject()
                            .put("ok", true)
                            .put("assistantId", assistantId)
                            .put("conversationId", conversationId)
                            .put("profileHandle", expectedHandle)
                            .put("variables", parsed.optJSONObject("variables") ?: JSONObject())
                            .put("metadata", parsed.optJSONObject("metadata") ?: JSONObject())
                        if (sessionContexts.size >= 16 && sessionKey !in sessionContexts.keys) {
                            sessionContexts.keys.firstOrNull()?.let { sessionContexts.remove(it) }
                        }
                        sessionContexts[sessionKey] = next
                        writeJsonResponse(sock, 200, next.toString())
                    } else {
                        val existing = sessionContexts[sessionKey] ?: JSONObject()
                            .put("ok", true)
                            .put("assistantId", assistantId)
                            .put("conversationId", conversationId)
                            .put("profileHandle", expectedHandle)
                            .put("variables", JSONObject())
                            .put("metadata", JSONObject())
                        writeJsonResponse(sock, 200, existing.toString())
                    }
                }

                path == "/api/plugins/littlewhitebox-server/status" -> {
                    val res = JSONObject()
                        .put("ok", true)
                        .put("id", "littlewhitebox-server")
                        .put("name", "LittleWhiteBox Server Plugin")
                        .put("version", "3.0.0")
                        .put(
                            "capabilities",
                            JSONArray().put("draw-run-probe").put("job-list"),
                        )
                    writeJsonResponse(sock, 200, res.toString())
                }

                path == "/api/plugins/littlewhitebox-server/v1/draw-runs/probe" -> {
                    val res = JSONObject()
                        .put("ok", true)
                        .put("probe", true)
                        .put("profileHandle", expectedHandle)
                        .put("timestamp", System.currentTimeMillis())
                    writeJsonResponse(sock, 200, res.toString())
                }

                path == "/api/plugins/littlewhitebox-server/v1/jobs" -> {
                    val res = JSONObject()
                        .put("ok", true)
                        .put("profileHandle", expectedHandle)
                        .put("jobs", JSONArray())
                    writeJsonResponse(sock, 200, res.toString())
                }

                path == "/api/plugins/littlewhitebox-server/v1/cancel" -> {
                    val res = JSONObject().put("ok", true).put("cancelled", 0)
                    writeJsonResponse(sock, 200, res.toString())
                }

                else -> writeJsonResponse(sock, 404, """{"ok":false,"error":"Unsupported companion route"}""")
            }
        }
    }

    private fun readAsciiLine(input: InputStream): String? {
        val baos = ByteArrayOutputStream(128)
        var readAny = false
        while (true) {
            val b = input.read()
            if (b < 0) return if (readAny) baos.toString(Charsets.UTF_8.name()).trimEnd('\r') else null
            readAny = true
            if (b == '\n'.code) break
            require(baos.size() < 8192)
            baos.write(b)
        }
        return baos.toString(Charsets.UTF_8.name()).trimEnd('\r')
    }

    private fun readExactBytes(input: InputStream, count: Int): ByteArray {
        val buf = ByteArray(count)
        var offset = 0
        while (offset < count) {
            val n = input.read(buf, offset, count - offset)
            if (n < 0) break
            offset += n
        }
        return if (offset == count) buf else buf.copyOf(offset)
    }

    private fun writeJsonResponse(socket: Socket, statusCode: Int, jsonBody: String) {
        val statusText = when (statusCode) {
            200 -> "OK"
            400 -> "Bad Request"
            401 -> "Unauthorized"
            403 -> "Forbidden"
            404 -> "Not Found"
            502 -> "Bad Gateway"
            else -> "OK"
        }
        val bodyBytes = jsonBody.toByteArray(Charsets.UTF_8)
        val header = buildString {
            append("HTTP/1.1 $statusCode $statusText\r\n")
            append("Content-Type: application/json; charset=utf-8\r\n")
            append("Content-Length: ${bodyBytes.size}\r\n")
            append("Connection: close\r\n")
            append("\r\n")
        }.toByteArray(Charsets.UTF_8)
        val out = socket.getOutputStream()
        out.write(header)
        out.write(bodyBytes)
        out.flush()
    }
}
