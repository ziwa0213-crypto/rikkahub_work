package me.rerere.rikkahub.phoneuse

import kotlinx.coroutines.CancellationException

/** One attempt per channel. The fallback is resolved live so service revocation is respected. */
internal class FallbackPhoneController(
    private val primary: PhoneController,
    private val fallback: () -> PhoneController?,
) : PhoneController {
    private var screen: PhoneScreen? = null
    private var screenSource: PhoneController? = null

    private suspend fun <T> attempt(block: suspend () -> T): T? = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }
    private suspend fun <T> read(block: suspend (PhoneController) -> T): T =
        attempt { block(primary) } ?: fallback()?.let { block(it) } ?: error("Phone channel unavailable.")
    private suspend fun action(block: suspend (PhoneController) -> Boolean): Boolean =
        attempt { block(primary) } == true || fallback()?.let { block(it) } == true

    override suspend fun visiblePackages(): Set<String> = read { it.visiblePackages() }
    override suspend fun captureScreen(): PhoneScreen = read { source ->
        source.captureScreen().also {
            screen = it
            screenSource = source
        }
    }
    override suspend fun screenshot(maxSide: Int) = read { it.screenshot(maxSide) }
    override suspend fun gesture(fromX: Float, fromY: Float, toX: Float, toY: Float, durationMs: Long) =
        action { it.gesture(fromX, fromY, toX, toY, durationMs) }
    override suspend fun pressKey(key: PhoneKey) = action { it.pressKey(key) }
    override suspend fun openApp(packageName: String) = action { it.openApp(packageName) }
    override fun listApps() = fallback()?.listApps() ?: primary.listApps()
    override suspend fun setText(elementIndex: Int?, text: String): Boolean {
        suspend fun on(controller: PhoneController): Boolean {
            // Element indexes belong to a channel's last tree, never to another channel's tree.
            val mapped = if (elementIndex == null || screenSource === controller) {
                elementIndex
            } else {
                val old = screen?.elements?.getOrNull(elementIndex) ?: return false
                val candidates = controller.captureScreen().elements.filter { element ->
                    element.editable && element.className == old.className &&
                        if (old.resourceId != null) {
                            element.resourceId == old.resourceId
                        } else {
                            element.left == old.left && element.top == old.top && element.right == old.right &&
                                element.bottom == old.bottom
                        }
                }
                candidates.singleOrNull()?.index ?: return false
            }
            return controller.setText(mapped, text)
        }
        if (text.all { it in ' '..'~' } && attempt { on(primary) } == true) return true
        return fallback()?.let { on(it) } == true
    }
}
