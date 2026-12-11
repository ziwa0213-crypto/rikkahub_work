package me.rerere.rikkahub.service.shizuku

import org.junit.Assert.*
import org.junit.Test

class ShizukuCommandPolicyTest {
    @Test fun `commands are structured and bounded`() {
        for (argv in listOf(listOf("sh", "-c", "id"), listOf("/system/bin/input", "tap", "1", "2"),
            listOf("am", "force-stop", "com.example;id"), listOf("svc", "wifi", "enable\nid"),
            listOf("input", "keyevent", "26"), listOf("dumpsys", "package"))) {
            assertNull(argv.toString(), ShizukuCommandPolicy.capability(argv))
        }
        assertFalse(ShizukuCommandPolicy.validArguments(List(33) { "x" }))
        assertFalse(ShizukuCommandPolicy.packageName("-a"))
        assertTrue(ShizukuCommandPolicy.packageName("com.example_app.test"))
        assertEquals("gesture", ShizukuCommandPolicy.capability(listOf("input", "tap", "1", "2")))
        assertEquals("wifi", ShizukuCommandPolicy.capability(listOf("svc", "data", "disable")))
    }
    @Test fun `settings require namespace key and finite bounded value`() {
        fun allowed(namespace: String, key: String, value: String) = ShizukuCommandPolicy.capability(listOf("settings", "put", namespace, key, value))
        assertEquals("settings_put", allowed("system", "screen_brightness", "255"))
        assertEquals("settings_put", allowed("global", "low_power", "1"))
        assertNull(allowed("secure", "enabled_accessibility_services", "com.example"))
        assertNull(allowed("global", "screen_brightness", "10"))
        assertNull(allowed("system", "screen_brightness", "256"))
        assertNull(allowed("system", "font_scale", "NaN"))
        assertNull(allowed("system", "font_scale", "Infinity"))
        assertNull(allowed("system", "screen_off_timeout", "99999999999999999999"))
    }
    @Test fun `device temporary paths and workspace paths stay confined`() {
        val stem = "/data/local/tmp/rikkahub-12345678-1234-1234-1234-123456789abc"
        assertEquals("install_apk", ShizukuCommandPolicy.capability(listOf("pm", "install", "-r", "$stem.apk")))
        assertNull(ShizukuCommandPolicy.capability(listOf("pm", "install", "-r", "/sdcard/app.apk")))
        assertEquals("screen_record", ShizukuCommandPolicy.capability(listOf("screenrecord", "--time-limit", "180", "$stem.mp4")))
        assertNull(ShizukuCommandPolicy.capability(listOf("screenrecord", "--time-limit", "181", "$stem.mp4")))
        assertEquals("app.apk", ShizukuWorkspaceAccess.relativePath("app.apk"))
        for (path in listOf("../app.apk", "/sdcard/app.apk", "a/../app.apk", "a\\app.apk", "app\n.apk", "")) {
            assertThrows(IllegalArgumentException::class.java) { ShizukuWorkspaceAccess.relativePath(path) }
        }
    }
}
