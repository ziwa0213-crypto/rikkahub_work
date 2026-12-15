package me.rerere.rikkahub.ui.pages.chat

import org.junit.Assert.*
import org.junit.Test

class VoiceCallPolicyTest {
    @Test fun playingNeeds320msAndStartupGuard() {
        val gate = VoiceCallSpeechGate()
        gate.playbackStarted(0)
        assertFalse(gate.sample(0, true, "你好", false, true).interrupt)
        assertFalse(gate.sample(199, true, "你好", false, true).interrupt)
        assertFalse(gate.sample(319, true, "你好", false, true).interrupt)
        assertTrue(gate.sample(320, true, "你好", false, true).interrupt)
    }
    @Test fun oldContinuousSpeechGets800msButPauseReleasesProtection() {
        val gate = VoiceCallSpeechGate()
        gate.sample(0, true, "你好", false, false)
        gate.playbackStarted(100)
        assertFalse(gate.sample(899, true, "你好", false, true).interrupt)
        assertTrue(gate.sample(900, true, "你好", false, true).interrupt)
        gate.sample(1000, false, "", false, true)
        gate.sample(1001, true, "新的话", false, true)
        assertTrue(gate.sample(1321, true, "新的话", false, true).interrupt)
    }
    @Test fun localEndpointRequiresStableTextSilenceAndTwoCharacters() {
        val gate = VoiceCallSpeechGate()
        gate.sample(0, true, "你好", false, false)
        gate.sample(100, false, "你好", false, false)
        assertFalse(gate.sample(799, false, "你好", false, false).finish)
        assertTrue(gate.sample(800, false, "你好", false, false).finish)
        assertFalse(gate.sample(900, false, "嗯", false, false).finish)
    }
    @Test fun mutedNeverFinishesOrInterruptsAndResetsVoiceEvidence() {
        val gate = VoiceCallSpeechGate()
        gate.sample(0, true, "你好", false, true)
        assertEquals(VoiceCallSpeechGate.Decision(), gate.sample(1000, true, "你好", true, true))
        assertFalse(gate.sample(1001, true, "你好", false, true).interrupt)
    }
    @Test fun removesActionsBeforeSpeech() {
        assertEquals("你好。", filterVoiceCallSpeech("*挥手*你好。（微笑）"))
    }
}
