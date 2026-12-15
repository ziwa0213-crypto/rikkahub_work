package me.rerere.tts.provider

import java.time.Instant
import org.junit.Assert.*
import org.junit.Test

class VolcengineVoiceListTest {
    @Test fun signsFixedOfficialEndpointWithIndependentCredentials() {
        val setting = TTSProviderSetting.Volcengine(baseUrl = "https://relay.invalid", apiKey = "synthesis-only",
            listSpeakersAccessKey = "test-ak", listSpeakersSecretKey = "test-sk")
        val request = buildVolcengineVoiceListRequest(setting, 1, Instant.parse("2026-12-15T01:02:03Z"))
        assertEquals("open.volcengineapi.com", request.url.host)
        assertEquals("ListSpeakers", request.url.queryParameter("Action"))
        assertEquals("2025-05-20", request.url.queryParameter("Version"))
        assertEquals("20261215T010203Z", request.header("X-Date"))
        assertTrue(request.header("Authorization")!!.endsWith("Signature=2ae358fe6176b2bec628ab9b8f3efba384aaca4f64ae4a9815699540599bccf5"))
        assertFalse(request.headers.toString().contains("test-sk"))
        assertFalse(request.headers.toString().contains("synthesis-only"))
        assertEquals("https://relay.invalid", setting.baseUrl)
    }

    @Test fun refusesMissingListCredentialsRatherThanReusingSynthesisKey() {
        assertThrows(IllegalArgumentException::class.java) {
            buildVolcengineVoiceListRequest(TTSProviderSetting.Volcengine(apiKey = "synthesis-only"), 1)
        }
    }
}
