package me.rerere.rikkahub.plugin.ui

import android.annotation.SuppressLint
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import me.rerere.rikkahub.R
import org.koin.androidx.compose.koinViewModel

/** Offline HTML only. No JavascriptInterface, shared origin, file access, network, external navigation or downloads. */
@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun PluginMiniAppPage(id: String, key: String, vm: PluginViewModel = koinViewModel()) {
    val catalog by vm.entries.collectAsStateWithLifecycle()
    PluginScreen(vm, R.string.plugin_manage_frontend) {
        val info = catalog.plugins.singleOrNull { it.manifest.id == id && it.isEnabled } ?: return@PluginScreen
        var document by remember(info, key) { mutableStateOf<String?>(null) }
        LaunchedEffect(info, key) {
            vm.run { document = vm.manager.miniApp(id, key) }
        }
        val html = document ?: return@PluginScreen
        AndroidView(modifier = Modifier.fillMaxSize(), factory = { context ->
            WebView(context).apply {
                settings.allowFileAccess = false
                settings.allowContentAccess = false
                settings.blockNetworkLoads = true
                settings.javaScriptEnabled = true
                settings.javaScriptCanOpenWindowsAutomatically = false
                settings.setGeolocationEnabled(false)
                setDownloadListener { _, _, _, _, _ -> }
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest) = true
                    override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest) =
                        WebResourceResponse("text/plain", "UTF-8", null)
                }
                val policy = """<meta http-equiv="Content-Security-Policy" content="default-src 'none'; script-src 'unsafe-inline'; style-src 'unsafe-inline'; img-src data:; form-action 'none'; base-uri 'none'">"""
                loadDataWithBaseURL(null, policy + html, "text/html", "UTF-8", null)
            }
        }, onRelease = { it.stopLoading(); it.destroy() })
    }
}
