package me.rerere.rikkahub.service.pulse

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.CancellationException
import me.rerere.rikkahub.service.character.CharacterNotification
import me.rerere.rikkahub.service.character.CharacterPresenceInbox
import me.rerere.rikkahub.service.character.CharacterPresenceRuntime
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

class PulseNotificationListenerService : NotificationListenerService(), KoinComponent {
    private val characterRuntime: CharacterPresenceRuntime by inject()
    override fun onListenerConnected() {
        super.onListenerConnected()
        PulseNotificationInbox.connected = true
        CharacterPresenceInbox.connected = true
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        PulseNotificationInbox.connected = false
        PulseNotificationInbox.buffer.clear()
        CharacterPresenceInbox.connected = false
        CharacterPresenceInbox.clear()
    }

    override fun onDestroy() {
        PulseNotificationInbox.connected = false
        PulseNotificationInbox.buffer.clear()
        CharacterPresenceInbox.connected = false
        CharacterPresenceInbox.clear()
        super.onDestroy()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        sbn ?: return
        val settings = PulseNotificationInbox.settingsProvider?.invoke()?.settingsFlow?.value ?: return
        if (settings.init) return
        val pulseOn = settings.pulse.enableNotificationReading
        val characterOn = settings.characters.any {
            (it.presence.enabled || me.rerere.rikkahub.data.ai.tools.local.LocalToolOption.PresenceNotifications in it.localTools) &&
                it.presence.notificationEnabled
        }
        if (!pulseOn && !characterOn) return
        val notification = sbn.notification
        if (sbn.packageName == packageName || sbn.isOngoing ||
            notification.flags and Notification.FLAG_GROUP_SUMMARY != 0) {
            return
        }
        val label = try {
            packageManager.getApplicationLabel(packageManager.getApplicationInfo(sbn.packageName, 0)).toString()
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            sbn.packageName
        }
        val title = notification.extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
        val text = notification.extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()
        if (pulseOn) {
            PulseNotificationInbox.buffer.offer(
                settings.pulse,
                packageName,
                sbn.packageName,
                label,
                sbn.postTime,
                title,
                text,
            )
        }
        if (characterOn && sbn.packageName !in setOf("android", "com.android.systemui")) {
            val foregroundPackage = me.rerere.rikkahub.service.character.PresenceForegroundProbe.current(this)
            val characterMayRead = settings.characters.any { character ->
                (character.presence.enabled || me.rerere.rikkahub.data.ai.tools.local.LocalToolOption.PresenceNotifications in character.localTools) &&
                    character.presence.notificationEnabled &&
                    sbn.packageName in character.presence.notificationWhitelist &&
                    !me.rerere.rikkahub.service.character.SensitiveAppPolicy.isSensitive(
                        this,
                        character.presence,
                        foregroundPackage
                    )
            }
            if (characterMayRead && (!title.isNullOrBlank() || !text.isNullOrBlank())) {
                CharacterPresenceInbox.offer(
                    CharacterNotification(sbn.packageName, label, sbn.postTime, title.orEmpty(), text.orEmpty()),
                    settings.characters
                )
                characterRuntime.onNotification(sbn.packageName)
            }
        }
    }
}
