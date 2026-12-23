package me.rerere.rikkahub.plugin.loader

import com.dokar.quickjs.binding.function
import com.dokar.quickjs.quickJs
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.async
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import me.rerere.rikkahub.plugin.data.PluginDataStore
import me.rerere.rikkahub.plugin.model.PluginManifest
import okhttp3.Call
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors

internal class PluginLease(private val job: Job, private val enabled: () -> Boolean) {
    @Volatile var call: Call? = null
    fun checkActive() {
        job.ensureActive()
        check(enabled()) { "Disabled plugin" }
    }
    fun cancel() {
        job.cancel()
        call?.cancel()
    }
}

/** Use one dispatcher for create, bindings, every evaluation and close. No VM stays alive between calls. */
internal class PluginSandbox {
    private val active = ConcurrentHashMap<PluginLease, String>()
    internal val size: Int get() = active.size

    fun destroy(id: String? = null) {
        active.forEach { (lease, owner) -> if (id == null || owner == id) lease.cancel() }
    }

    suspend fun invoke(
        manifest: PluginManifest,
        script: String,
        config: JsonObject,
        store: PluginDataStore,
        name: String,
        params: JsonElement,
        timeout: Long = 12_000L,
        enabled: () -> Boolean,
    ): String = supervisorScope {
        require(manifest.tools.any { it.name == name })
        require(script.length <= 1024 * 1024 && params.toString().length <= 512 * 1024)
        async(dispatcher) {
            val lease = PluginLease(currentCoroutineContext()[Job]!!, enabled)
            active[lease] = manifest.id
            try {
                lease.checkActive()
                withTimeout(timeout) {
                    quickJs(dispatcher) {
                        memoryLimit = 48L * 1024 * 1024
                        maxStackSize = 256L * 1024
                        evaluationTimeoutMillis = timeout
                        var networkCount = 0
                        var storeCount = 0
                        fun bridge(block: () -> String): String = try {
                            lease.checkActive()
                            block()
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Exception) {
                            """{"success":false,"error":"Plugin operation rejected or failed"}"""
                        }
                        function("__nativeFetch") { args ->
                            bridge {
                                require(++networkCount <= 8)
                                val options = Json.parseToJsonElement(args[1] as String).jsonObject
                                FetchPolicy.request(
                                    JsonObject(options + ("url" to JsonPrimitive(args[0] as String))),
                                    manifest.allowedHosts,
                                    lease
                                )
                            }
                        }
                        function("__httpBridge") { args ->
                            bridge {
                                require(++networkCount <= 8 && args[0] == "request")
                                FetchPolicy.request(
                                    Json.parseToJsonElement(args[1] as String).jsonObject,
                                    manifest.allowedHosts,
                                    lease
                                )
                            }
                        }
                        function("__dataStoreBridge") { args ->
                            bridge {
                                require(++storeCount <= 64)
                                store.handle(args[0] as String, Json.parseToJsonElement(args[1] as String).jsonObject)
                            }
                        }
                        // JSON.parse prevents JS object-literal special handling of __proto__ keys.
                        // The JVM binding drains microtasks but stringifies Promise objects.
                        // Deliver only serialized, fulfilled values through a write-once callback.
                        var result: String? = null
                        function("__complete") { args ->
                            val text = args.single() as String
                            require(result == null && text.length <= 524288)
                            result = text
                        }
                        evaluate<String>(
                            """
                            $PLUGIN_API
                            var config = JSON.parse(${JsonPrimitive(config.toString())});
                            $script
                            ;(async function() {
                                const name = ${JsonPrimitive(name)};
                                const api = Object.prototype.hasOwnProperty.call(exports, name) ? exports : module.exports;
                                if (!Object.prototype.hasOwnProperty.call(api, name) || typeof api[name] !== "function")
                                    throw new Error("Missing declared export");
                                const value = await api[name](JSON.parse(${JsonPrimitive(params.toString())}));
                                const text = typeof value === "string" ? value : JSON.stringify(value ?? null);
                                if (text.length > 524288) throw new Error("Plugin output too large");
                                return text;
                            })().then(__complete);
                            "scheduled"
                            """.trimIndent()
                        )
                        lease.checkActive()
                        checkNotNull(result) { "Plugin did not complete" }
                    }
                }
            } finally {
                active.remove(lease)
            }
        }.await()
    }

    private companion object {
        val dispatcher by lazy {
            Executors.newSingleThreadExecutor { runnable ->
                Thread(runnable, "RikkaPluginQuickJS").apply { isDaemon = true }
            }.asCoroutineDispatcher()
        }
    }
}
