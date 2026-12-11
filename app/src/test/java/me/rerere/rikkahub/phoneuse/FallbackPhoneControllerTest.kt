package me.rerere.rikkahub.phoneuse

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class FallbackPhoneControllerTest {
    private fun element(index: Int, id: String? = "field") = PhoneElement(index, "EditText", "", id, 1, 2, 3, 4, false, true, false, null, false)
    private class Controller : PhoneController {
        var success = true
        var cancel = false
        var actions = 0
        var writes = mutableListOf<Pair<Int?, String>>()
        var elements = emptyList<PhoneElement>()
        override suspend fun visiblePackages() = setOf("com.example")
        override suspend fun captureScreen() = PhoneScreen("com.example", "Example", setOf("com.example"), 100, 100, false, elements, false)
        override suspend fun screenshot(maxSide: Int) = byteArrayOf(1, 2)
        override suspend fun gesture(fromX: Float, fromY: Float, toX: Float, toY: Float, durationMs: Long) = action()
        override suspend fun pressKey(key: PhoneKey) = action()
        override suspend fun openApp(packageName: String) = action()
        override suspend fun setText(elementIndex: Int?, text: String): Boolean { writes += elementIndex to text; return action() }
        override fun listApps() = emptyList<PhoneApp>()
        private fun action(): Boolean { actions++; if (cancel) throw CancellationException("test"); return success }
    }
    @Test fun `primary success skips fallback and failure falls back once`() = runBlocking {
        val primary = Controller()
        val native = Controller()
        val controller = FallbackPhoneController(primary) { native }
        assertTrue(controller.pressKey(PhoneKey.HOME))
        assertEquals(0, native.actions)
        primary.success = false
        assertTrue(controller.pressKey(PhoneKey.BACK))
        assertEquals(2, primary.actions)
        assertEquals(1, native.actions)
        native.success = false
        assertFalse(controller.openApp("com.example"))
        assertEquals(3, primary.actions)
        assertEquals(2, native.actions)
    }
    @Test fun `cancellation never falls back`() = runBlocking {
        val primary = Controller().apply { cancel = true }
        val native = Controller()
        try { FallbackPhoneController(primary) { native }.pressKey(PhoneKey.HOME); fail("Expected cancellation") }
        catch (_: CancellationException) { }
        assertEquals(0, native.actions)
    }
    @Test fun `Chinese text maps an input to the native tree by unique identity`() = runBlocking {
        val primary = Controller().apply { elements = listOf(element(0)) }
        val native = Controller().apply { elements = listOf(element(4)) }
        val controller = FallbackPhoneController(primary) { native }
        controller.captureScreen()
        assertTrue(controller.setText(0, "中文"))
        assertTrue(primary.writes.isEmpty())
        assertEquals(listOf(4 to "中文"), native.writes)
        native.elements = listOf(element(4), element(5))
        assertFalse(controller.setText(0, "不能误填"))
        assertEquals(1, native.writes.size)
    }
    @Test fun `failed ASCII input maps bounds when resource id is absent`() = runBlocking {
        val primary = Controller().apply { success = false; elements = listOf(element(0, null)) }
        val native = Controller().apply { elements = listOf(element(8, null)) }
        val controller = FallbackPhoneController(primary) { native }
        controller.captureScreen()
        assertTrue(controller.setText(0, "abc"))
        assertEquals(listOf(0 to "abc"), primary.writes)
        assertEquals(listOf(8 to "abc"), native.writes)
    }
}
