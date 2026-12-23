package me.rerere.rikkahub.data.st.runtime

import android.content.Context
import android.net.Uri
import android.webkit.ConsoleMessage
import android.webkit.JsPromptResult
import android.webkit.JsResult
import android.webkit.PermissionRequest
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebView

/** No file picker, pop-ups, microphone or device permissions from card scripts. */
internal class RikkaWebChromeClient(
    @Suppress("UNUSED_PARAMETER") context: Context,
    private val sourceTag: String = "webview",
    private val onConsoleError: ((String) -> Unit)? = null,
) : WebChromeClient() {
    override fun onShowFileChooser(
        webView: WebView?,
        filePathCallback: ValueCallback<Array<Uri>>?,
        fileChooserParams: FileChooserParams?,
    ): Boolean {
        filePathCallback?.onReceiveValue(null)
        return true
    }

    override fun onPermissionRequest(request: PermissionRequest) = request.deny()
    override fun onJsAlert(view: WebView?, url: String?, message: String?, result: JsResult?): Boolean {
        result?.cancel()
        return true
    }
    override fun onJsConfirm(view: WebView?, url: String?, message: String?, result: JsResult?): Boolean =
        onJsAlert(view, url, message, result)
    override fun onJsPrompt(
        view: WebView?,
        url: String?,
        message: String?,
        defaultValue: String?,
        result: JsPromptResult?,
    ): Boolean = onJsAlert(view, url, message, result)

    override fun onConsoleMessage(consoleMessage: ConsoleMessage): Boolean {
        if (consoleMessage.messageLevel() == ConsoleMessage.MessageLevel.ERROR) {
            onConsoleError?.invoke("$sourceTag L${consoleMessage.lineNumber()}")
        }
        return true
    }
}
