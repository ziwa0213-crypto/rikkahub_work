package me.rerere.rikkahub.phoneuse

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import kotlinx.coroutines.Dispatchers
import me.rerere.rikkahub.service.shizuku.ShizukuBridge
import me.rerere.rikkahub.service.shizuku.ShizukuCommandPolicy
import org.xml.sax.InputSource
import java.io.ByteArrayOutputStream
import java.io.StringReader
import javax.xml.parsers.DocumentBuilderFactory

/** Each method checks its own opt-in at execution time, including after revocation. */
class ShizukuPhoneController(private val context: Context) : PhoneController {
    fun available() = setOf("screenshot", "gesture", "key", "open_app", "observe", "text")
        .any { ShizukuBridge.enabled(it) }

    override suspend fun visiblePackages(): Set<String> = kotlinx.coroutines.withContext(Dispatchers.IO) {
        // A visible window tree is required so split-screen sensitive apps cannot be missed.
        readScreen().packages.also {
            check(
                it.isNotEmpty()
            ) { "Screen packages are unavailable. Enable Shizuku screen elements." }
        }
    }
    override suspend fun captureScreen(): PhoneScreen = readScreen()
    private suspend fun readScreen(): PhoneScreen {
        val xml = ShizukuBridge.execText(listOf("uiautomator", "dump", "/dev/tty"))
            ?: error("Shizuku screen elements are disabled or unavailable.")
        val metrics = context.resources.displayMetrics
        return parseShizukuScreen(xml, metrics.widthPixels, metrics.heightPixels)
    }
    override suspend fun screenshot(maxSide: Int): ByteArray {
        val png = ShizukuBridge.execBytes(listOf("screencap", "-p")) ?: error("Shizuku screenshot unavailable.")
        return compressShizukuScreenshot(png, maxSide)
    }
    override suspend fun gesture(fromX: Float, fromY: Float, toX: Float, toY: Float, durationMs: Long): Boolean {
        if (listOf(fromX, fromY, toX, toY).any { !it.isFinite() || it !in 0f..16_384f }) return false
        val command = if (fromX == toX && fromY == toY && durationMs < 500) {
            listOf("input", "tap", fromX.toInt().toString(), fromY.toInt().toString())
        } else {
            listOf(
                "input",
                "swipe",
                fromX.toInt().toString(),
                fromY.toInt().toString(),
                toX.toInt().toString(),
                toY.toInt().toString(),
                durationMs.coerceIn(1, 10_000).toString()
            )
        }
        return ShizukuBridge.execText(command) != null
    }
    override suspend fun setText(elementIndex: Int?, text: String): Boolean {
        if (text.any { it !in ' '..'~' } || text.length > 16_000) return false
        if (elementIndex != null) {
            val element = readScreen().elements.getOrNull(elementIndex)?.takeIf { it.editable } ?: return false
            if (!gesture(
                    (element.left + element.right) / 2f,
                    (element.top + element.bottom) / 2f,
                    (element.left + element.right) / 2f,
                    (element.top + element.bottom) / 2f,
                    100
                )) {
                return false
            }
        }
        // Android input interprets %s as a space; reject literal %s rather than corrupting it.
        if ("%s" in text) return false
        return ShizukuBridge.execText(listOf("input", "text", text.replace(" ", "%s"))) != null
    }
    override suspend fun pressKey(key: PhoneKey): Boolean =
        ShizukuBridge.execText(listOf(
            "input",
            "keyevent",
            when (key) {
                PhoneKey.HOME -> "3"
                PhoneKey.BACK -> "4"
                PhoneKey.ENTER -> "66"
                PhoneKey.NOTIFICATIONS -> "83"
                PhoneKey.RECENTS -> "187"
            }
        )) != null
    override fun listApps(): List<PhoneApp> = context.packageManager
        .queryIntentActivities(
            android.content.Intent(
                android.content.Intent.ACTION_MAIN
            ).addCategory(android.content.Intent.CATEGORY_LAUNCHER),
            0
        )
        .map {
            PhoneApp(
                it.activityInfo.packageName,
                it.loadLabel(context.packageManager).toString()
            )
        }.distinctBy { it.packageName }
    override suspend fun openApp(packageName: String): Boolean {
        if (!ShizukuCommandPolicy.packageName(packageName) ||
            listApps().none { it.packageName == packageName }) {
            return false
        }
        return kotlinx.coroutines.withContext(Dispatchers.IO) {
            ShizukuBridge.execText(
                listOf("monkey", "-p", packageName, "-c", "android.intent.category.LAUNCHER", "1")
            ) !=
                null
        }
    }
}

internal fun parseShizukuScreen(output: String, width: Int, height: Int): PhoneScreen {
    val start = output.indexOf("<?xml").takeIf { it >= 0 } ?: output.indexOf("<hierarchy")
    val end = output.lastIndexOf("</hierarchy>")
    require(start >= 0 && end >= start && output.length <= 4 * 1024 * 1024)
    val xml = output.substring(start, end + "</hierarchy>".length)
    require(!xml.contains("<!DOCTYPE", true) && !xml.contains("<!ENTITY", true))
    val factory = DocumentBuilderFactory.newInstance().apply {
        isNamespaceAware = false
        setFeature("http://xml.org/sax/features/external-general-entities", false)
        setFeature("http://xml.org/sax/features/external-parameter-entities", false)
    }
    val nodes = factory.newDocumentBuilder().parse(InputSource(StringReader(xml))).getElementsByTagName("node")
    val packages = linkedSetOf<String>()
    val elements = buildList {
        for (i in 0 until nodes.length) {
            val node = nodes.item(i) as org.w3c.dom.Element
            node.getAttribute("package").takeIf { ShizukuCommandPolicy.packageName(it) }?.let(packages::add)
            if (size >= 500) continue
            val bounds =
                Regex("\\[(\\d+),(\\d+)\\]\\[(\\d+),(\\d+)\\]").matchEntire(node.getAttribute("bounds")) ?: continue
            val (left, top, right, bottom) = bounds.groupValues.drop(
                1
            ).map { it.toIntOrNull()?.coerceIn(0, 16_384) ?: 0 }
            if (right <= left || bottom <= top) continue
            val className = node.getAttribute("class")
            add(PhoneElement(
                index = size, className = className, label = listOf(
                    node.getAttribute("text"),
                    node.getAttribute("content-desc")
                ).filter { it.isNotBlank() }.distinct().joinToString(" ").take(1000),
                resourceId = node.getAttribute(
                    "resource-id"
                ).ifBlank { null }, left = left, top = top, right = right, bottom = bottom,
                clickable = node.getAttribute("clickable") == "true", editable = className.endsWith("EditText"),
                scrollable = node.getAttribute(
                    "scrollable"
                ) == "true", checked = node.getAttribute("checked").toBooleanStrictOrNull(),
                focused = node.getAttribute("focused") == "true",
            ))
        }
    }
    return PhoneScreen(packages.firstOrNull(), null, packages, width, height, false, elements, nodes.length > 500)
}

internal fun compressShizukuScreenshot(png: ByteArray, maxSide: Int): ByteArray {
    val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(png, 0, png.size, options)
    require(options.outWidth in 1..16_384 && options.outHeight in 1..16_384)
    val limit = maxSide.coerceIn(128, 2560)
    var sample = 1
    while (maxOf(options.outWidth, options.outHeight) / sample > limit * 2) sample *= 2
    val bitmap =
        requireNotNull(BitmapFactory.decodeByteArray(png, 0, png.size, BitmapFactory.Options().apply {
            inSampleSize =
                sample
        }))
    var scaled = bitmap
    try {
        val ratio = minOf(1f, limit.toFloat() / maxOf(bitmap.width, bitmap.height))
        if (ratio <
            1f) {
            scaled =
                Bitmap.createScaledBitmap(bitmap, (bitmap.width * ratio).toInt().coerceAtLeast(1), (bitmap.height *
                    ratio).toInt().coerceAtLeast(1), true)
        }
        return ByteArrayOutputStream().use { output ->
            check(scaled.compress(Bitmap.CompressFormat.JPEG, 85, output))
            output.toByteArray()
        }
    } finally {
        if (scaled !== bitmap) scaled.recycle()
        bitmap.recycle()
    }
}
