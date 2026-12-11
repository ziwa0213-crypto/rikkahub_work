package me.rerere.rikkahub.service.character

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.*
import me.rerere.rikkahub.data.model.PresenceConfig
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.uuid.Uuid

internal enum class PresenceRead { NOW, NOTIFICATIONS, MEDIA, SCREEN, SCREENSHOT }

/** Device access lives behind this boundary so privacy gates run before any content is read. */
internal interface PresenceSenseSource {
    suspend fun config(id: Uuid): PresenceConfig?
    suspend fun independentAllowed(id: Uuid, kind: PresenceRead): Boolean = true
    suspend fun foregroundPackage(): String?
    fun sensitive(config: PresenceConfig, packageName: String?): Boolean
    fun screen(): String
    fun foregroundPermission(): Boolean
    fun appLabel(packageName: String): String
    fun notifications(config: PresenceConfig, limit: Int): List<CharacterNotification>
    fun media(): PresenceMedia?
    suspend fun lastChatAt(id: Uuid): Long?
    fun sampleScreenshot(config: PresenceConfig): Boolean
    suspend fun ensureScreenshotDay()
    fun screenshotUsed(id: Uuid): Int
    fun screenshotAvailable(): Boolean
    fun recordScreenshot(id: Uuid)
    suspend fun screenshot(id: Uuid, config: PresenceConfig, maxChars: Int, explicit: Boolean, onCaptured: suspend () -> Boolean): String?
}

internal fun presenceUnavailable(reason: String) = buildJsonObject { put("unavailable", reason) }

internal fun presenceScreenshotText(text: String, maxChars: Int): JsonObject {
    val limit = maxChars.coerceIn(200, 800)
    val cleaned = PresenceText.clean(text, limit + 1)
    return buildJsonObject {
        put("text", cleaned.take(limit))
        put("truncated", cleaned.length > limit)
    }
}

internal class PresenceSenseReader(
    private val source: PresenceSenseSource,
    private val now: () -> Long = System::currentTimeMillis,
) {
    private val screenshotMutex = Mutex()
    suspend fun read(id: Uuid, kind: PresenceRead, argument: Int = 0, independent: Boolean = false): JsonObject {
        if (independent && !source.independentAllowed(id, kind)) return presenceUnavailable("settings_changed")
        val cfg = source.config(id) ?: return presenceUnavailable("settings_changed")
        if ((!cfg.enabled && !independent) ||
            (independent && kind !in setOf(PresenceRead.NOW, PresenceRead.NOTIFICATIONS))
        ) return presenceUnavailable("settings_changed")
        val pkg = source.foregroundPackage()
        if (source.sensitive(cfg, pkg)) return paused()
        val value = when (kind) {
            PresenceRead.NOW -> snapshot(id, cfg, pkg)
            PresenceRead.NOTIFICATIONS -> notifications(cfg, argument.coerceIn(1, 10))
            PresenceRead.MEDIA -> media(cfg)
            PresenceRead.SCREEN -> screen(id, cfg, pkg)
            PresenceRead.SCREENSHOT -> screenshot(id, cfg, pkg, argument.coerceIn(200, 800), true)
        }
        // OCR and database reads suspend: never return a stale result after revocation or a sensitive-app switch.
        if (source.config(id) != cfg || (independent && !source.independentAllowed(id, kind))) return presenceUnavailable("settings_changed")
        if (source.sensitive(cfg, source.foregroundPackage())) return paused()
        return value
    }

    private fun paused() = buildJsonObject { put("paused", "sensitive_app") }

    private fun app(packageName: String) = buildJsonObject {
        put("package", PresenceText.clean(packageName, 120))
        put("label", PresenceText.clean(source.appLabel(packageName), 40))
    }

    private fun notifications(cfg: PresenceConfig, limit: Int): JsonObject {
        if (!cfg.notificationEnabled) return presenceUnavailable("notification_disabled")
        if (cfg.notificationWhitelist.isEmpty()) return buildJsonObject {
            put("items", buildJsonArray {})
            put("unavailable", "no_whitelist")
        }
        return buildJsonObject {
            put("items", buildJsonArray {
                source.notifications(cfg, limit).asReversed().forEach { item -> add(buildJsonObject {
                    put("app", app(item.packageName))
                    put("title", PresenceText.clean(item.title, 40))
                    put("text", PresenceText.clean(item.text, 80))
                    put("posted_minutes_ago", ((now() - item.at) / 60_000).coerceAtLeast(0))
                }) }
            })
        }
    }

    private fun media(cfg: PresenceConfig): JsonObject {
        if (!cfg.mediaEnabled) return presenceUnavailable("media_disabled")
        val playing = source.media()
        return buildJsonObject {
            put("playing", playing != null)
            playing?.let {
                put("app", app(it.packageName))
                put("title", PresenceText.clean(it.title, 40))
                put("artist", PresenceText.clean(it.artist, 40))
            }
        }
    }

    private suspend fun screen(id: Uuid, cfg: PresenceConfig, pkg: String?): JsonObject {
        val last = source.lastChatAt(id)
        return buildJsonObject {
            put("screen", source.screen())
            if (cfg.foregroundDetect) {
                if (pkg != null) put("foreground_app", app(pkg))
                else if (!source.foregroundPermission()) put("foreground_unavailable", "permission")
            }
            last?.let { put("since_last_chat_minutes", ((now() - it) / 60_000).coerceAtLeast(0)) }
        }
    }

    private suspend fun screenshot(id: Uuid, cfg: PresenceConfig, pkg: String?, maxChars: Int, explicit: Boolean): JsonObject {
        if (!cfg.screenshotEnabled) return presenceUnavailable("screenshot_disabled")
        if (pkg == null || pkg !in cfg.screenshotWhitelist) return presenceUnavailable("app_not_whitelisted")
        if (source.screen() != "in_use") return presenceUnavailable("screen_not_in_use")
        if (!explicit && !source.sampleScreenshot(cfg)) return presenceUnavailable("not_sampled")
        return screenshotMutex.withLock {
            source.ensureScreenshotDay()
            if (source.config(id) != cfg) return@withLock presenceUnavailable("settings_changed")
            if (source.screenshotUsed(id) >= screenshotDailyLimit(cfg)) return@withLock presenceUnavailable("daily_limit")
            if (!source.screenshotAvailable()) return@withLock presenceUnavailable("no_accessibility")
            suspend fun screenAllowed() = source.foregroundPackage() == pkg && source.screen() == "in_use" && !source.sensitive(cfg, pkg)
            if (!screenAllowed()) return@withLock presenceUnavailable("screen_changed")
            val text = source.screenshot(id, cfg, maxChars, explicit) {
                val allowed = source.config(id) == cfg && screenAllowed()
                // Preserve the conservative automatic-capture accounting. Explicit tools count successful OCR.
                if (allowed && !explicit) source.recordScreenshot(id)
                allowed
            } ?: return@withLock presenceUnavailable("ocr_failed")
            if (explicit) source.recordScreenshot(id)
            presenceScreenshotText(text, maxChars)
        }
    }

    private suspend fun snapshot(id: Uuid, cfg: PresenceConfig, pkg: String?): JsonObject {
        val playing = if (cfg.mediaEnabled) source.media() else null
        val notifications = if (cfg.notificationEnabled) source.notifications(cfg, 5) else emptyList()
        val last = source.lastChatAt(id)
        val vision = screenshot(id, cfg, pkg, 500, false)["text"]?.jsonPrimitive?.contentOrNull
        // Keep the published presence_now names AND value types, including string-valued app fields.
        return buildJsonObject {
            put("time", Instant.ofEpochMilli(now()).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))
            put("screen", source.screen())
            if (cfg.foregroundDetect && pkg != null) put("foreground_app", PresenceText.clean(pkg, 120))
            playing?.let { put("media", buildJsonObject {
                put("app", PresenceText.clean(it.packageName, 120))
                put("title", PresenceText.clean(it.title, 40))
                put("artist", PresenceText.clean(it.artist, 40))
                put("playing", true)
            }) }
            if (notifications.isNotEmpty()) put("recent_notifications", buildJsonArray {
                notifications.forEach { item -> add(buildJsonObject {
                    put("app", PresenceText.clean(item.app, 40))
                    put("title", PresenceText.clean(item.title, 40))
                    put("text", PresenceText.clean(item.text, 80))
                }) }
            })
            last?.let { put("since_last_chat_minutes", ((now() - it) / 60_000).coerceAtLeast(0)) }
            vision?.let { put("vision", PresenceText.clean(it, 500)) }
        }
    }
}
