package me.rerere.rikkahub.service.shizuku

/** Structured argv only. Executable paths and arbitrary shell expressions are rejected. */
internal object ShizukuCommandPolicy {
    val capabilities = setOf(
        "screenshot", "gesture", "key", "open_app", "observe", "text", "alarm", "clipboard", "doze",
        "force_stop", "kill_all", "settings_put", "install_apk", "screen_record", "wifi", "dumpsys", "proot",
    )
    private val packagePattern = Regex("[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z0-9_]+)+")
    private val temporaryPattern = Regex("/data/local/tmp/rikkahub-[a-f0-9]{8}-[a-f0-9]{4}-[a-f0-9]{4}-[a-f0-9]{4}-[a-f0-9]{12}\\.(apk|mp4)")
    private val settings = mapOf(
        "system" to setOf("screen_brightness", "screen_brightness_mode", "screen_off_timeout", "accelerometer_rotation", "user_rotation", "font_scale", "vibrate_on", "sound_effects_enabled"),
        "global" to setOf("low_power", "animator_duration_scale", "transition_animation_scale", "window_animation_scale"),
    )
    fun packageName(value: String) = value.length <= 255 && packagePattern.matches(value)
    fun temporaryPath(value: String) = temporaryPattern.matches(value)
    fun validArguments(argv: List<String>) = argv.isNotEmpty() && argv.size <= 32 &&
        argv.none { it.length > 16_384 || '\u0000' in it || '\n' in it || '\r' in it }
    fun capability(argv: List<String>): String? {
        if (!validArguments(argv)) return null
        fun number(i: Int, range: IntRange) = argv.getOrNull(i)?.toIntOrNull() in range
        return when {
            argv == listOf("screencap", "-p") -> "screenshot"
            argv.take(2) == listOf("input", "tap") && argv.size == 4 && (2..3).all { number(it, 0..16_384) } -> "gesture"
            argv.take(2) == listOf("input", "swipe") && argv.size == 7 && (2..5).all { number(it, 0..16_384) } && number(6, 1..10_000) -> "gesture"
            argv.take(2) == listOf("input", "keyevent") && argv.size == 3 && argv[2] in setOf("3", "4", "66", "83", "187") -> "key"
            argv.take(2) == listOf("input", "text") && argv.size == 3 && argv[2].all { it in ' '..'~' } -> "text"
            argv.size == 6 && argv.take(2) == listOf("monkey", "-p") && packageName(argv[2]) && argv.drop(3) == listOf("-c", "android.intent.category.LAUNCHER", "1") -> "open_app"
            argv == listOf("uiautomator", "dump", "/dev/tty") -> "observe"
            argv == listOf("cmd", "clipboard", "get") || (argv.size == 4 && argv.take(3) == listOf("cmd", "clipboard", "set")) -> "clipboard"
            argv.size == 4 && argv.take(3) == listOf("cmd", "deviceidle", "whitelist") && argv[3].startsWith("+") && packageName(argv[3].drop(1)) -> "doze"
            argv.size == 3 && argv.take(2) == listOf("am", "force-stop") && packageName(argv[2]) -> "force_stop"
            argv == listOf("am", "kill-all") -> "kill_all"
            argv.size == 5 && argv.take(2) == listOf("settings", "put") && argv[3] in settings[argv[2]].orEmpty() &&
                argv[4].length <= 128 && validSettingValue(argv[3], argv[4]) -> "settings_put"
            argv.size == 4 && argv.take(3) == listOf("pm", "install", "-r") && temporaryPath(argv[3]) && argv[3].endsWith(".apk") -> "install_apk"
            argv.size == 3 && argv.take(2) == listOf("pm", "uninstall") && packageName(argv[2]) -> "install_apk"
            argv.size == 4 && argv.take(2) == listOf("screenrecord", "--time-limit") && number(2, 1..180) && temporaryPath(argv[3]) && argv[3].endsWith(".mp4") -> "screen_record"
            argv.size == 3 && argv[0] == "svc" && argv[1] in setOf("wifi", "data") && argv[2] in setOf("enable", "disable") -> "wifi"
            argv in listOf(listOf("dumpsys", "activity", "activities"), listOf("dumpsys", "window", "windows")) -> "dumpsys"
            validAlarm(argv) -> "alarm"
            else -> null
        }
    }
    private fun validSettingValue(key: String, value: String): Boolean = when (key) {
        "screen_brightness" -> value.toIntOrNull() in 0..255
        "screen_brightness_mode", "accelerometer_rotation", "low_power", "vibrate_on", "sound_effects_enabled" -> value in setOf("0", "1")
        "font_scale" -> value.toDoubleOrNull()?.let { it.isFinite() && it in 0.5..3.0 } == true
        "user_rotation" -> value.toIntOrNull() in 0..3
        "screen_off_timeout" -> value.toIntOrNull() in 1_000..3_600_000
        "animator_duration_scale", "transition_animation_scale", "window_animation_scale" ->
            value.toDoubleOrNull()?.let { it.isFinite() && it in 0.0..10.0 } == true
        else -> false
    }
    private fun validAlarm(argv: List<String>): Boolean {
        if (argv.take(3) != listOf("am", "start", "-a")) return false
        val timer = argv.getOrNull(3) == "android.intent.action.SET_TIMER"
        if (!timer && argv.getOrNull(3) != "android.intent.action.SET_ALARM") return false
        val extras = argv.drop(4).chunked(3)
        if (extras.any { it.size != 3 } || extras.map { it[1] }.distinct().size != extras.size) return false
        val prefix = "android.intent.extra.alarm."
        val expected = if (timer) setOf("LENGTH", "SKIP_UI") else setOf("HOUR", "MINUTES", "SKIP_UI")
        val keys = extras.map { it[1].removePrefix(prefix) }.toSet()
        if (keys != expected && keys != expected + "MESSAGE") return false
        return extras.all { (type, key, value) ->
            if (!key.startsWith(prefix)) false else when (key.removePrefix(prefix)) {
                "LENGTH" -> type == "--ei" && value.toIntOrNull() in 1..86_400
                "HOUR" -> type == "--ei" && value.toIntOrNull() in 0..23
                "MINUTES" -> type == "--ei" && value.toIntOrNull() in 0..59
                "SKIP_UI" -> type == "--ez" && value == "true"
                "MESSAGE" -> type == "--es"
                else -> false
            }
        }
    }
}
