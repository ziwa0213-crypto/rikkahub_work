package me.rerere.rikkahub.ui.pages.chat

import org.junit.Assert.*
import org.junit.Test

class VoiceCallPolicyTest {
    @Test fun speechEvidenceRequires120ms() {
        val gate = VoiceCallSpeechGate()
        gate.sample(0, true, "你好", false)
        assertFalse(gate.speechEstablished(119))
        assertTrue(gate.speechEstablished(120))
    }
    @Test fun localEndpointRequiresStableTextSilenceAndTwoCharacters() {
        val gate = VoiceCallSpeechGate()
        gate.sample(0, true, "你好", false)
        gate.sample(100, false, "你好", false)
        assertFalse(gate.sample(799, false, "你好", false).finish)
        assertTrue(gate.sample(800, false, "你好", false).finish)
        assertFalse(gate.sample(900, false, "嗯", false).finish)
    }
    @Test fun mutedNeverFinishesAndResetsVoiceEvidence() {
        val gate = VoiceCallSpeechGate()
        gate.sample(0, true, "你好", false)
        assertEquals(VoiceCallSpeechGate.Decision(), gate.sample(1000, true, "你好", true))
        assertFalse(gate.speechEstablished(1001))
    }
    @Test fun removesActionsBeforeSpeech() {
        assertEquals("你好。", filterVoiceCallSpeech("*挥手*你好。（微笑）"))
    }
}
