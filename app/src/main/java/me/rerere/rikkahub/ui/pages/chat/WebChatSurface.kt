package me.rerere.rikkahub.ui.pages.chat

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import me.rerere.ai.core.MessageRole
import me.rerere.rikkahub.R
import me.rerere.rikkahub.data.model.Conversation
import me.rerere.rikkahub.ui.components.richtext.HtmlWebViewBlock
import me.rerere.rikkahub.ui.components.richtext.MarkdownBlock
import me.rerere.rikkahub.ui.components.richtext.splitCardSegments

private fun inlineJson(text: String): String =
    kotlinx.serialization.json.JsonPrimitive(text).toString().replace("<", "\\u003c")

internal fun tavernPanelFrame(html: String, nodeId: String, frameId: String): String {
    val document = """
        <!doctype html><html><head><base href="https://appassets.androidplatform.net/st-runtime/">
        <meta name="viewport" content="width=device-width,initial-scale=1">
        <script>
        window.__RIKKA_PANEL_MODE__=true;
        window.__rikkaPanelMessageKey=${inlineJson(nodeId)};
        window.__rikkaPanelPendingHtml=${inlineJson(html)};
        window.RikkaPanel={
          onHeight:function(h){parent.postMessage({rikkaFrame:${inlineJson(frameId)},height:h},"*");},
          log:function(){},onPanelError:function(){},onPanelRuntimeReady:function(){},
          onResourcesSettled:function(){},onPanelResourcesSettled:function(){},
          panelResize:function(h){this.onHeight(h);},onPanelHeight:function(h){this.onHeight(h);}
        };
        </script>
        <script src="vendor/lib/jquery-3.5.1.min.js"></script>
        <script src="vendor/lib/lodash.min.js"></script>
        <script src="vendor/lib/toastr.min.js"></script>
        <script src="vendor/lib/vue.runtime.global.prod.js"></script>
        <script src="vendor/lib/vue-router.global.prod.js"></script>
        <style>html,body{margin:0;background:transparent;color:inherit}#rikka-panel-root{width:100%;overflow-x:hidden}</style>
        </head><body><div id="rikka-panel-root"></div><script type="module" src="runtime.js"></script></body></html>
    """.trimIndent()
    return "<iframe id=\"" + escapeTavernHtml(frameId) + "\" title=\"Card\" style=\"border:0;width:100%;height:320px\" sandbox=\"allow-scripts allow-same-origin\" srcdoc=\"" + escapeTavernHtml(document) + "\"></iframe>"
}

internal fun escapeTavernHtml(text: String): String = text.replace("&", "&amp;").replace("<", "&lt;")
    .replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&#39;")

@Composable
internal fun WebChatSurface(conversation: Conversation, padding: PaddingValues, exit: () -> Unit) {
    var end by remember(conversation.id, conversation.messageNodes.size) { mutableIntStateOf(conversation.messageNodes.size) }
    val start = (end - 8).coerceAtLeast(0)
    var document by remember(conversation.id) { mutableStateOf("") }
    LaunchedEffect(conversation.messageNodes, start, end) {
        document = withContext(Dispatchers.Default) {
            buildString {
                append("<style>body{font:16px sans-serif}article{padding:12px;margin:10px 0;border-bottom:1px solid #8885}pre{white-space:pre-wrap;overflow-wrap:anywhere}</style>")
                conversation.messageNodes.subList(start, end.coerceAtMost(conversation.messageNodes.size)).forEachIndexed { index, node ->
                    val message = node.currentMessage
                    append("<article data-message-id=\"").append(start + index).append("\"><b>")
                    append(if (message.role == MessageRole.USER) "👤" else "🤖").append("</b>")
                    splitCardSegments(message.toText()).forEachIndexed { part, (html, content) ->
                        if (html) append(tavernPanelFrame(content, node.id.toString(), "card-$index-$part"))
                        else append("<pre>").append(escapeTavernHtml(content)).append("</pre>")
                    }
                    append("</article>")
                }
                append("""
                    <script>
                    window.addEventListener("message",function(e){
                      var d=e.data;if(!d||typeof d.rikkaFrame!=="string")return;
                      var f=document.getElementById(d.rikkaFrame);
                      if(!f||f.contentWindow!==e.source)return;
                      var h=Number(d.height);
                      if(Number.isFinite(h)&&h>=0)f.style.height=Math.min(20000,Math.max(80,h))+"px";
                    });
                    </script>
                """.trimIndent())
            }
        }
    }
    Column(Modifier.fillMaxSize().padding(padding)) {
        Row {
            TextButton(enabled = start > 0, onClick = { end = start }) { Text(stringResource(R.string.tavern_page_previous)) }
            TextButton(enabled = end < conversation.messageNodes.size, onClick = {
                end = (end + 8).coerceAtMost(conversation.messageNodes.size)
            }) { Text(stringResource(R.string.tavern_page_next)) }
            TextButton(onClick = exit) { Text(stringResource(R.string.tavern_native_view)) }
        }
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            if (document.isNotEmpty()) HtmlWebViewBlock(document, Modifier.fillMaxWidth().height(maxHeight), messageKey = "frontend:${conversation.id}")
        }
    }
}

@Composable
internal fun TavernMixedContent(text: String, messageKey: String, streaming: Boolean) {
    var segments by remember(messageKey) { mutableStateOf(listOf(false to text)) }
    LaunchedEffect(text) { segments = withContext(Dispatchers.Default) { splitCardSegments(text) } }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        segments.forEachIndexed { index, (html, content) ->
            key(index) {
                if (html) HtmlWebViewBlock(content, messageKey = "$messageKey:$index", sourceMessageKey = messageKey.substringBefore(':'))
                else MarkdownBlock(content = content, streaming = streaming)
            }
        }
    }
}
