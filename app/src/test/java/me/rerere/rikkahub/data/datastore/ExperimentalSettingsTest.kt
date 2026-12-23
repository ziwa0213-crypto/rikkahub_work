package me.rerere.rikkahub.data.datastore

import androidx.datastore.preferences.core.mutablePreferencesOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExperimentalSettingsTest {
    @Test fun `safe mode persists all switches off without touching imported data`() {
        val initial = Settings(experimentalCharacterMode = true, experimentalDeepSeekWeb = true,
            experimentalPresenceNextCheck = true, experimentalVoiceCall = true,
            experimentalTavernRuntime = true, experimentalPluginSystem = true, experimentalNodeService = true,
            experimentalMingli = true, enableTavernMode = true, tavernGlobalScripts = "[custom]",
            tavernThirdPartyDisabled = setOf("disabled"), tavernSelectedPreset = "mine")
        val disk = mutablePreferencesOf()
        disk.putSettings(initial)
        val active = disk.toSettings()
        assertTrue(active.tavernActive)
        val fields = Settings::class.java.declaredFields.filter { it.name.startsWith("experimental") }
        assertEquals(8, fields.size)
        val safe = active.withoutExperimentalFeatures()
        disk.putSettings(safe, active)
        val restored = disk.toSettings()
        for (field in fields) {
            field.isAccessible = true
            assertTrue(field.getBoolean(active))
            assertFalse(field.getBoolean(restored))
            assertFalse(field.getBoolean(mutablePreferencesOf().toSettings()))
        }
        assertFalse(restored.tavernActive)
        assertTrue(restored.enableTavernMode)
        assertEquals(initial.tavernGlobalScripts, restored.tavernGlobalScripts)
        assertEquals(initial.tavernThirdPartyDisabled, restored.tavernThirdPartyDisabled)
        assertEquals(initial.tavernSelectedPreset, restored.tavernSelectedPreset)
    }
}
