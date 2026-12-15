package me.rerere.rikkahub.ui.pages.chat

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.*
import me.rerere.asr.*
import org.junit.Assert.*
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class VoiceCallControllerTest {
    private class FakeAsr : ASRController {
        override val state = MutableStateFlow(ASRState())
        var disposed = false
        var stopped = false
        override fun start(onTranscriptChange: (String) -> Unit) {
            state.value = ASRState(status = ASRStatus.Listening)
        }
        override fun stop() {
            stopped = true
            state.value = state.value.copy(status = ASRStatus.Idle, transcript = "HTTP final")
        }
        override fun dispose() { disposed = true }
        override fun pauseCapture() {}
        fun finish(text: String) { state.value = state.value.copy(voiceTurn = ASRVoiceTurn("a", true, text)) }
    }
    private class Rig(val scope: TestScope) {
        val recorders = mutableListOf<FakeAsr>()
        val sent = mutableListOf<String>()
        val reply = CompletableDeferred<String?>()
        val playback = CompletableDeferred<Unit>()
        val spoken = mutableListOf<String>()
        var playing = false
        val call = VoiceCallController(scope.backgroundScope, {
            sent.add(it); reply
        }, { scope.testScheduler.currentTime })
        fun start(server: Boolean = true, greeting: String = "") = call.start(
            createAsr = { FakeAsr().also { recorders.add(it) } }, serverVad = server,
            speak = { spoken.add(it); playing = true; try { playback.await() } finally { playing = false } },
            stopSpeaking = { playing = false }, isPlaying = { playing }, greeting = greeting)
    }

    @Test fun muteDisposesCaptureAndDiscardsLateFinalTranscript() = runTest {
        val r = Rig(this); r.start(); runCurrent()
        val old = r.recorders.single()
        r.call.setMuted(true); old.finish("late transcript")
        runCurrent(); advanceTimeBy(1000); runCurrent()
        assertTrue(old.disposed); assertTrue(r.sent.isEmpty()); assertEquals(1, r.recorders.size)
        r.call.setMuted(false); runCurrent()
        assertEquals(2, r.recorders.size)
        r.call.stop()
    }

    @Test fun replyIsSpokenAndMutedPlaybackDoesNotReopenMicrophone() = runTest {
        val r = Rig(this); r.start(); runCurrent()
        r.recorders.last().finish("hello there"); advanceTimeBy(80); runCurrent()
        assertEquals(listOf("hello there"), r.sent)
        r.reply.complete("answer"); runCurrent()
        assertEquals(listOf("answer"), r.spoken)
        assertEquals(VoicePhase.Speaking, r.call.state.value.phase)
        r.call.setMuted(true); runCurrent()
        val count = r.recorders.size
        r.playback.complete(Unit); runCurrent()
        assertEquals(count, r.recorders.size)
        assertTrue(r.recorders.all { it.disposed })
        r.call.stop()
    }

    @Test fun httpEndpointStopsBeforeWaitingForFirstTranscript() = runTest {
        val r = Rig(this); r.start(server = false); runCurrent()
        val asr = r.recorders.single()
        asr.state.value = asr.state.value.copy(amplitudes = listOf(0.8f))
        advanceTimeBy(160); runCurrent()
        asr.state.value = asr.state.value.copy(amplitudes = listOf(0f))
        advanceTimeBy(800); runCurrent()
        assertTrue(asr.stopped)
        assertEquals(listOf("HTTP final"), r.sent)
        r.call.stop()
    }

    @Test fun greetingIsPlaybackOnlyAndApprovalClosesCapture() = runTest {
        val r = Rig(this); r.start(greeting = "greeting"); runCurrent()
        assertEquals(listOf("greeting"), r.spoken); assertTrue(r.sent.isEmpty())
        r.call.approval(true); runCurrent()
        assertTrue(r.recorders.all { it.disposed })
        assertTrue(r.call.state.value.awaitingApproval)
        r.call.stop(); runCurrent()
        assertEquals(VoicePhase.Off, r.call.state.value.phase)
    }

    @Test fun playbackCanBeInterruptedWithoutCancellingCompletedChatReply() = runTest {
        val r = Rig(this); r.start(greeting = "greeting"); runCurrent()
        r.call.interrupt(); runCurrent()
        assertFalse(r.playing)
        assertEquals(VoicePhase.Listening, r.call.state.value.phase)
        assertFalse(r.reply.isCancelled)
        r.call.stop()
    }

    @Test fun hangupDoesNotCancelAlreadyQueuedConversationTurn() = runTest {
        val r = Rig(this)
        r.start()
        runCurrent()
        r.recorders.last().finish("keep this message")
        advanceTimeBy(80)
        runCurrent()
        assertEquals(listOf("keep this message"), r.sent)
        r.call.stop()
        runCurrent()
        assertFalse(r.reply.isCancelled)
        r.reply.complete("late response")
        runCurrent()
        assertTrue(r.spoken.isEmpty())
        assertEquals(VoicePhase.Off, r.call.state.value.phase)
    }

    @Test fun cancelledQueuedReplyEndsObservationWithoutGettingStuckWaiting() = runTest {
        val r = Rig(this)
        r.start()
        runCurrent()
        r.recorders.last().finish("question")
        advanceTimeBy(80)
        runCurrent()
        r.reply.cancel()
        runCurrent()
        assertEquals(VoicePhase.Error, r.call.state.value.phase)
        assertTrue(r.recorders.all { it.disposed })
        r.call.stop()
    }

    @Test fun shortHttpNoiseDoesNotEndRecordingOrSubmitATurn() = runTest {
        val r = Rig(this)
        r.start(server = false)
        runCurrent()
        val asr = r.recorders.single()
        asr.state.value = asr.state.value.copy(amplitudes = listOf(0.8f))
        advanceTimeBy(40)
        runCurrent()
        asr.state.value = asr.state.value.copy(amplitudes = listOf(0f))
        advanceTimeBy(900)
        runCurrent()
        assertFalse(asr.stopped)
        assertTrue(r.sent.isEmpty())
        r.call.setMuted(false)
        runCurrent()
        assertFalse(asr.disposed)
        assertEquals(1, r.recorders.size)
        r.call.stop()
    }
}
