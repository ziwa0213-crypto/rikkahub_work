package me.rerere.rikkahub.service.character

import android.content.ComponentName
import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import kotlinx.coroutines.CancellationException
import me.rerere.rikkahub.service.pulse.PulseNotificationListenerService

data class PresenceMedia(val packageName: String, val title: String, val artist: String) {
    val key get() = "$packageName|$title|$artist"
}
object PresenceMediaProbe {
    fun current(context: Context): PresenceMedia? = try {
        val manager = context.getSystemService(MediaSessionManager::class.java)
        val controller = manager.getActiveSessions(ComponentName(context, PulseNotificationListenerService::class.java))
            .firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
        val metadata = controller?.metadata
        if (controller == null || metadata == null) {
            null
        } else {
            PresenceMedia(
                controller.packageName,
                PresenceText.clean(metadata.getString(MediaMetadata.METADATA_KEY_TITLE).orEmpty(), 40),
                PresenceText.clean(metadata.getString(MediaMetadata.METADATA_KEY_ARTIST).orEmpty(), 40)
            )
        }
    } catch (error: CancellationException) {
        throw error
    } catch (_: Exception) {
        null
    }
}
