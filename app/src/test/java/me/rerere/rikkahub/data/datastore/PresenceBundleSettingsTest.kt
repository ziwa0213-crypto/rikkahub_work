package me.rerere.rikkahub.data.datastore

import androidx.datastore.preferences.core.mutablePreferencesOf
import me.rerere.rikkahub.data.ai.tools.local.LocalToolOption
import me.rerere.rikkahub.data.model.Character
import me.rerere.rikkahub.data.model.PresenceConfig
import me.rerere.rikkahub.utils.JsonInstant
import org.junit.Assert.*
import org.junit.Test
import kotlin.uuid.Uuid

class PresenceBundleSettingsTest {
    @Test fun `legacy cards get read tools once and explicit later opt-out survives normalization`() {
        val old = JsonInstant.decodeFromString<Settings>("""{"characters":[{"name":"Old","localTools":[]}]}""")
        val migrated = old.normalized()
        assertTrue(migrated.presenceToolsMigrated)
        val card = migrated.characters.single()
        assertEquals(listOf(LocalToolOption.PresenceNow, LocalToolOption.PresenceNotifications), card.localTools)
        val disabled = migrated.copy(characters = listOf(card.copy(localTools = emptyList()))).normalized()
        assertTrue(disabled.characters.single().localTools.isEmpty())
        assertFalse(Character().presence.enabled)
        assertTrue(Character().localTools.containsAll(card.localTools))
    }
    @Test fun `settings and character fields round trip through preferences and backups`() {
        val character = Character(presenceConversationId = Uuid.random(), presence = PresenceConfig(
            maxGapMinutes = 60, autoMaxGap = true, screenshotProbability = 35))
        val settings = Settings(characters = listOf(character), presenceToolsMigrated = true,
            shizukuCapabilities = setOf("screenshot", "dumpsys"), experimentalPresenceNextCheck = true)
        val disk = mutablePreferencesOf().apply { putSettings(settings) }.toSettings()
        assertEquals(character, disk.characters.single())
        assertEquals(settings.shizukuCapabilities, disk.shizukuCapabilities)
        assertTrue(disk.presenceToolsMigrated)
        assertTrue(disk.experimentalPresenceNextCheck)
        val restored = JsonInstant.decodeFromString<Settings>(JsonInstant.encodeToString(settings))
        assertEquals(character, restored.characters.single())
        assertEquals(settings.shizukuCapabilities, restored.shizukuCapabilities)
        assertTrue(restored.presenceToolsMigrated)
        assertTrue(restored.experimentalPresenceNextCheck)
        assertNull(JsonInstant.decodeFromString<Character>("""{"name":"Old"}""").presenceConversationId)
        assertTrue(Settings().shizukuCapabilities.isEmpty())
        assertFalse(Settings().experimentalPresenceNextCheck)
    }
}
