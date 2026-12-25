package me.rerere.rikkahub.data.st.runtime

import android.annotation.SuppressLint
import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.annotation.Keep
import java.io.File
import java.io.FileInputStream
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import me.rerere.rikkahub.data.model.Assistant
import me.rerere.rikkahub.data.st.extensions.extensionsBaseDir
import me.rerere.rikkahub.data.st.extensions.isSafeExtensionSegment
import org.json.JSONObject

/**
 * 酒馆 JS 运行时宿主（WebView + 资产链路 + 事件桥）。
 *
 * 架构：
 * - WebView 加载 `https://appassets.androidplatform.net/st-runtime/index.html`
 *   （自研资产拦截器提供 ES module 友好的 https 同源环境）
 * - `window.SillyTavern.getContext()` → RikkaBridge（@JavascriptInterface，同步）
 * - JS 侧：TavernHelper / 事件总线 / MVU iframe
 * - Kotlin → JS 事件：`fireEvent(name, payload)`（走 evaluateJavascript）
 */
/** `/js` 脚本执行结果（UI 可观察）。 */
data class JsResult(val ok: Boolean, val text: String, val seq: Long)
/** 脚本按钮（JSR 语义）：由运行时 JS 经 RikkaBridge.onScriptButtons 上报。 */
data class TavernScriptButton(
    val scriptId: String,
    val scriptName: String,
    val name: String,
    val event: String = "",
)

object TavernRuntimeManager {
    private const val HOST = "appassets.androidplatform.net"
    const val BASE_URL = "https://$HOST/st-runtime/"

    // ==================== ST 事件名（逐行核对 vendor/st/events.js） ====================
    const val EVENT_MESSAGE_SWIPED = "message_swiped"          // events.js:7
    const val EVENT_MESSAGE_EDITED = "message_edited"          // events.js:10
    const val EVENT_MESSAGE_DELETED = "message_deleted"        // events.js:11
    const val EVENT_MESSAGE_UPDATED = "message_updated"        // events.js:12
    const val EVENT_GENERATION_STOPPED = "generation_stopped"  // events.js:24
    const val EVENT_GENERATION_ENDED = "generation_ended"      // events.js:25
    // [v222] 生成期事件（events.js:22 / 23）。GENERATION_AFTER_COMMANDS 逐字大写 —— ST 原名如此。
    const val EVENT_GENERATION_AFTER_COMMANDS = "GENERATION_AFTER_COMMANDS" // events.js:22
    const val EVENT_GENERATION_STARTED = "generation_started"               // events.js:23
    // [v227 N1] 预设·设置面事件（逐字对齐 ST events.js:30/37/38/92/93/94/95）。
    // 这是「适配所有卡 / 接得上扩展」的地基：ST-Prompt-Template 的 PromptManager.js:74 订阅
    // OAI_PRESET_CHANGED_BEFORE 做预设迁移，JSR 预设页订阅 PRESET_* 刷新列表。
    const val EVENT_SETTINGS_UPDATED = "settings_updated"                     // events.js:30
    const val EVENT_OAI_PRESET_CHANGED_BEFORE = "oai_preset_changed_before"   // events.js:37
    const val EVENT_OAI_PRESET_CHANGED_AFTER = "oai_preset_changed_after"     // events.js:38
    const val EVENT_PRESET_CHANGED = "preset_changed"                         // events.js:92
    const val EVENT_PRESET_DELETED = "preset_deleted"                         // events.js:93
    const val EVENT_PRESET_RENAMED = "preset_renamed"                         // events.js:94
    const val EVENT_PRESET_RENAMED_BEFORE = "preset_renamed_before"           // events.js:95
    // [v227 N1] 世界书设置变更（events.js:41；ST 真源在 world-info.js:5842/:6228 发，**无载荷**）。
    // 订阅方实证：ST-Prompt-Template PromptManager.js:835 -> renderDebounced()。
    const val EVENT_WORLDINFO_SETTINGS_UPDATED = "worldinfo_settings_updated" // events.js:41
    // [v234 I1/I2] STREAM_TOKEN_RECEIVED（events.js:74；script.js:3901 emit，载荷 = 累积全文）+
    //   MESSAGE_SWIPE_DELETED（events.js:16；script.js:9388 emit，载荷 = {messageId, swipeId, newSwipeId}；
    //   JSR event.d.ts:320 / src/swipe.ts:8 订阅实证）。
    const val EVENT_STREAM_TOKEN_RECEIVED = "stream_token_received"      // events.js:74
    const val EVENT_MESSAGE_SWIPE_DELETED = "message_swipe_deleted"     // events.js:16
    private const val MAX_LOGS = 400
    /** 需要本地化的 jsDelivr 镜像域名（卡脚本裸 import 的落点）。 */
    private val CDN_HOSTS = setOf(
        "cdn.jsdelivr.net",
        "testingcf.jsdelivr.net",
        "fastly.jsdelivr.net",
        "gcore.jsdelivr.net",
        "cdnjs.cloudflare.com",
        "unpkg.com",
        "esm.sh",
        "cdn.bootcdn.net",
        "s4.zstatic.net",
    )

    private val OFFLINE_FONT_AND_STYLE_HOSTS = setOf(
        "fonts.googleapis.com",
        "fonts.gstatic.com",
        "use.fontawesome.com",
        "kit.fontawesome.com",
        "at.alicdn.com",
        "ka-f.fontawesome.com",
    )

    // 延迟创建：JVM 单元测试（android.jar 桩）下 Looper.getMainLooper() 会抛 "not mocked"，
    // 静态初始化失败会导致整个类不可用；改为首次 post 时再创建。
    private val mainHandler by lazy { Handler(Looper.getMainLooper()) }
    private val assetScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    @Volatile private var assetLoadJob: Job? = null
    val json = Json { ignoreUnknownKeys = true }
    private val logs = ConcurrentLinkedQueue<String>()
    private val _lastJsResult = MutableStateFlow<JsResult?>(null)
    /** 脚本按钮列表（跨脚本汇总，聊天页 UI 订阅渲染）。 */
    val scriptButtonsFlow = MutableStateFlow<List<TavernScriptButton>>(emptyList())
    /** EJS 渲染等待槽（seq → deferred；由 RikkaBridge.onEjsResult 回填）。 */
    val pendingEjs = ConcurrentHashMap<Long, CompletableDeferred<String>>()
    private val ejsSeqCounter = AtomicLong(0)

    /** [v234 S2] MacrosParser JS 注册表快照（JS 'macros_updated' 推送；key = 宏名 → (type, value)）。 */
    val macrosRegistry = AtomicReference<Map<String, Pair<String, String>>>(emptyMap())

    /** JS 侧通过 SlashCommandParser.addCommandObject / addCommand 注册的扩展斜杠命令名集合（小写）。 */
    private val jsSlashCommandNames: MutableSet<String> = java.util.concurrent.ConcurrentHashMap.newKeySet()

    /** 标记当前线程或当前同步桥调用栈是否正在阻塞等待 WebView JavaBridge 返回，防止向同一 WebView 发起重入 evaluateJavascript 造成 V8 死锁。 */
    private val inJavaBridgeCall = object : ThreadLocal<Boolean>() {
        override fun initialValue(): Boolean = false
    }
    private val activeJavaBridgeBlockingCalls = java.util.concurrent.atomic.AtomicInteger(0)

    private val filterEvalSeqCounter = AtomicLong(0)
    private val pendingFilterEvals = ConcurrentHashMap<Long, CompletableDeferred<Unit>>()

    /** 判断当前是否处于 WebView @JavascriptInterface 同步调用栈内（含内部启动的 runBlocking 子协程）。 */
    fun isInJavaBridgeCall(): Boolean = (inJavaBridgeCall.get() == true) || activeJavaBridgeBlockingCalls.get() > 0

    /** 判断指定命令名是否已在 JS 侧注册（O(1) 无锁查询）。 */
    fun hasJsSlashCommand(name: String): Boolean = name.trim().lowercase() in jsSlashCommandNames

    /** 供测试或宿主同步更新已注册的 JS 斜杠命令名集合。 */
    fun updateRegisteredJsSlashCommands(names: Collection<String>) {
        jsSlashCommandNames.clear()
        names.forEach { n ->
            val trimmed = n.trim().lowercase()
            if (trimmed.isNotEmpty()) jsSlashCommandNames.add(trimmed)
        }
    }

    /** [v234 S2] 函数宏批量执行等待槽（seq → deferred）。 */
    val pendingMacros = ConcurrentHashMap<Long, CompletableDeferred<String>>()
    private val macrosSeqCounter = AtomicLong(0)

    /** [v211] 生成管线钩子（CHAT_COMPLETION_SETTINGS_READY）的挂起回调表。 */
    val pendingGenHooks = ConcurrentHashMap<Long, CompletableDeferred<String>>()
    private val genHookSeqCounter = AtomicLong(0)

    /** [ST 1.19.0] MessageFormatter 三阶段钩子状态与挂起回调表。 */
    @Volatile var hasMessageFormatterHooks: Boolean = false
        private set
    private val messageFormatterVersionCounter = AtomicLong(0)
    private val _messageFormatterVersionFlow = MutableStateFlow(0L)
    val messageFormatterVersionFlow: StateFlow<Long> get() = _messageFormatterVersionFlow
    val messageFormatterVersion: Long get() = messageFormatterVersionCounter.get()
    val pendingFormatterStages = ConcurrentHashMap<Long, CompletableDeferred<String>>()
    private val formatterStageSeqCounter = AtomicLong(0)

    /** Optional test/host hook for evaluating MessageFormatter stages without an Android WebView instance. */
    @Volatile
    var customMessageFormatterEvaluator: (suspend (stage: String, text: String, characterName: String, isUser: Boolean) -> String?)? = null

    fun updateMessageFormatterHooksState(active: Boolean) {
        hasMessageFormatterHooks = active
        val next = messageFormatterVersionCounter.incrementAndGet()
        _messageFormatterVersionFlow.value = next
    }

    suspend fun runMessageFormatterStageAsync(
        stage: String,
        text: String,
        characterName: String = "",
        isUser: Boolean = false,
        timeoutMs: Long = 1_500L,
    ): String {
        if (!hasMessageFormatterHooks) return text
        if (isInJavaBridgeCall()) return text
        customMessageFormatterEvaluator?.let { evaluator ->
            return try {
                withTimeoutOrNull(timeoutMs) {
                    evaluator(stage, text, characterName, isUser)
                } ?: text
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) { text }
        }
        // WebView 可能比消息文本晚就绪：短暂等待而不是立刻把原文当成最终结果。
        if (!pageReady) {
            val deadline = System.currentTimeMillis() + timeoutMs.coerceAtMost(1_500L)
            while (!pageReady && System.currentTimeMillis() < deadline) {
                delay(80)
            }
        }
        if (!pageReady) return text
        val wv = webView ?: return text
        val seq = formatterStageSeqCounter.incrementAndGet()
        val deferred = CompletableDeferred<String>()
        pendingFormatterStages[seq] = deferred
        val ctxJson = JSONObject().apply {
            put("characterName", characterName)
            put("ch_name", characterName)
            put("isSystem", false)
            put("isUser", isUser)
            put("messageId", -1)
            put("isReasoning", false)
        }.toString()
        mainHandler.post {
            if (wv !== webView) return@post
            runCatching {
                wv.evaluateJavascript(
                    "window.__rikkaRunMessageFormatterStage && window.__rikkaRunMessageFormatterStage($seq, ${JSONObject.quote(stage)}, ${JSONObject.quote(text)}, ${JSONObject.quote(ctxJson)});",
                    null,
                )
            }.onFailure {
                pendingFormatterStages.remove(seq)?.complete(text)
            }
        }
        return try {
            withTimeoutOrNull(timeoutMs) { deferred.await() }?.takeUnless { it == "null" } ?: text
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            text
        } finally {
            pendingFormatterStages.remove(seq)
        }
    }

    fun runMessageFormatterStageBlocking(
        stage: String,
        text: String,
        characterName: String = "",
        isUser: Boolean = false,
        timeoutMs: Long = 1_500L,
    ): String {
        if (!hasMessageFormatterHooks) return text
        val isMain = runCatching { Looper.myLooper() == Looper.getMainLooper() && Looper.getMainLooper() != null }.getOrDefault(false)
        if (isMain && customMessageFormatterEvaluator == null) return text
        return try {
            kotlinx.coroutines.runBlocking(Dispatchers.IO) {
                runMessageFormatterStageAsync(stage, text, characterName, isUser, timeoutMs)
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            text
        }
    }
    private var jsResultSeq = 0L
    @Volatile private var webView: WebView? = null

    // [batch17] 除主运行时页面外，还可能有若干「消息面板」WebView（每个面板一个）。
    // 脚本按钮可能注册在任意一个页面里，而 eval() 只打主页面 —— 这就是「按钮点了没反应」的原因。
    private val auxWebViews = java.util.Collections.synchronizedMap(java.util.WeakHashMap<WebView, String>())

    /**
     * [P0-1 / P0-2] 主运行时渲染进程代数：
     * - 采用 1500ms 合并窗口（coalesce window），避免同一次共享渲染进程崩溃引发多个 WebView
     *   连续回调时反复递增代数导致级联重建风暴；
     * - 单个面板的局部崩溃走 [onPanelRendererGone]，仅重建失效面板自身，不强制销毁其他健康面板。
     */
    private val _rendererGeneration = MutableStateFlow(0)
    val rendererGeneration: StateFlow<Int> get() = _rendererGeneration
    private val rendererBumpLock = Any()
    @Volatile private var lastRendererBumpAtMs: Long = 0L
    private const val RENDERER_BUMP_COALESCE_MS = 1500L

    fun bumpRendererGeneration(nowMs: Long = System.currentTimeMillis()): Int = synchronized(rendererBumpLock) {
        if (lastRendererBumpAtMs > 0L && (nowMs - lastRendererBumpAtMs) in 0 until RENDERER_BUMP_COALESCE_MS) {
            appendLog("debug", "[webview] coalesced duplicate bumpRendererGeneration within ${nowMs - lastRendererBumpAtMs}ms (gen=${_rendererGeneration.value})")
            return _rendererGeneration.value
        }
        lastRendererBumpAtMs = nowMs
        val next = _rendererGeneration.value + 1
        _rendererGeneration.value = next
        return next
    }

    /** One foreground conversation owns the bridge. Never retarget an existing JS VM. */
    internal class Host(
        val conversationId: String,
        val assistant: Assistant,
        val authorized: () -> Boolean,
        val chatJson: () -> String,
        val scripts: String,
        val lorebook: (String) -> String,
        val character: String,
        val worldNames: String,
        val extensions: String,
        val extensionFolders: Set<String>,
        val extensionSettings: () -> String,
        val saveExtensionSettings: (String) -> Unit,
        val slash: (String) -> String,
        val proposeMessage: (String) -> Boolean,
        val proposeChanges: (String) -> Boolean,
        val nodeEnabled: () -> Boolean,
        val messageIds: () -> List<String>,
        val initialVariables: JsonObject = JsonObject(emptyMap()),
    )

    @Volatile private var host: Host? = null
    private val live: Host? get() = host?.takeIf { it.authorized() }
    val activeConversationId: String? get() = live?.conversationId
    val activeAssistantId: String? get() = live?.assistant?.id?.toString()
    val activeAssistant: Assistant? get() = live?.assistant
    private val chatJsonSupplier: (() -> String)? get() = live?.chatJson
    private val tavernLorebookSupplier: ((String) -> String)? get() = live?.lorebook
    private val worldNamesSupplier: (() -> String)? get() = live?.let { { it.worldNames } }
    @Volatile private var appContext: Context? = null
    @Volatile private var pageReady = false
    val isPageReady get() = live != null && pageReady
    val isStarted get() = live != null && webView != null
    internal fun owns(owner: Host) = owner === live
    internal fun attach(context: Context, owner: Host) {
        if (!owner.authorized()) return
        if (host === owner) return
        host?.let(::detach)
        host = owner
        appContext = context.applicationContext
        ensureStarted(context)
    }

    internal fun detach(owner: Host) {
        if (host !== owner) return
        host = null
        appContext = null
        pageReady = false
        isMvuActive = false
        _isBootReadyFlow.value = false
        webView?.let { wv ->
            webView = null
            runCatching {
                wv.removeJavascriptInterface("RikkaBridge")
                wv.stopLoading()
                wv.destroy()
            }
        }
        synchronized(auxWebViews) {
            auxWebViews.keys.toList().forEach { view ->
                runCatching { view.removeJavascriptInterface("RikkaBridge"); view.stopLoading() }
            }
            auxWebViews.clear()
        }
        cancelAllPendingOperations()
        scriptButtonsFlow.value = emptyList()
        jsSlashCommandNames.clear()
        macrosRegistry.set(emptyMap())
        updateMessageFormatterHooksState(false)
        _lastJsResult.value = null
        logs.clear()
        bootRecords.clear()
        InjectedPromptStore.clear(owner.conversationId)
        StWorldInfoOutlets.publish(owner.conversationId, emptyMap())
        TavernChatJsonCache.clear()
        me.rerere.rikkahub.data.st.preset.SpresetCompat.clearCaches()
        me.rerere.rikkahub.ui.components.richtext.TavernPanelLoadScheduler.clear()
        me.rerere.rikkahub.ui.components.richtext.ActivePanelWebViewPool.clearAll()
        me.rerere.rikkahub.ui.components.richtext.DetachedPanelWebViewCache.clearAll()
        TavernVariableStore.flushNow()
    }

    private fun cancelAllPendingOperations() {
        // Finish UI hook waiters without cancelling an unrelated user generation.
        for (requests in listOf(pendingSlash, pendingMacros, pendingEjs, pendingGenHooks, pendingFormatterStages)) {
            requests.keys.toList().forEach { key -> requests.remove(key)?.complete("null") }
        }
        pendingFilterEvals.keys.toList().forEach { pendingFilterEvals.remove(it)?.complete(Unit) }
    }

    fun onPanelRendererGone(panelView: WebView, messageKey: String?, didCrash: Boolean, priority: Int) {
        unregisterAuxWebView(panelView)
        appendLog("warn", "Panel renderer stopped: $messageKey $didCrash $priority")
    }

    suspend fun evaluateActiveInjectFilters(conversationId: String?, timeoutMs: Long = 1200L) {
        if (conversationId.isNullOrBlank() || conversationId != activeConversationId) return
        if (isInJavaBridgeCall()) return
        val rawList = InjectedPromptStore.rawSnapshot(conversationId)
        if (rawList.none { it.hasFilter }) return
        InjectedPromptStore.updateFilterResults(conversationId, rawList.filter { it.hasFilter }.associate { it.id to false })
        val wv = webView ?: return
        if (!pageReady) return
        val seq = filterEvalSeqCounter.incrementAndGet()
        val deferred = CompletableDeferred<Unit>()
        pendingFilterEvals[seq] = deferred
        mainHandler.post {
            val currentWv = webView
            if (currentWv !== wv || !pageReady || activeConversationId != conversationId) {
                pendingFilterEvals.remove(seq)?.complete(Unit)
                return@post
            }
            runCatching {
                currentWv.evaluateJavascript(
                    "(async function(){try{if(window.__rikkaEvaluateAllInjectFilters){await window.__rikkaEvaluateAllInjectFilters($seq);}else if(window.RikkaBridge&&window.RikkaBridge.onInjectFiltersEvaluated){window.RikkaBridge.onInjectFiltersEvaluated($seq);}}catch(e){if(window.RikkaBridge&&window.RikkaBridge.onInjectFiltersEvaluated){window.RikkaBridge.onInjectFiltersEvaluated($seq);}}})()",
                    null,
                )
            }.onFailure {
                pendingFilterEvals.remove(seq)?.complete(Unit)
            }
        }
        try {
            withTimeoutOrNull(timeoutMs) { deferred.await() }
        } finally {
            pendingFilterEvals.remove(seq)
        }
    }

    fun registerAuxWebView(wv: WebView, tag: String) {
        auxWebViews[wv] = tag
        appendLog("debug", "[webview] aux registered: $tag (total=${auxWebViews.size})")
    }

    fun unregisterAuxWebView(wv: WebView) {
        val removed = auxWebViews.remove(wv)
        if (removed != null) {
            appendLog("debug", "[webview] aux unregistered: $removed (total=${auxWebViews.size})")
        }
    }

    /** 在主运行时 + 所有辅助 WebView 里执行同一段 JS（按钮派发用）。 */
    fun broadcast(script: String) {
        var n = 0
        val captured = live ?: return
        for (wv in synchronized(auxWebViews) { auxWebViews.keys.toList() }) {
            n++
            try { wv.post { if (captured === live) runCatching { wv.evaluateJavascript(script, null) } } } catch (_: Throwable) { }
        }
        appendLog("debug", "[buttons] broadcast to main + $n aux webview(s)")
        eval(script)
    }
    /** JS 自定义斜杠命令异步等待槽（seq → deferred）。 */
    val pendingSlash = ConcurrentHashMap<Long, CompletableDeferred<String>>()
    private val slashSeqCounter = AtomicLong(0)

    /** MVU bundle 是否已就绪（由 JS 侧 mvu_ready / mvu_error 事件维护）。 */
    @Volatile var isMvuActive: Boolean = false
        private set

    private val _isBootReadyFlow = MutableStateFlow(false)
    val isBootReadyFlow: StateFlow<Boolean> get() = _isBootReadyFlow
    val isBootReady: Boolean get() = _isBootReadyFlow.value

    @Volatile private var webviewCreateAtMs: Long = 0L
    @Volatile private var indexFirstByteAtMs: Long = 0L
    @Volatile private var pageFinishedAtMs: Long = 0L
    @Volatile private var bootCompleteAtMs: Long = 0L

    data class WebViewBootRecord(
        val seq: Long,
        val hostType: String,
        val hostId: String,
        val stage: String,
        val detail: String,
        val timestampMs: Long = System.currentTimeMillis(),
    )

    private val bootRecordSeq = AtomicLong(0)
    private val bootRecords = ConcurrentLinkedQueue<WebViewBootRecord>()
    private const val MAX_BOOT_RECORDS = 240

    fun recordWebViewBootStage(
        hostType: String,
        hostId: String,
        stage: String,
        detail: String = "",
    ): WebViewBootRecord {
        val rec = WebViewBootRecord(
            seq = bootRecordSeq.incrementAndGet(),
            hostType = hostType,
            hostId = hostId,
            stage = stage,
            detail = detail,
        )
        bootRecords.offer(rec)
        while (bootRecords.size > MAX_BOOT_RECORDS) {
            bootRecords.poll()
        }
        appendLog(
            "info",
            "[webview-boot][#${rec.seq}][$hostType:$hostId][$stage] $detail",
        )
        return rec
    }

    fun getWebViewBootRecords(hostType: String? = null): List<WebViewBootRecord> {
        val all = bootRecords.toList()
        return if (hostType == null) all else all.filter { it.hostType == hostType }
    }

    fun clearWebViewBootRecords() {
        bootRecords.clear()
    }

    fun auxWebViewCount(): Int = auxWebViews.size
    fun handleJsLifecycleEvent(name: String, payloadJson: String = "{}") {
        when (name) {
            "runtime_imported" -> {
                recordWebViewBootStage("host-runtime", "main", "runtime_imported", payloadJson)
            }
            "script_ready" -> {
                recordWebViewBootStage("host-runtime", "main", "script_ready", payloadJson)
            }
            "panel_ready" -> {
                recordWebViewBootStage("panel", "aux", "panel_ready", payloadJson)
            }
            "ext_settings_loaded" -> {
                recordWebViewBootStage("ext-settings", "aux", "ext_settings_loaded", payloadJson)
            }
            "boot_complete" -> {
                _isBootReadyFlow.value = true
                bootCompleteAtMs = System.currentTimeMillis()
                recordWebViewBootStage("host-runtime", "main", "boot_complete", payloadJson)
                val totalMs = if (webviewCreateAtMs > 0L) (bootCompleteAtMs - webviewCreateAtMs) else -1L
                val firstByteMs = if (webviewCreateAtMs > 0L && indexFirstByteAtMs > 0L) (indexFirstByteAtMs - webviewCreateAtMs) else -1L
                val domMs = if (webviewCreateAtMs > 0L && pageFinishedAtMs > 0L) (pageFinishedAtMs - webviewCreateAtMs) else -1L
                appendLog(
                    "info",
                    "[perf] webview boot_complete: total=${totalMs}ms index_first_byte=${firstByteMs}ms dom_ready=${domMs}ms payload=$payloadJson",
                )
            }
            "mvu_ready" -> isMvuActive = true
            "mvu_error" -> isMvuActive = false
            // [v218.1] 面板渲染完成 → 主运行时补发 ST 的 RENDERED 事件。
            "panel_rendered" -> runCatching {
                val obj = JSONObject(payloadJson)
                val id = obj.optInt("messageId", -1)
                if (id >= 0) {
                    val evt = if (obj.optBoolean("isUser")) "user_message_rendered" else "character_message_rendered"
                    fireEvent(evt, "{\"args\":[$id]}")
                }
            }
        }
    }

    /** 发布 `/js` 执行结果到 UI 观察流（由桥回调触发）。 */
    fun publishJsResult(payloadJson: String) {
        runCatching {
            val obj = JSONObject(payloadJson)
            val ok = obj.optBoolean("ok")
            val raw = if (ok) obj.optString("value") else obj.optString("error")
            val text = if (raw.length > 400) raw.take(400) + "..." else raw
            _lastJsResult.value = JsResult(ok, text.ifBlank { "(empty)" }, ++jsResultSeq)
        }
    }


    /** 最近一次 `/js` 执行结果（供 UI 展示）。 */
    val lastJsResult: StateFlow<JsResult?> get() = _lastJsResult


    fun ensureStarted(context: Context) {
        val captured = live ?: return
        if (webView != null) return
        val ctx = context.applicationContext
        if (!TavernRuntimeAssets.isInstalled(ctx)) {
            synchronized(this) {
                if (assetLoadJob?.isActive != true) {
                    assetLoadJob = assetScope.launch {
                        try {
                            TavernRuntimeAssets.ensure(ctx)
                            ensureStarted(ctx)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            appendLog("error", "Tavern runtime assets unavailable: ${e.message ?: "download failed"}")
                        }
                    }
                }
            }
            return
        }
        mainHandler.post {
            if (live !== captured || webView != null) return@post
            runCatching { createWebView(ctx) }.onFailure { appendLog("error", "Cannot create runtime WebView") }
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    internal fun configureView(view: WebView) {
        with(view.settings) {
            javaScriptEnabled = true
            // Per-session variables are owned by TavernVariableStore, not shared origin storage.
            domStorageEnabled = false
            allowFileAccess = false
            allowContentAccess = false
            javaScriptCanOpenWindowsAutomatically = false
            setSupportMultipleWindows(false)
            mediaPlaybackRequiresUserGesture = true
            mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
            cacheMode = android.webkit.WebSettings.LOAD_NO_CACHE
            blockNetworkLoads = true
        }
    }

    private fun createWebView(context: Context) {
        val captured = live ?: return
        webviewCreateAtMs = System.currentTimeMillis()
        _isBootReadyFlow.value = false
        val wv = WebView(context)
        wv.isFocusable = false
        wv.isFocusableInTouchMode = false
        configureView(wv)
        wv.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse =
                if (live === captured) interceptAsset(request.url, request.requestHeaders) else notFound()

            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean = true

            override fun onPageFinished(view: WebView, url: String) {
                if (view !== webView || live !== captured || url != "${BASE_URL}index.html") return
                pageReady = true
                pageFinishedAtMs = System.currentTimeMillis()
                fireConversationEvent(captured.conversationId, "app_ready")
                fireConversationEvent(captured.conversationId, "active_conversation_changed",
                    buildJsonObject { put("conversation_id", captured.conversationId) }.toString())
            }

            override fun onRenderProcessGone(view: WebView, detail: android.webkit.RenderProcessGoneDetail?): Boolean {
                if (view === webView) {
                    webView = null
                    pageReady = false
                    _isBootReadyFlow.value = false
                    isMvuActive = false
                    cancelAllPendingOperations()
                    runCatching { view.destroy() }
                    bumpRendererGeneration()
                }
                return true
            }
        }
        wv.webChromeClient = RikkaWebChromeClient(context, sourceTag = "host-runtime")
        wv.addJavascriptInterface(TavernJsBridge(), "RikkaBridge")
        webView = wv
        wv.loadUrl("${BASE_URL}index.html")
    }

    internal fun interceptAsset(
        uri: Uri,
        @Suppress("UNUSED_PARAMETER") requestHeaders: Map<String, String>? = null,
    ): WebResourceResponse {
        val owner = live ?: return notFound()
        val ctx = appContext ?: return notFound()
        val path = uri.path?.takeIf(TavernResourceRoute::safePath) ?: return notFound()
        if (uri.scheme != "https" || uri.port !in listOf(-1, 443)) return notFound()
        if (uri.host != HOST && uri.host != "st.rikka.local") return interceptCdn(uri) ?: notFound()
        if (TavernResourceRoute.isExtension(path)) {
            val file = TavernResourceRoute.extension(extensionsBaseDir(ctx), path, owner.extensionFolders) ?: return notFound()
            return openFileResponse(file) ?: notFound()
        }
        if (path == "/version") return versionResponse()
        routeStCompat(path)?.let { return it }
        val asset = if (path.startsWith("/npm/")) "st-runtime/vendor$path" else path.trimStart('/')
        openAsset(asset)?.let { return it }
        val name = path.substringAfterLast('/')
        if (name.substringAfterLast('.').lowercase() in me.rerere.rikkahub.data.st.expressions.SpriteRepository.SUPPORTED_EXTENSIONS &&
            isSafeExtensionSegment(name)) {
            val file = me.rerere.rikkahub.data.st.expressions.SpriteRepository.resolveFile(
                ctx, owner.assistant.id, name.substringBeforeLast('.'))
            if (file != null && file.absoluteFile == file.canonicalFile) return openFileResponse(file) ?: notFound()
        }
        return notFound()
    }

    internal fun assetHeaders(assetPath: String, contentLength: Long? = null): Map<String, String> = buildMap {
        put("Cache-Control", "no-store")
        put("Access-Control-Allow-Origin", "*")
        put("Referrer-Policy", "no-referrer")
        if (assetPath.endsWith(".html", true)) {
            put("Content-Security-Policy", TAVERN_CSP)
        }
        if (contentLength != null && contentLength >= 0L) put("Content-Length", contentLength.toString())
    }

    internal const val TAVERN_CSP = "default-src 'none'; base-uri 'self'; script-src 'self' 'unsafe-inline' 'unsafe-eval' blob: " +
        "https://cdn.jsdelivr.net https://cdnjs.cloudflare.com https://unpkg.com https://esm.sh; " +
        "style-src 'self' 'unsafe-inline' blob:; img-src 'self' data: blob:; media-src 'self' data: blob:; " +
        "font-src 'self' data:; frame-src 'self' blob: data:; connect-src 'self' blob: data:; form-action 'none'; worker-src 'none'"

    private fun openAsset(assetPath: String): WebResourceResponse? {
        if (!TavernResourceRoute.bundled(assetPath)) return null
        val ctx = appContext ?: return null
        return try {
            if (assetPath.endsWith("index.html") && indexFirstByteAtMs == 0L) {
                indexFirstByteAtMs = System.currentTimeMillis()
            }
            if (assetPath.startsWith("st-runtime/")) {
                return openFileResponse(TavernRuntimeAssets.fileFor(ctx, assetPath) ?: return null)
            }
            val length = runCatching { ctx.assets.openFd(assetPath).use { it.length } }.getOrNull()
            val stream = ctx.assets.open(assetPath)
            WebResourceResponse(
                mimeOf(assetPath),
                null,
                200,
                "OK",
                assetHeaders(assetPath, length),
                stream,
            )
        } catch (_: Exception) {
            null
        }
    }

    /** 打开文件系统文件（命中返回 200 响应，未命中返回 null）。 */
    private fun openFileResponse(file: File): WebResourceResponse? {
        return try {
            val len = file.length().takeIf { it >= 0L }
            val stream = FileInputStream(file)
            WebResourceResponse(
                mimeOf(file.name),
                null,
                200,
                "OK",
                assetHeaders(file.name, len),
                stream,
            )
        } catch (_: Exception) {
            null
        }
    }

    /** ST 核心模块兼容 shim 路由（返回 null 表示该路径不属于兼容层，放行后续资产链路）。 */
    private fun routeStCompat(path: String): WebResourceResponse? {
        val shimPath = when {
            path == "/script.js" -> "st-runtime/st-compat/script.js"
            path == "/lib.js" -> "st-runtime/st-compat/lib.js"
            path == "/scripts/events.js" -> "st-runtime/vendor/st/events.js"
            path == "/scripts/eventemitter.js" -> "st-runtime/vendor/st/eventemitter.js"
            path.startsWith("/scripts/") -> {
                val rel = path.removePrefix("/scripts/")
                if (!isPlausibleStModulePath(rel)) return null
                // 根级文件（/script.js、/lib.js）不经 /scripts/ 暴露（对齐 ST 的真实布局，避免模块双实例）；
                // 其余未命中 st-compat 资源时由 openAsset 自然 404。
                if (rel == "script.js" || rel == "lib.js") return notFound()
                "st-runtime/st-compat/$rel"
            }
            else -> return null
        }
        return openAsset(shimPath) ?: run {
            appendLog("error", "[compat] 缺少 st-compat shim: $path → $shimPath（第三方扩展会整模块加载失败）")
            notFound()
        }
    }

    /** 兼容层路径形态校验：`xxx.js` 或 `a/b.js`（段字符白名单，防目录穿越）。 */
    private fun isPlausibleStModulePath(rel: String): Boolean {
        if (!rel.endsWith(".js")) return false
        val segs = rel.split('/')
        if (segs.isEmpty()) return false
        return segs.all { seg ->
            seg.isNotEmpty() && seg != "." && seg != ".." && seg.none { c ->
                !(c.isLetterOrDigit() || c == '_' || c == '-' || c == '.')
            }
        }
    }

    /**
     * jsDelivr CDN 本地化（卡脚本里的裸 `import 'https://cdn.jsdelivr.net/...'`）：
     * - /gh/<user>/<repo>@<ver>/<path> → vendor/gh/...
     * - /npm/<pkg>@<ver>/<path>        → vendor/npm/...（未命中时尝试去版本回退）
     * 未命中本地资产时返回 null 放行真实网络（在线可用，离线降级为加载失败）。
     */
    private fun interceptCdn(uri: Uri): WebResourceResponse? {
        val host = uri.host?.lowercase(Locale.ROOT) ?: return null
        val path = uri.path.orEmpty()
        val lowerPath = path.lowercase(Locale.ROOT)


        // 1) 拦截无 VPN 下导致 WebView 卡死 15~30s 的 Google Fonts / FontAwesome 等外网字体与样式表
        if (host in OFFLINE_FONT_AND_STYLE_HOSTS) {
            return emptyOfflineStyleOrFontResponse(lowerPath)
        }

        // 2) CDN 本地化优先匹配 vendor/
        if (host in CDN_HOSTS) {
            if (path.isNotEmpty()) {
                openAsset("st-runtime/vendor$path")?.let { return it }
                deversionNpm(path)?.let { de ->
                    openAsset("st-runtime/vendor$de")?.let { return it }
                }
                // 针对 cdnjs / bootcdn / unpkg / jsdelivr 常见库文件名映射到内置 vendor/lib/
                val fileName = lowerPath.substringAfterLast('/')
                when {
                    fileName.startsWith("jquery") && fileName.endsWith(".js") ->
                        openAsset("st-runtime/vendor/lib/jquery-3.5.1.min.js")?.let { return it }
                    fileName.startsWith("lodash") && fileName.endsWith(".js") ->
                        openAsset("st-runtime/vendor/lib/lodash.min.js")?.let { return it }
                    fileName.startsWith("toastr") && fileName.endsWith(".js") ->
                        openAsset("st-runtime/vendor/lib/toastr.min.js")?.let { return it }
                    fileName.startsWith("select2") && fileName.endsWith(".js") ->
                        openAsset("st-runtime/vendor/lib/select2.min.js")?.let { return it }
                    fileName.startsWith("select2") && fileName.endsWith(".css") ->
                        openAsset("st-runtime/vendor/lib/select2.min.css")?.let { return it }
                    fileName.startsWith("katex") && fileName.endsWith(".js") ->
                        openAsset("st-runtime/vendor/katex/katex.min.js")?.let { return it }
                    fileName.startsWith("katex") && fileName.endsWith(".css") ->
                        openAsset("st-runtime/vendor/katex/katex.min.css")?.let { return it }
                    (fileName.contains("font-awesome") || fileName.contains("fontawesome") || fileName.endsWith(".css") || fileName.endsWith(".woff2") || fileName.endsWith(".woff") || fileName.endsWith(".ttf")) ->
                        return emptyOfflineStyleOrFontResponse(lowerPath)
                }
            }
        }
        return null
    }

    private fun emptyOfflineStyleOrFontResponse(lowerPath: String): WebResourceResponse {
        val isFont = lowerPath.endsWith(".woff2") || lowerPath.endsWith(".woff") || lowerPath.endsWith(".ttf") || lowerPath.endsWith(".otf")
        val mime = if (isFont) "font/woff2" else "text/css"
        val bytes = if (isFont) ByteArray(0) else "/* offline css shim */".toByteArray(Charsets.UTF_8)
        return WebResourceResponse(
            mime,
            "utf-8",
            200,
            "OK",
            mapOf(
                "Access-Control-Allow-Origin" to "*",
                "Cache-Control" to "max-age=86400",
            ),
            bytes.inputStream(),
        )
    }

    /** /npm/name@1.2.3/rest → /npm/name/rest（兼容 scoped 包名 @scope/name@1.2.3）。 */
    private fun deversionNpm(path: String): String? {
        if (!path.startsWith("/npm/")) return null
        val m = Regex("^/npm/((?:@[^/]+/)?[^/@]+)@[^/]+(.*)$").find(path) ?: return null
        return "/npm/${m.groupValues[1]}${m.groupValues[2]}"
    }

    private fun notFound(): WebResourceResponse =
        WebResourceResponse("text/plain", "utf-8", 404, "Not Found", emptyMap(), null)

    private fun versionResponse(): WebResourceResponse {
        val body = org.json.JSONObject().apply {
            put("agent", "SillyTavern:$TAVERN_ST_COMPAT_VERSION:rikkaST")
            put("pkgVersion", TAVERN_ST_COMPAT_VERSION)
            put("gitRevision", org.json.JSONObject.NULL)
            put("gitBranch", org.json.JSONObject.NULL)
            put("commitDate", org.json.JSONObject.NULL)
            put("isLatest", true)
        }.toString()
        return WebResourceResponse(
            "application/json",
            "utf-8",
            200,
            "OK",
            mapOf(
                "Access-Control-Allow-Origin" to "*",
                "Cache-Control" to "no-cache",
            ),
            body.byteInputStream(Charsets.UTF_8),
        )
    }

    internal fun mimeOf(path: String): String {
        val clean = path.substringBefore('?').substringBefore('#').trim().lowercase(Locale.ROOT)
        return when {
            clean.endsWith(".html") || clean.endsWith(".htm") -> "text/html"
            clean.endsWith(".js") || clean.endsWith(".mjs") || clean.endsWith("+esm") -> "application/javascript"
            clean.endsWith(".css") -> "text/css"
            clean.endsWith(".json") || clean.endsWith(".map") -> "application/json"
            clean.endsWith(".wasm") -> "application/wasm"
            clean.endsWith(".png") -> "image/png"
            clean.endsWith(".jpg") || clean.endsWith(".jpeg") -> "image/jpeg"
            clean.endsWith(".webp") -> "image/webp"
            clean.endsWith(".gif") -> "image/gif"
            clean.endsWith(".svg") -> "image/svg+xml"
            clean.endsWith(".avif") -> "image/avif"
            clean.endsWith(".bmp") -> "image/bmp"
            clean.endsWith(".ico") -> "image/x-icon"
            clean.endsWith(".woff2") -> "font/woff2"
            clean.endsWith(".woff") -> "font/woff"
            clean.endsWith(".ttf") -> "font/ttf"
            clean.endsWith(".otf") -> "font/otf"
            clean.endsWith(".mp3") -> "audio/mpeg"
            clean.endsWith(".wav") -> "audio/wav"
            clean.endsWith(".ogg") -> "audio/ogg"
            clean.endsWith(".mp4") -> "video/mp4"
            clean.endsWith(".webm") -> "video/webm"
            clean.endsWith(".xml") -> "application/xml"
            clean.endsWith(".txt") -> "text/plain"
            else -> "application/octet-stream"
        }
    }

    /**
     * [v228 S1] `/version` 上报的 ST 兼容版本号（**能力闸门口径，不是 rikkaST 自身版本**）。
     * 改动它 = 一次性切换所有下游扩展的能力分支，必须同步改 `assets/st-runtime/runtime.js` 的
     * `TAVERN_ST_COMPAT_VERSION`，并更新 `notes/recon-version-gate-20261008.md` §4 的判据。
     */
    const val TAVERN_ST_COMPAT_VERSION = "1.19.0"

    // ==================== 执行 / 事件 ====================


    fun eval(script: String, callback: ((String) -> Unit)? = null) {
        val captured = live ?: return
        val target = webView ?: return
        mainHandler.post {
            if (live !== captured || webView !== target) return@post
            target.evaluateJavascript(script) { value -> if (live === captured) callback?.invoke(value ?: "null") }
        }
    }

    fun fireConversationEvent(conversationId: String, name: String, payloadJson: String = "{}") {
        val owner = live ?: return
        if (conversationId != owner.conversationId) return
        val payload = runCatching { parseBoundedJson(payloadJson) }.getOrNull() ?: return
        val target = webView ?: return
        mainHandler.post {
            if (live !== owner || target !== webView) return@post
            target.evaluateJavascript("window.__rikkaEmit && window.__rikkaEmit(${JSONObject.quote(name)}, $payload);", null)
        }
    }

    private fun fireEvent(name: String, payloadJson: String) =
        activeConversationId?.let { fireConversationEvent(it, name, payloadJson) }

    /** 在运行时（WebView）中执行一段 JS 脚本（/js 命令）。结果经 emitEvent("js_result") 异步回传。 */
    fun runScript(code: String) {
        eval("window.__rikkaRunScript && window.__rikkaRunScript(${JSONObject.quote(code)});")
    }

    /** 手动重载 MVU（v182 C2：错误 toast / 命令入口调用），复用 JS 侧 __rikkaMvuReload。 */
    fun reloadMvu() {
        eval("window.__rikkaMvuReload && window.__rikkaMvuReload();")
    }

    /** 脚本按钮点击派发（UI → JS）：经 __rikkaButtonHub.fire 触发脚本侧按钮事件。 */
    fun fireScriptButton(button: TavernScriptButton) {
        val sid = JSONObject.quote(button.scriptId)
        val name = JSONObject.quote(button.name)
        broadcast("window.__rikkaButtonHub && window.__rikkaButtonHub.fire && window.__rikkaButtonHub.fire($sid, $name);")
    }

    /**
     * EJS 批量渲染（发送前，ST-Prompt-Template 语义）：
     * 挂起等待运行时 JS 回调（RikkaBridge.onEjsResult）；超时/未就绪返回 null（调用方保留原文）。
     */
    /**
     * [v234 S2] 函数宏批量执行（Kotlin → JS）：requestsJson = [{id, name, nonce}, ...]，
     * JS 侧调 MacrosParser 函数宏并经 onMacrosResult 回传 [{id, value}, ...]；超时/未就绪返回 null。
     */
    suspend fun runMacrosBatch(requestsJson: String, timeoutMs: Long = 10_000): List<Pair<Int, String>>? {
        if (isInJavaBridgeCall()) return null
        val wv = webView ?: return null
        val seq = macrosSeqCounter.incrementAndGet()
        val deferred = CompletableDeferred<String>()
        pendingMacros[seq] = deferred
        mainHandler.post {
            if (wv !== webView) return@post
            wv.evaluateJavascript(
                "window.__rikkaEvalMacrosBatch && window.__rikkaEvalMacrosBatch($seq, ${JSONObject.quote(requestsJson)});",
                null,
            )
        }
        return try {
            val raw = withTimeoutOrNull(timeoutMs) { deferred.await() }
            if (raw == null) {
                appendLog("warn", "[macros] batch timeout after ${timeoutMs}ms")
                null
            } else {
                runCatching {
                    val arr = org.json.JSONArray(raw)
                    (0 until arr.length()).map { i ->
                        val o = arr.optJSONObject(i) ?: org.json.JSONObject()
                        Pair(o.optInt("id", -1), o.optString("value", ""))
                    }
                }.getOrElse { e ->
                    appendLog("error", "[macros] decode failed: ${e.message}")
                    null
                }
            }
        } finally {
            pendingMacros.remove(seq)
        }
    }

    suspend fun renderEjsBatch(texts: List<String>, timeoutMs: Long = 10_000): List<String>? {
        if (texts.isEmpty()) return texts
        if (isInJavaBridgeCall()) return null
        val wv = webView ?: return null
        val seq = ejsSeqCounter.incrementAndGet()
        val textsArray = org.json.JSONArray()
        texts.forEach { textsArray.put(it) }
        val deferred = CompletableDeferred<String>()
        pendingEjs[seq] = deferred
        mainHandler.post {
            if (wv !== webView) return@post
            wv.evaluateJavascript(
                "window.__rikkaEvalEjsBatch && window.__rikkaEvalEjsBatch($seq, ${JSONObject.quote(textsArray.toString())});",
                null,
            )
        }
        return try {
            val raw = withTimeoutOrNull(timeoutMs) { deferred.await() }
            if (raw == null) {
                appendLog("warn", "[ejs] render timeout after ${timeoutMs}ms")
                null
            } else {
                runCatching { json.decodeFromString<List<String>>(raw) }.getOrElse { e ->
                    appendLog("error", "[ejs] decode failed: ${e.message}")
                    null
                }
            }
        } finally {
            pendingEjs.remove(seq)
        }
    }

    /**
     * [v211] 生成前钩子（ST CHAT_COMPLETION_SETTINGS_READY 语义）：
     * 把最终 messages 交给运行时 WebView，让扩展（ST-PT 的 EJS 模板 / MVU 的 <UpdateVariable> 剥离）
     * 就地改写，返回改写后的 JSON 数组；超时 / WebView 未就绪 / 无监听器返回 null（调用方保留原文，零开销直通）。
     *
     * JS 侧契约：window.__rikkaRunGenerationHooks(seq, messagesJson) -> JSON 字符串 | null
     * 回调：RikkaBridge.onGenerationHooksResult(seq, json)
     */
    suspend fun runGenerationHooks(messagesJson: String, timeoutMs: Long = 15_000): String? {
        if (isInJavaBridgeCall()) return null
        val wv = webView ?: return null
        if (!pageReady) return null
        val seq = genHookSeqCounter.incrementAndGet()
        val deferred = CompletableDeferred<String>()
        pendingGenHooks[seq] = deferred
        val seqArg = seq.toString()
        val jsonArg = JSONObject.quote(messagesJson)
        mainHandler.post {
            // [P0 修复] 双保险：JS 侧 async 函数内部已保证任何分支都回调 settle()（见 runtime.js），
            // 这里再兜住「函数不存在 / 同步抛异常 / 返回 rejected Promise」三种失效模式。
            // 旧实现只写 `window.__rikkaRunGenerationHooks && ...`：函数缺失时静默什么都不做，
            // 宿主必然空等满 15 秒超时，表现为「点发送后转圈、上游收不到请求」。
            runCatching {
                wv.evaluateJavascript(
                    "(function(){" +
                        "var done=function(v){try{if(window.RikkaBridge&&window.RikkaBridge.onGenerationHooksResult)" +
                        "window.RikkaBridge.onGenerationHooksResult($seqArg,v);}catch(e){}};" +
                        "try{" +
                        "if(typeof window.__rikkaRunGenerationHooks!=='function'){done('null');return;}" +
                        "var r=window.__rikkaRunGenerationHooks($seqArg,$jsonArg);" +
                        "if(r&&typeof r.then==='function'){r.catch(function(e){done('null');});}" +
                        "}catch(e){done('null');}" +
                        "})()",
                    null,
                )
            }.onFailure {
                pendingGenHooks.remove(seq)?.complete("null")
            }
        }
        return try {
            val raw = withTimeoutOrNull(timeoutMs) { deferred.await() }
            if (raw == null) {
                appendLog("warn", "[gen-hooks] timeout after ${timeoutMs}ms (seq=$seq)")
                null
            } else {
                runCatching { parseBoundedJson(raw).jsonPrimitive.content }
                    .getOrNull()
                    ?.takeIf { it != "null" && it.isNotBlank() }
            }
        } finally {
            pendingGenHooks.remove(seq)
        }
    }

    /** 查询 MVU 状态（JSON 文本回调）。 */
    fun queryMvuStatus(callback: (String) -> Unit) {
        eval("window.__rikkaMvuStatus ? JSON.stringify(window.__rikkaMvuStatus()) : '{}'") { raw ->
            val text = runCatching { parseBoundedJson(raw).jsonPrimitive.content }.getOrDefault(raw)
            callback(text)
        }
    }

    /**
     * 调用 WebView `window.__rikkaExecuteJsSlashCommand` 执行通过 `SlashCommandParser.addCommandObject` 注册的 JS 扩展斜杠命令。
     * @return 若 JS 侧已注册该命令则返回执行结果字符串；若未注册或 WebView 未就绪则返回 `null`。
     */
    suspend fun executeJsSlashCommand(
        name: String,
        namedArgs: Map<String, String>,
        unnamedArgs: String,
        pipe: String = "",
        timeoutMs: Long = 5_000L,
    ): String? {
        if (isInJavaBridgeCall()) return null
        if (!hasJsSlashCommand(name)) return null
        val wv = webView ?: return null
        if (!pageReady) return null
        val seq = slashSeqCounter.incrementAndGet()
        val deferred = CompletableDeferred<String>()
        pendingSlash[seq] = deferred
        val namedObj = JSONObject()
        namedArgs.forEach { (k, v) -> namedObj.put(k, v) }
        val namedJsonQuoted = JSONObject.quote(namedObj.toString())
        val nameQuoted = JSONObject.quote(name)
        val unnamedQuoted = JSONObject.quote(unnamedArgs)
        val pipeQuoted = JSONObject.quote(pipe)
        mainHandler.post {
            if (wv !== webView) return@post
            runCatching {
                wv.evaluateJavascript(
                    "if (window.__rikkaExecuteJsSlashCommand) { window.__rikkaExecuteJsSlashCommand($nameQuoted, $namedJsonQuoted, $unnamedQuoted, $pipeQuoted, $seq); } else if (window.RikkaBridge && window.RikkaBridge.onSlashResult) { window.RikkaBridge.onSlashResult($seq, '{\"found\":false}'); }",
                    null,
                )
            }.onFailure {
                pendingSlash.remove(seq)?.complete("{\"found\":false}")
            }
        }
        return try {
            val raw = withTimeoutOrNull(timeoutMs) { deferred.await() } ?: return null
            val obj = JSONObject(raw)
            if (obj.optBoolean("found", false)) {
                obj.optString("value", "")
            } else {
                null
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        } finally {
            pendingSlash.remove(seq)
        }
    }


    private fun parseBoundedJson(value: String): kotlinx.serialization.json.JsonElement =
        me.rerere.rikkahub.data.st.preset.readTavernJson(value.byteInputStream())

    /** No persistent logging of imported JS or conversation content. */
    fun appendLog(level: String, message: String) {
        if (host == null) return
        logs.offer(level.take(16) + ": " + message.take(320))
        while (logs.size > MAX_LOGS) logs.poll()
    }

    @Keep
    class TavernJsBridge {
        private val captured = live
        private val owner: Host? get() = captured?.takeIf { it === live }
        private val conversationKey get() = owner?.conversationId
        private val activeAssistantId get() = owner?.assistant?.id?.toString()
        @JavascriptInterface fun getVersion(): String = TAVERN_ST_COMPAT_VERSION
        @JavascriptInterface fun getActiveConversationId(): String = conversationKey.orEmpty()
        @JavascriptInterface fun getChatJson(): String = owner?.chatJson?.invoke() ?: "[]"
        @JavascriptInterface fun getTavernScriptsJson(): String = owner?.scripts ?: "{}"
        @JavascriptInterface fun getLorebookJson(name: String): String = owner?.lorebook?.invoke(name) ?: "{}"
        @JavascriptInterface fun getCharacterJson(): String = owner?.character ?: "{}"
        @JavascriptInterface fun getWorldNamesJson(): String = owner?.worldNames ?: "{}"
        @JavascriptInterface fun getThirdPartyExtensionsJson(): String = owner?.extensions ?: "[]"
        @JavascriptInterface fun getAllThirdPartyExtensionsJson(): String = getThirdPartyExtensionsJson()
        @JavascriptInterface fun getThirdPartySettingsJson(): String = owner?.extensionSettings?.invoke() ?: "{}"
        @JavascriptInterface fun saveThirdPartySettings(jsonText: String) {
            if (jsonText.length > 512 * 1024) return
            if (runCatching { parseBoundedJson(jsonText) }.getOrNull() is JsonObject) {
                owner?.saveExtensionSettings?.invoke(jsonText)
            }
        }

        @JavascriptInterface fun log(level: String, message: String) {
            if (owner != null) appendLog(level, message)
        }

        /** ST `chat_metadata`（含 variables）。 */
        @JavascriptInterface
        fun getChatMetadataJson(): String {
            val id = conversationKey ?: return "{}"
            return buildJsonObject {
                put("variables", TavernVariableStore.getChat(id))
            }.toString()
        }

        /** ST `extension_settings`（含 variables.global）。 */
        @JavascriptInterface
        fun getSettingsJson(): String {
            if (owner == null) return "{}"
            return buildJsonObject {
                put(
                    "variables",
                    buildJsonObject {
                        put("global", TavernVariableStore.getGlobal())
                    },
                )
            }.toString()
        }

        /** 消息级变量（JSR `chat[i].variables[swipe]`）：数组套数组，索引对齐消息数组。 */
        @JavascriptInterface
        fun getMessageVariablesJson(): String {
            val id = conversationKey ?: return "[]"
            val current = owner ?: return "[]"
            return TavernVariableStore.projectMessageVars(id, current.messageIds(), current.initialVariables).toString()
        }

        @JavascriptInterface
        fun replaceMessageVariables(data: String): Boolean {
            if (owner == null || data.length > 1024 * 1024) return false
            val id = conversationKey ?: return false
            return runCatching {
                val current = owner ?: return false
                val values = parseBoundedJson(data) as? JsonArray ?: return false
                TavernVariableStore.updateProjectedMessageVars(id, current.messageIds(), values)
                true
            }.getOrDefault(false)
        }

        /** JSR `replaceVariables(..., {type:'chat'})` 的持久化落点。 */
        @JavascriptInterface
        fun replaceChatVariables(data: String): Boolean {
            if (owner == null || data.length > 1024 * 1024) return false
            val id = conversationKey ?: return false
            return runCatching {
                val obj = json.decodeFromString(JsonObject.serializer(), data)
                TavernVariableStore.replaceChat(id, obj)
                true
            }.getOrDefault(false)
        }

        /** JSR `replaceVariables(..., {type:'global'})` 的持久化落点。 */
        @JavascriptInterface
        fun replaceGlobalVariables(data: String): Boolean {
            if (owner == null || data.length > 1024 * 1024) return false
            return runCatching {
                val obj = json.decodeFromString(JsonObject.serializer(), data)
                TavernVariableStore.replaceGlobal(obj)
                true
            }.getOrDefault(false)
        }


        @JavascriptInterface
        fun triggerSlash(script: String): String {
            if (script.length > 8192) return ""
            val runner = owner?.slash ?: return ""
            val prevInBridge = inJavaBridgeCall.get() == true
            inJavaBridgeCall.set(true)
            activeJavaBridgeBlockingCalls.incrementAndGet()
            return try {
                runner.invoke(script)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                appendLog("error", "[slash] triggerSlash failed: ${e.message}")
                "(slash error: ${e.message})"
            } finally {
                activeJavaBridgeBlockingCalls.decrementAndGet()
                inJavaBridgeCall.set(prevInBridge)
            }
        }

        /** 读取 `character` / `preset` / `script` 等独立作用域变量 JSON。 */
        @JavascriptInterface
        fun getScopedVariablesJson(scopeKey: String): String {
            if (owner == null || scopeKey.isBlank() || scopeKey.length > 256) return "{}"
            return TavernVariableStore.getScoped("$activeAssistantId/$scopeKey").toString()
        }

        /** 写入 `character` / `preset` / `script` 等独立作用域变量 JSON。 */
        @JavascriptInterface
        fun replaceScopedVariables(scopeKey: String, data: String): Boolean {
            if (owner == null || data.length > 1024 * 1024) return false
            if (owner == null || scopeKey.isBlank() || scopeKey.length > 256) return false
            return runCatching {
                val obj = json.decodeFromString(JsonObject.serializer(), data)
                TavernVariableStore.replaceScoped("$activeAssistantId/$scopeKey", obj)
                true
            }.getOrDefault(false)
        }

        /** JS `SlashCommandParser` 自定义命令执行结果回传（JS → Kotlin）。 */
        @JavascriptInterface
        fun onSlashResult(seq: Long, jsonRes: String) {
            try {
                pendingSlash.remove(seq)?.complete(jsonRes)
            } catch (e: Exception) {
                appendLog("error", "[slash-js] onSlashResult failed: ${e.message}")
            }
        }

        @JavascriptInterface
        fun injectPrompts(jsonText: String): Boolean {
            if (owner == null || jsonText.length > 1024 * 1024) return false
            val conversationId = conversationKey ?: return false
            return runCatching {
                val arr = parseBoundedJson(jsonText) as? JsonArray ?: return false
                val prompts = arr.mapNotNull { element ->
                    val obj = element as? JsonObject ?: return@mapNotNull null
                    val id = obj["id"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                    if (id.isEmpty()) return@mapNotNull null
                    InjectedPromptStore.InjectedPrompt(
                        id = id,
                        position = obj["position"]?.jsonPrimitive?.contentOrNull?.trim()?.lowercase()
                            ?.takeIf { it == "none" } ?: "in_chat",
                        depth = obj["depth"]?.jsonPrimitive?.contentOrNull?.trim()?.toIntOrNull()
                            ?.coerceAtLeast(0) ?: 0,
                        role = obj["role"]?.jsonPrimitive?.contentOrNull?.trim()?.lowercase() ?: "system",
                        content = obj["content"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                        shouldScan = obj["shouldScan"]?.jsonPrimitive?.contentOrNull?.trim()
                            ?.equals("true", ignoreCase = true) == true,
                        once = obj["once"]?.jsonPrimitive?.contentOrNull?.trim()
                            ?.equals("true", ignoreCase = true) == true,
                        hasFilter = obj["hasFilter"]?.jsonPrimitive?.contentOrNull?.trim()
                            ?.equals("true", ignoreCase = true) == true,
                        filterPassed = obj["filterPassed"]?.jsonPrimitive?.contentOrNull?.trim()
                            ?.let { !it.equals("false", ignoreCase = true) } ?: true,
                    )
                }
                InjectedPromptStore.inject(conversationId, prompts)
                appendLog("info", "[jsr] injectPrompts n=${prompts.size}")
                true
            }.getOrDefault(false)
        }

        /**
         * JSR `injectPrompts` 动态 `filter` 回调求值结果同步：`{"id1": true, "id2": false}`。
         */
        @JavascriptInterface
        fun updateInjectFilterResults(resultsJson: String): Boolean {
            val conversationId = conversationKey ?: return false
            return runCatching {
                val obj = parseBoundedJson(resultsJson) as? JsonObject ?: return false
                val map = mutableMapOf<String, Boolean>()
                obj.forEach { (k, v) ->
                    val b = (v as? JsonPrimitive)?.contentOrNull?.trim()?.equals("true", ignoreCase = true) == true
                    map[k] = b
                }
                InjectedPromptStore.updateFilterResults(conversationId, map)
                true
            }.getOrDefault(false)
        }

        /** [v241] JSR `uninjectPrompts(ids)`：按 id 移除注入（载荷 = id 字符串数组 JSON）。 */
        @JavascriptInterface
        fun uninjectPrompts(idsJson: String): Boolean {
            val conversationId = conversationKey ?: return false
            return runCatching {
                val arr = parseBoundedJson(idsJson) as? JsonArray ?: return false
                val ids = arr.mapNotNull {
                    (it as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf { id -> id.isNotEmpty() }
                }
                InjectedPromptStore.uninject(conversationId, ids)
                true
            }.getOrDefault(false)
        }

        @JavascriptInterface
        fun saveChat() {
            if (owner != null) TavernVariableStore.flushNow()
        }


        @JavascriptInterface fun updateChatMessages(jsonText: String): Boolean =
            jsonText.length <= 256 * 1024 && owner?.proposeChanges?.invoke(jsonText) == true

        @JavascriptInterface fun sendUserMessage(text: String): Boolean =
            text.isNotBlank() && text.length <= 32768 && owner?.proposeMessage?.invoke(text) == true

        @JavascriptInterface fun panelCommand(payloadJson: String): Boolean {
            if (owner == null || payloadJson.length > 64 * 1024) return false
            val obj = runCatching { JSONObject(payloadJson) }.getOrNull() ?: return false
            val id = obj.optString("requestId").take(100).ifBlank { return false }
            val result = when (obj.optString("kind")) {
                "send_message", "send_as_user" -> sendUserMessage(obj.optString("text")).toString()
                "slash", "trigger_slash" -> triggerSlash(obj.optString("script"))
                else -> return false
            }
            val ack = JSONObject().put("requestId", id).put("ok", result != "false").put("result", result)
            if (owner != null) broadcast("window.__rikkaPanelCommandResult?.(${JSONObject.quote(id)}, ${JSONObject.quote(ack.toString())});")
            return true
        }

        @JavascriptInterface fun emitHostEvent(name: String, payloadJson: String) {
            val id = conversationKey ?: return
            if (name.length <= 128 && payloadJson.length <= 256 * 1024) fireConversationEvent(id, name, payloadJson)
        }

        @JavascriptInterface
        fun saveMetadataDebounced() = saveChat()

        @JavascriptInterface
        fun saveSettingsDebounced() {
            TavernVariableStore.flushNow()
        }

        /** JS 侧事件上抛（script_ready / variable_updated / mvu_ready…）。 */
        @JavascriptInterface
        fun emitEvent(name: String, payloadJson: String) {
            if (owner == null || payloadJson.length > 512 * 1024) return
            if (name == "macros_updated") {
                try {
                    val obj = org.json.JSONObject(payloadJson)
                    val out = LinkedHashMap<String, Pair<String, String>>()
                    for (key in obj.keys()) {
                        val e = obj.optJSONObject(key) ?: continue
                        out[key] = Pair(e.optString("type"), e.optString("value"))
                    }
                    macrosRegistry.set(out)
                } catch (e: Exception) {
                    appendLog("error", "[macros] snapshot parse failed: ${e.message}")
                }
            } else if (name == "js_slash_commands_updated") {
                try {
                    val arr = org.json.JSONArray(payloadJson)
                    val names = mutableListOf<String>()
                    for (i in 0 until arr.length()) {
                        val cmdName = arr.optString(i, "").trim().lowercase()
                        if (cmdName.isNotEmpty()) names.add(cmdName)
                    }
                    updateRegisteredJsSlashCommands(names)
                } catch (e: Exception) {
                    appendLog("error", "[slash] js_slash_commands_updated parse failed: ${e.message}")
                }
            }
            handleJsLifecycleEvent(name, payloadJson)
            if (name == "js_result") publishJsResult(payloadJson)
        }

        /** 轻量变量宏（getvar/getglobalvar/setvar）——第一版在 JS 侧做，Kotlin 提供数据。 */
        @JavascriptInterface
        fun getLocalVariableJson(): String {
            val id = conversationKey ?: return "{}"
            return TavernVariableStore.getChat(id).toString()
        }

        @JavascriptInterface
        fun getGlobalVariableJson(): String {
            if (owner == null) return "{}"
            return TavernVariableStore.getGlobal().toString()
        }
        /** 脚本按钮上报（JSR 语义）：JS 侧按钮集/可见性变更时推送。 */
        @JavascriptInterface
        fun onScriptButtons(json: String) {
            if (owner == null || json.length > 65536) return
            try {
                val arr = org.json.JSONArray(json)
                val list = ArrayList<TavernScriptButton>(arr.length())
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val name = obj.optString("name", "")
                    if (name.isEmpty()) continue
                    list.add(
                        TavernScriptButton(
                            scriptId = obj.optString("scriptId", ""),
                            scriptName = obj.optString("scriptName", ""),
                            name = name,
                            event = obj.optString("event", ""),
                        )
                    )
                }
                scriptButtonsFlow.value = list.take(50)
                appendLog("debug", "[buttons] onScriptButtons ok: n=${list.size} [${list.joinToString(",") { it.scriptId + ":" + it.name }}]")
            } catch (e: Exception) {
                appendLog("error", "[buttons] onScriptButtons parse failed: ${e.message}")
            }
        }

        /** EJS 批量渲染结果回传（JS → Kotlin；完成对应 seq 的挂起等待）。 */
        @JavascriptInterface
        fun onEjsResult(seq: Long, jsonRes: String) {
            try {
                pendingEjs.remove(seq)?.complete(jsonRes)
            } catch (e: Exception) {
                appendLog("error", "[ejs] onEjsResult failed: ${e.message}")
            }
        }

        /** [v234 S2] 函数宏批量执行结果回传（JS → Kotlin）。 */
        @JavascriptInterface
        fun onMacrosResult(seq: Long, jsonRes: String) {
            try {
                pendingMacros.remove(seq)?.complete(jsonRes)
            } catch (e: Exception) {
                appendLog("error", "[macros] onMacrosResult failed: ${e.message}")
            }
        }

        /** [v211] 生成管线钩子结果回传（JS → Kotlin；完成对应 seq 的挂起等待）。 */
        @JavascriptInterface
        fun onGenerationHooksResult(seq: Long, jsonRes: String) {
            try {
                pendingGenHooks.remove(seq)?.complete(jsonRes)
            } catch (e: Exception) {
                appendLog("error", "[gen-hooks] onGenerationHooksResult failed: ${e.message}")
            }
        }

        /** 动态注入提示词异步 filter 求值完成回调（JS → Kotlin）。 */
        @JavascriptInterface
        fun onInjectFiltersEvaluated(seq: Long) {
            try {
                pendingFilterEvals.remove(seq)?.complete(Unit)
            } catch (_: Exception) {
            }
        }

        @JavascriptInterface
        fun onMessageFormatterHooksChanged(active: Boolean) {
            if (owner == null) return
            updateMessageFormatterHooksState(active)
        }

        @JavascriptInterface
        fun onMessageFormatterStageResult(seq: Long, resultText: String) {
            try {
                pendingFormatterStages.remove(seq)?.complete(resultText)
            } catch (_: Exception) {
            }
        }

        @JavascriptInterface
        fun nodePluginHttpRequestAsync(
            reqId: String,
            method: String,
            pathWithQuery: String,
            headersJson: String,
            body: String,
        ) {
            val session = owner ?: return
            if (!session.nodeEnabled()) return
            TavernNodeServiceManager.dispatchPluginHttpRequestAsync(
                reqId = "${session.conversationId}/$reqId",
                method = method,
                pathWithQuery = pathWithQuery,
                headersJson = headersJson,
                body = body,
                assistantId = activeAssistantId,
                conversationId = conversationKey,
            ) { respJson ->
                if (owner === session) eval(
                    "window.__rikkaNodeHttpCallback && window.__rikkaNodeHttpCallback(" +
                        JSONObject.quote(reqId) + "," +
                        JSONObject.quote(respJson) + ");",
                )
            }
        }

        @JavascriptInterface
        fun nodePluginHttpAbort(reqId: String) {
            if (owner != null) TavernNodeServiceManager.abortPluginHttpRequest("$conversationKey/$reqId")
        }

        /**
         * [ST 1.19 P0] JS `substituteParams` / `substituteParamsExtended` 同步宏桥：
         * 直接调用 Kotlin 原生 `MacroEngine.evaluate`，支持全部 82+ 具名宏与 `TavernVariableStore` 读写。
         */
        @JavascriptInterface
        fun substituteParams(text: String, contextJson: String = "{}"): String {
            if (owner == null || text.length > 65536) return text
            return evaluateMacrosFromJs(text, contextJson)
        }

        /**
         * [ST 1.19 P0] JS `getWorldInfoPrompt` 同步世界书扫描桥（只读，不修改粘性/冷却状态）。
         */
        @JavascriptInterface
        fun getWorldInfoPrompt(
            chatJson: String,
            maxContext: Int,
            isDryRun: Boolean,
            globalScanDataJson: String,
        ): String {
            if (owner == null || chatJson.length > 1024 * 1024) return "{}"
            return evaluateWorldInfoFromJs(
                chatJson = chatJson,
                maxContext = maxContext,
                isDryRun = isDryRun,
                globalScanDataJson = globalScanDataJson,
            )
        }

        /**
         * [ST 1.19 P0] JS `checkWorldInfo` 同步世界书激活检查桥（返回完整 8 键 + found + allActivatedEntries JSON）。
         */
        @JavascriptInterface
        fun checkWorldInfo(
            chatJson: String,
            maxContext: Int,
            isDryRun: Boolean,
            globalScanDataJson: String,
        ): String {
            if (owner == null || chatJson.length > 1024 * 1024) return "{}"
            return evaluateWorldInfoFromJs(
                chatJson = chatJson,
                maxContext = maxContext,
                isDryRun = isDryRun,
                globalScanDataJson = globalScanDataJson,
            )
        }
    }

    /**
     * 供 JS 桥与单元测试直接调用的同步宏展开实现。
     */
    internal fun evaluateMacrosFromJs(text: String, contextJson: String = "{}"): String {
        if (text.isEmpty() || (!text.contains("{{") && !text.contains("<USER>", ignoreCase = true) && !text.contains("<CHAR>", ignoreCase = true) && !text.contains("<BOT>", ignoreCase = true))) {
            return text
        }
        return runCatching {
            me.rerere.rikkahub.data.st.macro.MacroDefinitions.registerAll()
            val ctxObj = runCatching { JSONObject(contextJson.ifBlank { "{}" }) }.getOrNull()
            val ast = activeAssistant
            val tav = ast?.tavernData
            val userName = ctxObj?.optString("name1", "")?.takeIf { it.isNotEmpty() } ?: "User"
            val charName = ctxObj?.optString("name2", "")?.takeIf { it.isNotEmpty() }
                ?: tav?.nickname?.takeIf { it.isNotBlank() }
                ?: ast?.name?.takeIf { it.isNotBlank() }
                ?: "Assistant"
            val groupName = ctxObj?.optString("group", "")?.takeIf { it.isNotEmpty() } ?: ""
            val originalText = ctxObj?.optString("original", "")
            val convId = activeConversationId
            val localStore = object : me.rerere.rikkahub.data.st.macro.MacroVariableStore {
                private val key = convId ?: "__st_js_local__"
                override fun get(name: String): String? = TavernVariableStore.macroGet(key, name)
                override fun has(name: String): Boolean = TavernVariableStore.macroHas(key, name)
                override fun set(name: String, value: String) = TavernVariableStore.macroSet(key, name, value)
                override fun del(name: String) = TavernVariableStore.macroDelete(key, name)
                override fun inc(name: String): String = TavernVariableStore.macroInc(key, name)
                override fun dec(name: String): String = TavernVariableStore.macroDec(key, name)
                override fun add(name: String, value: String) { TavernVariableStore.macroAdd(key, name, value) }
                override fun getAtKey(name: String, key: String): String? =
                    me.rerere.rikkahub.data.st.macro.MacroVarKeyOps.getAtKey(TavernVariableStore.macroGet(this.key, name), key)
                override fun setAtKey(name: String, key: String, value: String) {
                    val next = me.rerere.rikkahub.data.st.macro.MacroVarKeyOps.setAtKey(TavernVariableStore.macroGet(this.key, name), key, value)
                    TavernVariableStore.macroSet(this.key, name, next)
                }
            }
            val globalStore = object : me.rerere.rikkahub.data.st.macro.MacroVariableStore {
                override fun get(name: String): String? = TavernVariableStore.macroGet(null, name)
                override fun has(name: String): Boolean = TavernVariableStore.macroHas(null, name)
                override fun set(name: String, value: String) = TavernVariableStore.macroSet(null, name, value)
                override fun del(name: String) = TavernVariableStore.macroDelete(null, name)
                override fun inc(name: String): String = TavernVariableStore.macroInc(null, name)
                override fun dec(name: String): String = TavernVariableStore.macroDec(null, name)
                override fun add(name: String, value: String) { TavernVariableStore.macroAdd(null, name, value) }
                override fun getAtKey(name: String, key: String): String? =
                    me.rerere.rikkahub.data.st.macro.MacroVarKeyOps.getAtKey(TavernVariableStore.macroGet(null, name), key)
                override fun setAtKey(name: String, key: String, value: String) {
                    val next = me.rerere.rikkahub.data.st.macro.MacroVarKeyOps.setAtKey(TavernVariableStore.macroGet(null, name), key, value)
                    TavernVariableStore.macroSet(null, name, next)
                }
            }
            val dynMacros = LinkedHashMap<String, me.rerere.rikkahub.data.st.macro.DynamicMacro>()
            for ((mName, entry) in macrosRegistry.get()) {
                val lower = mName.lowercase()
                if (me.rerere.rikkahub.data.st.macro.MacroRegistry.hasMacro(lower)) continue
                if (entry.first != "function") {
                    dynMacros[lower] = me.rerere.rikkahub.data.st.macro.DynamicMacro.Value(entry.second)
                }
            }
            val chatMessages = runCatching {
                val rawChat = chatJsonSupplier?.invoke().orEmpty()
                if (rawChat.isBlank() || rawChat == "[]") emptyList()
                else {
                    val arr = org.json.JSONArray(rawChat)
                    (0 until arr.length()).mapNotNull { idx ->
                        val o = arr.optJSONObject(idx) ?: return@mapNotNull null
                        me.rerere.rikkahub.data.st.macro.MacroChatMessage(
                            text = o.optString("mes", ""),
                            isUser = o.optBoolean("is_user", false),
                            isSystem = o.optBoolean("is_system", false),
                            currentSwipeId = o.optInt("swipe_id", 0) + 1,
                        )
                    }
                }
            }.getOrDefault(emptyList())
            val env = me.rerere.rikkahub.data.st.macro.MacroEnv(
                names = me.rerere.rikkahub.data.st.macro.MacroEnv.Names(
                    user = userName,
                    char = charName,
                    group = groupName,
                    groupNotMuted = groupName,
                    notChar = userName,
                ),
                character = me.rerere.rikkahub.data.st.macro.MacroEnv.CharacterInfo(
                    charPrompt = tav?.systemPrompt.orEmpty(),
                    charInstruction = tav?.postHistoryInstructions.orEmpty(),
                    description = tav?.description.orEmpty(),
                    personality = tav?.personality.orEmpty(),
                    scenario = tav?.scenario.orEmpty(),
                    mesExamplesRaw = tav?.mesExample.orEmpty(),
                    version = tav?.characterVersion.orEmpty(),
                    charDepthPrompt = tav?.depthPrompt.orEmpty(),
                    creatorNotes = tav?.creatorNotes.orEmpty(),
                    firstMessage = tav?.firstMessage.orEmpty(),
                    alternateGreetings = tav?.alternateGreetings.orEmpty(),
                ),
                system = me.rerere.rikkahub.data.st.macro.MacroEnv.SystemInfo(
                    model = ast?.chatModelId?.toString().orEmpty(),
                    chatIdHash = convId?.let { me.rerere.rikkahub.data.st.macro.MacroHash.getStringHash(it) },
                    maxContextTokens = 32768,
                    maxResponseTokens = ast?.maxTokens ?: 2048,
                    syspromptEnabled = ast?.systemPrompt?.isNotBlank() == true,
                    syspromptContent = ast?.systemPrompt.orEmpty(),
                ),
                variables = me.rerere.rikkahub.data.st.macro.VariableStores(
                    local = localStore,
                    global = globalStore,
                ),
                chat = chatMessages,
                dynamicMacros = dynMacros,
                outlets = StWorldInfoOutlets.snapshot(convId),
                originalFn = originalText?.let { orig -> { orig } },
            )
            me.rerere.rikkahub.data.st.macro.MacroEngine.evaluate(text, env)
        }.getOrDefault(text)
    }

    /**
     * 供 JS `getWorldInfoPrompt` / `checkWorldInfo` 调用的只读世界书扫描桥。
     */
    internal fun evaluateWorldInfoFromJs(
        chatJson: String,
        maxContext: Int,
        isDryRun: Boolean,
        globalScanDataJson: String,
    ): String {
        voidIsDryRun(isDryRun)
        return runCatching {
            val chatLines = mutableListOf<String>()
            runCatching {
                val arr = org.json.JSONArray(chatJson.ifBlank { "[]" })
                for (i in 0 until arr.length()) {
                    when (val el = arr.opt(i)) {
                        is String -> if (el.isNotBlank()) chatLines += el
                        is JSONObject -> {
                            val mes = el.optString("mes", el.optString("content", ""))
                            if (mes.isNotBlank()) chatLines += mes
                        }
                    }
                }
            }
            if (chatLines.isEmpty()) {
                runCatching {
                    val fallbackChat = chatJsonSupplier?.invoke().orEmpty()
                    val arr = org.json.JSONArray(fallbackChat.ifBlank { "[]" })
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        val mes = o.optString("mes", "")
                        if (mes.isNotBlank()) chatLines += mes
                    }
                }
            }
            val scanCorpus = chatLines.asReversed().joinToString("\n")
            val beforeParts = mutableListOf<String>()
            val afterParts = mutableListOf<String>()
            val anBeforeParts = mutableListOf<String>()
            val anAfterParts = mutableListOf<String>()
            val emParts = org.json.JSONArray()
            val depthParts = org.json.JSONArray()
            val outletParts = org.json.JSONArray()
            val activatedEntries = org.json.JSONArray()

            // Collect candidate entries from embedded book and active lorebooks via tavernLorebookSupplier
            val bookJsons = mutableListOf<JSONObject>()
            val namesRaw = worldNamesSupplier?.invoke().orEmpty()
            val worldNamesToScan = linkedSetOf<String>()
            runCatching {
                val wnObj = JSONObject(namesRaw.ifBlank { "{}" })
                val sel = wnObj.optJSONArray("selected_world_info")
                if (sel != null) {
                    for (i in 0 until sel.length()) {
                        sel.optString(i, "").takeIf { it.isNotBlank() }?.let { worldNamesToScan += it }
                    }
                }
            }
            for (wName in worldNamesToScan) {
                val rawBook = tavernLorebookSupplier?.invoke(wName).orEmpty()
                runCatching {
                    val obj = JSONObject(rawBook)
                    if (obj.has("entries")) bookJsons += obj
                }
            }
            // Fallback to default lorebook supplier ("")
            if (bookJsons.isEmpty()) {
                val rawDefault = tavernLorebookSupplier?.invoke("").orEmpty()
                runCatching {
                    val obj = JSONObject(rawDefault)
                    if (obj.has("entries")) bookJsons += obj
                }
            }

            fun matchesEntry(entryObj: JSONObject, corpus: String): Boolean {
                if (entryObj.optBoolean("disable", false) || !entryObj.optBoolean("enabled", true)) return false
                if (entryObj.optBoolean("constant", false)) return true
                val keysArr = entryObj.optJSONArray("key") ?: entryObj.optJSONArray("keys") ?: return false
                val caseSensitive = entryObj.optBoolean("caseSensitive", false)
                val primaryHits = (0 until keysArr.length()).mapNotNull { keysArr.optString(it, "").takeIf { k -> k.isNotBlank() } }
                if (primaryHits.isEmpty()) return false
                val primaryMatched = primaryHits.any { k ->
                    if (k.startsWith("/") && k.lastIndexOf('/') > 0) {
                        val lastSlash = k.lastIndexOf('/')
                        val pat = k.substring(1, lastSlash)
                        val flags = k.substring(lastSlash + 1)
                        val opts = mutableSetOf<RegexOption>()
                        if ('i' in flags || !caseSensitive) opts += RegexOption.IGNORE_CASE
                        runCatching { Regex(pat, opts).containsMatchIn(corpus) }.getOrDefault(false)
                    } else {
                        corpus.contains(k, ignoreCase = !caseSensitive)
                    }
                }
                if (!primaryMatched) return false
                val secArr = entryObj.optJSONArray("keysecondary") ?: entryObj.optJSONArray("secondary_keys")
                val secKeys = if (secArr != null) {
                    (0 until secArr.length()).mapNotNull { secArr.optString(it, "").takeIf { k -> k.isNotBlank() } }
                } else emptyList()
                if (!entryObj.optBoolean("selective", true) || secKeys.isEmpty()) return true
                val logic = entryObj.optInt("selectiveLogic", entryObj.optInt("selective_logic", 0))
                return when (logic) {
                    1 -> !secKeys.all { k -> corpus.contains(k, ignoreCase = !caseSensitive) } // NOT_ALL
                    2 -> secKeys.none { k -> corpus.contains(k, ignoreCase = !caseSensitive) } // NOT_ANY
                    3 -> secKeys.all { k -> corpus.contains(k, ignoreCase = !caseSensitive) }  // AND_ALL
                    else -> secKeys.any { k -> corpus.contains(k, ignoreCase = !caseSensitive) } // AND_ANY (0)
                }
            }

            // Also inspect activeAssistant.tavernData.embeddedBook if bookJsons is empty
            val embeddedEntries = activeAssistant?.tavernData?.embeddedBook?.entries.orEmpty()
            for (eb in embeddedEntries) {
                if (eb.disable) continue
                val entryJson = JSONObject().apply {
                    put("uid", eb.id)
                    put("comment", eb.comment)
                    put("content", eb.content)
                    put("constant", eb.constant)
                    put("selective", eb.selective)
                    put("selectiveLogic", eb.selectiveLogic)
                    put("position", eb.position)
                    put("order", eb.priority)
                    put("depth", eb.depth)
                    put("outletName", eb.outletName)
                    put("caseSensitive", eb.caseSensitive)
                    put("key", org.json.JSONArray(eb.keys))
                    put("keysecondary", org.json.JSONArray(eb.secondaryKeys))
                }
                if (matchesEntry(entryJson, scanCorpus)) {
                    activatedEntries.put(entryJson)
                    when (eb.position) {
                        0 -> beforeParts += eb.content
                        1 -> afterParts += eb.content
                        2 -> anBeforeParts += eb.content
                        3 -> anAfterParts += eb.content
                        4 -> depthParts.put(JSONObject().put("depth", eb.depth).put("content", eb.content))
                        5, 6 -> emParts.put(eb.content)
                        7 -> outletParts.put(JSONObject().put("outletName", eb.outletName).put("content", eb.content))
                        else -> afterParts += eb.content
                    }
                }
            }

            for (bookObj in bookJsons) {
                val entriesNode = bookObj.opt("entries")
                val entryList = mutableListOf<JSONObject>()
                when (entriesNode) {
                    is JSONObject -> {
                        val keys = entriesNode.keys()
                        while (keys.hasNext()) {
                            val k = keys.next()
                            entriesNode.optJSONObject(k)?.let { entryList += it }
                        }
                    }
                    is org.json.JSONArray -> {
                        for (i in 0 until entriesNode.length()) {
                            entriesNode.optJSONObject(i)?.let { entryList += it }
                        }
                    }
                }
                for (eObj in entryList) {
                    if (matchesEntry(eObj, scanCorpus)) {
                        val content = eObj.optString("content", "")
                        if (content.isBlank()) continue
                        activatedEntries.put(eObj)
                        when (eObj.optInt("position", 0)) {
                            0 -> beforeParts += content
                            1 -> afterParts += content
                            2 -> anBeforeParts += content
                            3 -> anAfterParts += content
                            4 -> depthParts.put(JSONObject().put("depth", eObj.optInt("depth", 4)).put("content", content))
                            5, 6 -> emParts.put(content)
                            7 -> outletParts.put(JSONObject().put("outletName", eObj.optString("outletName", "")).put("content", content))
                            else -> beforeParts += content
                        }
                    }
                }
            }

            val beforeStr = beforeParts.joinToString("\n")
            val afterStr = afterParts.joinToString("\n")
            val combined = listOf(beforeStr, afterStr).filter { it.isNotBlank() }.joinToString("\n")
            val budget = if (maxContext > 0) (maxContext / 4).coerceAtLeast(256) else 1024
            JSONObject().apply {
                put("found", activatedEntries.length() > 0)
                put("worldInfoString", combined)
                put("worldInfoBefore", beforeStr)
                put("worldInfoAfter", afterStr)
                put("worldInfoExamples", emParts)
                put("worldInfoDepth", depthParts)
                put("anBefore", anBeforeParts.joinToString("\n"))
                put("anAfter", anAfterParts.joinToString("\n"))
                put("outletEntries", outletParts)
                put("allActivatedEntries", activatedEntries)
                put("budget", budget)
                put("budgetRemaining", (budget - combined.length / 4).coerceAtLeast(0))
            }.toString()
        }.getOrElse {
            JSONObject().apply {
                put("found", false)
                put("worldInfoString", "")
                put("worldInfoBefore", "")
                put("worldInfoAfter", "")
                put("worldInfoExamples", org.json.JSONArray())
                put("worldInfoDepth", org.json.JSONArray())
                put("anBefore", "")
                put("anAfter", "")
                put("outletEntries", org.json.JSONArray())
                put("allActivatedEntries", org.json.JSONArray())
                put("budget", 0)
                put("budgetRemaining", 0)
            }.toString()
        }
    }

    private fun voidIsDryRun(@Suppress("UNUSED_PARAMETER") isDryRun: Boolean) = Unit

}
// ==================== 本仓库适配层（参考实现把这些放在 ui/** 与 data/ai/transformers） ====================

/**
 * 世界书 outlet 快照：参考实现位于 data/ai/transformers/WorldInfoOutlets.kt，本仓库无对应文件，
 * 语义（publish 覆盖 / snapshot 无数据返回空表 / get 原文优先 trim 兜底）原样保留在此。
 */
internal object StWorldInfoOutlets {

    private const val FALLBACK_KEY = "__no_conversation__"

    private val lock = Any()
    private val byConversation = HashMap<String, Map<String, String>>()

    fun publish(conversationId: String?, outlets: Map<String, String>) {
        val key = conversationId ?: FALLBACK_KEY
        synchronized(lock) {
            if (outlets.isEmpty()) {
                byConversation.remove(key)
            } else {
                byConversation[key] = LinkedHashMap(outlets)
            }
        }
    }

    fun snapshot(conversationId: String?): Map<String, String> = synchronized(lock) {
        byConversation[conversationId ?: FALLBACK_KEY] ?: emptyMap()
    }

    fun get(conversationId: String?, key: String): String {
        val snap = snapshot(conversationId)
        snap[key]?.let { return it }
        return snap[key.trim()].orEmpty()
    }
}
