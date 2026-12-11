package me.rerere.rikkahub.service.character

import me.rerere.rikkahub.data.datastore.SettingsStore
import me.rerere.rikkahub.data.model.Character
import me.rerere.rikkahub.data.model.PresenceConfig
import me.rerere.rikkahub.data.ai.tools.local.LocalToolOption

data class CharacterNotification(val packageName: String, val app: String, val at: Long, val title: String, val text: String)

/** Never persisted, and never shared with Pulse's queue. */
object CharacterPresenceInbox {
    @Volatile var settingsProvider: (() -> SettingsStore)? = null
    @Volatile var connected = false
    private val queue = ArrayDeque<CharacterNotification>()
    @Synchronized fun clear() = queue.clear()
    @Synchronized fun synchronize(characters: List<Character>) {
        val configs = characters.filter {
            (it.presence.enabled || LocalToolOption.PresenceNotifications in it.localTools) && it.presence.notificationEnabled
        }.map { it.presence }
        val now = System.currentTimeMillis()
        val kept = queue.filter { item -> configs.any { item.packageName in it.notificationWhitelist &&
            item.at >= now - it.notificationRetentionHours.coerceIn(1, 72) * 3_600_000L } }
        queue.clear()
        queue.addAll(kept.takeLast(configs.maxOfOrNull { it.notificationBufferLimit.coerceIn(1, 500) } ?: 0))
    }
    @Synchronized fun offer(item: CharacterNotification, characters: List<Character>) {
        synchronize(characters)
        if (characters.none {
                (it.presence.enabled || LocalToolOption.PresenceNotifications in it.localTools) &&
                    it.presence.notificationEnabled && item.packageName in it.presence.notificationWhitelist
            }) return
        queue.addLast(item.copy(app = PresenceText.clean(item.app, 40), title = PresenceText.clean(item.title, 40), text = PresenceText.clean(item.text, 80)))
        synchronize(characters)
    }
    @Synchronized fun snapshot(cfg: PresenceConfig, limit: Int = 5): List<CharacterNotification> {
        if (!cfg.notificationEnabled) return emptyList()
        val cutoff = System.currentTimeMillis() - cfg.notificationRetentionHours.coerceIn(1, 72) * 3_600_000L
        return queue.filter { it.at >= cutoff && it.packageName in cfg.notificationWhitelist }.takeLast(limit.coerceIn(1, 10))
    }
}
