package me.rerere.tts.controller

import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.junit.Assert.*
import org.junit.Test

class PcmAmplitudeTest {
    @Test fun silentAndFullScaleBuffersHaveDifferentLevelsWithoutConsumption() {
        val silence = ByteBuffer.allocate(16)
        assertEquals(0f, decodedPcmAmplitude(silence, 2), 0f)
        val pcm = ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN)
            .putShort(32767).putShort(-32768).apply { flip() }
        assertEquals(1f, decodedPcmAmplitude(pcm, 2), 0.0001f)
        assertEquals(0, pcm.position())
    }
    @Test fun floatPcmIsFiniteAndUnsupportedEncodingUsesFallback() {
        val pcm = ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN)
            .putFloat(0.5f).putFloat(-0.5f).apply { flip() }
        assertEquals(0.5f, decodedPcmAmplitude(pcm, 4), 0.0001f)
        assertEquals(0.5f, decodedPcmAmplitude(pcm, 99), 0f)
        assertEquals(0f, decodedPcmAmplitude(ByteBuffer.allocate(0), 99), 0f)
    }
}
