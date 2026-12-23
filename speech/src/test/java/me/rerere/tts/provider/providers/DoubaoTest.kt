package me.rerere.tts.provider.providers

import kotlinx.serialization.json.Json
import me.rerere.tts.model.TTSRequest
import me.rerere.tts.provider.TTSProviderSetting
import me.rerere.tts.provider.TTSProviderException
import okio.Buffer
import org.junit.Assert.*
import org.junit.Test

class DoubaoTest {
    private val setting = TTSProviderSetting.Doubao(apiKey = "example")

    @Test fun defaultsAndProtocol() {
        val provider = Json.decodeFromString<TTSProviderSetting>("""{"type":"doubao"}""")
        assertTrue(provider is TTSProviderSetting.Doubao)
        assertEquals("seed-tts-2.0", (provider as TTSProviderSetting.Doubao).resourceId)
        val request = doubaoRequest(setting, TTSRequest("hello"))
        assertEquals("https://openspeech.bytedance.com/api/v3/plan/tts/unidirectional", request.url.toString())
        assertEquals("example", request.header("X-Api-Key"))
        assertEquals("seed-tts-2.0", request.header("X-Api-Resource-Id"))
        val buffer = Buffer()
        request.body!!.writeTo(buffer)
        assertEquals("""{"user":{"uid":"rikkahub"},"req_params":{"text":"hello","speaker":"zh_female_cancan_uranus_bigtts","audio_params":{"format":"mp3","sample_rate":24000}}}""", buffer.readUtf8())
        assertTrue(Json.decodeFromString<TTSProviderSetting>("""{"type":"volcengine"}""") is TTSProviderSetting.Volcengine)
    }

    @Test fun decodesPaddedChunksAndIgnoresMetadata() {
        val chunk = decodeDoubaoAudio(setting, """{"code":0,"data":"AQ=="}{"meta":{"text":"}"}}{"code":0,"data":"AgM="}{"code":20000000}""")
        assertArrayEquals(byteArrayOf(1,2,3), chunk.data)
        assertEquals(24000, chunk.sampleRate)
        assertTrue(chunk.isLast)
    }

    @Test fun errorsDiscardPartialAudio() {
        for (code in listOf(55000000, 45000030)) {
            val error = assertThrows(TTSProviderException::class.java) {
                decodeDoubaoAudio(setting, """{"code":0,"data":"AQ=="}{"code":$code}{"code":20000000}""")
            }
            assertTrue(error.message!!.contains("seed-tts-2.0"))
        }
        assertThrows(TTSProviderException::class.java) { decodeDoubaoAudio(setting, """{"code":20000000}""") }
    }
}
