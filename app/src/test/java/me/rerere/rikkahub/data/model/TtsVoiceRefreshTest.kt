package me.rerere.rikkahub.data.model

import me.rerere.tts.provider.TTSProviderSetting
import org.junit.Assert.*
import org.junit.Test

class TtsVoiceRefreshTest {
    @Test fun parsesOfficialListShapeAndRetainsTotalForPagination() {
        val (voices, total) = parseVolcengineVoices("""{"ResponseMetadata":{},"Result":{"Total":201,"Speakers":[{"Name":"sample","VoiceType":"voice-id","Gender":"Female"}]}}""")
        assertEquals(201, total)
        assertEquals(listOf(TtsVoice("volcengine", "voice-id", "sample")), voices)
    }
    @Test fun serviceErrorsAreNotSuccessfulEmptyLists() {
        assertThrows(IllegalStateException::class.java) {
            parseVolcengineVoices("""{"ResponseMetadata":{"Error":{"Code":"SignatureDoesNotMatch"}}}""")
        }
    }
    @Test fun onlyConfiguredListCredentialsEnableRefresh() {
        assertFalse(canRefreshTtsVoices(TTSProviderSetting.Volcengine(apiKey = "synthesis-key")))
        assertTrue(canRefreshTtsVoices(TTSProviderSetting.Volcengine(listSpeakersAccessKey = "ak", listSpeakersSecretKey = "sk")))
    }
    @Test fun elevenLabsDuplicatesAreRemovedAndNoAudioIsRequested() {
        val voices = parseElevenLabsVoices("""{"voices":[{"voice_id":"id","name":"sample"},{"voice_id":"id"},{}]}""")
        assertEquals(listOf(TtsVoice("elevenlabs", "id", "sample")), voices)
    }
}
