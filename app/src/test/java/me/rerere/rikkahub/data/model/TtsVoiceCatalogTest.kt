package me.rerere.rikkahub.data.model

import me.rerere.tts.provider.TTSProviderSetting
import org.junit.Assert.*
import org.junit.Test
import kotlin.uuid.Uuid
import kotlinx.serialization.json.Json

class TtsVoiceCatalogTest {
    @Test fun legacyCharacterDecodesWithoutVoiceFields() {
        val character = Json.decodeFromString<Character>("""{"name":"legacy"}""")
        assertNull(character.ttsProviderId)
        assertEquals("", character.ttsVoice)
        assertEquals(1f, character.speechRate, 0f)
        assertEquals("", character.voiceGreeting)
    }
    @Test fun explicitProviderAndVoiceUseACopy() {
        val provider = TTSProviderSetting.OpenAI(voice = "alloy")
        val character = Character(ttsProviderId = provider.id, ttsVoice = "nova")
        assertEquals("nova", (TtsVoiceCatalog.resolve(character, listOf(provider), null) as TTSProviderSetting.OpenAI).voice)
        assertEquals("alloy", provider.voice)
    }
    @Test fun blankVoiceUsesProviderDefault() {
        val provider = TTSProviderSetting.Gemini(voiceName = "Kore")
        assertEquals(provider, TtsVoiceCatalog.resolve(Character(ttsProviderId = provider.id), listOf(provider), null))
    }
    @Test fun deletedProviderOnlyCarriesVoiceRecognizedByFallback() {
        val provider = TTSProviderSetting.OpenAI()
        assertEquals(provider, TtsVoiceCatalog.resolve(Character(ttsProviderId = Uuid.random(), ttsVoice = "Kore"), emptyList(), provider))
        assertEquals("nova", (TtsVoiceCatalog.resolve(Character(ttsVoice = "nova"), emptyList(), provider) as TTSProviderSetting.OpenAI).voice)
    }
    @Test fun noProviderDisablesCallAndCatalogIsScopedAndBounded() {
        assertNull(TtsVoiceCatalog.resolve(Character(), emptyList(), null))
        assertEquals(53, TtsVoiceCatalog.builtIn.count { it.provider != "doubao" })
        assertEquals(14, TtsVoiceCatalog.builtIn.count { it.provider == "doubao" })
        assertEquals(TtsVoiceCatalog.builtIn.size, TtsVoiceCatalog.builtIn.distinctBy { it.provider to it.id }.size)
    }
}
