package me.rerere.rikkahub.ui.pages.chat

import kotlinx.coroutines.CancellationException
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
        var paused = false
        var autoFinish = true
        var fallbackText = "HTTP final"
        override fun start(onTranscriptChange: (String) -> Unit) {
            state.value = ASRState(status = ASRStatus.Listening)
        }
        override fun stop() {
            stopped = true
            paused = true
            state.value = state.value.copy(status = if (autoFinish) ASRStatus.Idle else ASRStatus.Stopping,
                transcript = if (autoFinish) state.value.transcript.ifBlank { fallbackText } else state.value.transcript)
        }
        override fun dispose() { disposed = true; paused = true }
        override fun pauseCapture() { paused = true }
        fun finish(text: String) {
            state.value = state.value.copy(transcript = text, voiceTurn = ASRVoiceTurn("a", true, text),
                status = if (stopped) ASRStatus.Idle else state.value.status)
        }
    }
    private class Rig(val scope: TestScope) {
        val recorders = mutableListOf<FakeAsr>()
        val sent = mutableListOf<String>()
        val answers = mutableListOf<Pair<VoiceCallQuestion, String>>()
        val reply = CompletableDeferred<String?>()
        val playback = CompletableDeferred<Unit>()
        val spoken = mutableListOf<String>()
        var playing = false
        var failCancelledPlayback = false
        var completeCancelledPlayback = false
        val call = VoiceCallController(scope.backgroundScope, {
            sent.add(it); reply
        }, { scope.testScheduler.currentTime })
        fun start(server: Boolean = true, greeting: String = "") = call.start(
            createAsr = { FakeAsr().also { recorders.add(it) } }, serverVad = server,
            speak = {
                spoken.add(it); playing = true
                try { playback.await() } catch (e: CancellationException) {
                    if (failCancelledPlayback) error("obsolete playback error")
                    if (!completeCancelledPlayback) throw e
                } finally { playing = false }
            },
            stopSpeaking = { playing = false }, isPlaying = { playing }, greeting = greeting,
            answerQuestion = { q, text -> answers += q to text })
        fun hold() { call.holdStart() }
    }

    @Test fun enteringCallAndReleasingWithoutPressNeverOpenMicrophone() = runTest {
        val r = Rig(this); r.start(); runCurrent()
        assertTrue(r.call.state.value.idle)
        assertFalse(r.call.state.value.holding)
        r.call.holdEnd(); advanceTimeBy(1000); runCurrent()
        assertTrue(r.recorders.isEmpty()); assertTrue(r.sent.isEmpty())
        r.call.stop()
    }

    @Test fun greetingIsPlaybackOnlyAndEndsIdleWithoutCapture() = runTest {
        val r = Rig(this); r.start(greeting = "greeting"); runCurrent()
        assertEquals(listOf("greeting"), r.spoken)
        assertTrue(r.recorders.isEmpty()); assertTrue(r.sent.isEmpty())
        r.playback.complete(Unit); runCurrent()
        assertTrue(r.call.state.value.idle); assertTrue(r.recorders.isEmpty())
        r.call.stop()
    }

    @Test fun serverFinalWaitsForReleaseAndReplyPlaybackDoesNotReopenCapture() = runTest {
        val r = Rig(this); r.start(); r.hold(); runCurrent()
        val asr = r.recorders.single()
        asr.finish("hello there"); advanceTimeBy(1000); runCurrent()
        assertEquals("hello there", r.call.state.value.transcript)
        assertTrue(r.sent.isEmpty()); assertFalse(asr.stopped)
        r.call.holdEnd(); advanceTimeBy(80); runCurrent()
        assertTrue(asr.paused); assertTrue(asr.disposed)
        assertEquals(listOf("hello there"), r.sent)
        r.reply.complete("answer"); runCurrent()
        assertEquals(listOf("answer"), r.spoken); assertEquals(1, r.recorders.size)
        r.playback.complete(Unit); runCurrent()
        assertTrue(r.call.state.value.idle); assertEquals(1, r.recorders.size)
        r.call.stop()
    }

    @Test fun httpReleaseStopsMicrophoneBeforeWaitingForFinalText() = runTest {
        val r = Rig(this); r.start(server = false); r.hold(); runCurrent()
        val asr = r.recorders.single(); asr.autoFinish = false
        r.call.holdEnd(); advanceTimeBy(80); runCurrent()
        assertTrue(asr.stopped); assertTrue(asr.paused); assertTrue(r.sent.isEmpty())
        assertEquals(VoicePhase.Transcribing, r.call.state.value.phase)
        asr.finish("HTTP complete"); runCurrent()
        assertEquals(listOf("HTTP complete"), r.sent)
        r.call.stop()
    }

    @Test fun cancelHoldDisposesAndDiscardsLateTranscript() = runTest {
        val r = Rig(this); r.start(); r.hold(); runCurrent()
        val old = r.recorders.single()
        r.call.cancelHold(); runCurrent(); old.finish("must not send")
        advanceTimeBy(1000); runCurrent()
        assertTrue(old.disposed); assertTrue(r.sent.isEmpty()); assertTrue(r.call.state.value.idle)
        r.hold(); runCurrent(); assertEquals(2, r.recorders.size)
        r.call.stop()
    }

    @Test fun muteDisposesAndUnmuteDoesNotAutomaticallyOpenMicrophone() = runTest {
        val r = Rig(this); r.start(); r.hold(); runCurrent()
        val old = r.recorders.single()
        r.call.setMuted(true); assertTrue(old.disposed)
        old.finish("late transcript"); r.call.holdEnd(); runCurrent()
        assertTrue(r.sent.isEmpty())
        r.hold(); runCurrent(); assertEquals(1, r.recorders.size)
        r.call.setMuted(false); runCurrent(); assertEquals(1, r.recorders.size)
        r.hold(); runCurrent(); assertEquals(2, r.recorders.size)
        r.call.setMuted(false); runCurrent(); assertFalse(r.recorders.last().disposed)
        r.call.stop()
    }

    @Test fun holdInterruptsPlaybackImmediatelyAndStartsCapture() = runTest {
        val r = Rig(this); r.start(greeting = "greeting"); runCurrent()
        r.hold(); runCurrent()
        assertFalse(r.playing); assertTrue(r.call.state.value.holding)
        assertEquals(1, r.recorders.size); assertFalse(r.reply.isCancelled)
        r.recorders.single().finish("new message"); r.call.holdEnd()
        advanceTimeBy(80); runCurrent(); assertEquals(listOf("new message"), r.sent)
        r.call.stop()
    }

    @Test fun mutedHoldInterruptsPlaybackWithoutCapture() = runTest {
        val r = Rig(this); r.start(greeting = "greeting"); runCurrent()
        r.call.setMuted(true); r.hold(); runCurrent()
        assertFalse(r.playing); assertTrue(r.recorders.isEmpty()); assertTrue(r.call.state.value.idle)
        r.call.holdEnd(); r.call.setMuted(false); runCurrent()
        assertTrue(r.recorders.isEmpty())
        r.hold(); runCurrent(); assertEquals(1, r.recorders.size)
        r.call.stop()
    }

    @Test fun obsoletePlaybackFailureCannotOverwriteNewCaptureState() = runTest {
        val r = Rig(this); r.failCancelledPlayback = true
        r.start(greeting = "greeting"); runCurrent(); r.hold(); runCurrent()
        assertTrue(r.call.state.value.holding); assertNull(r.call.state.value.error)
        assertEquals(VoicePhase.Listening, r.call.state.value.phase)
        r.call.stop()
    }

    @Test fun obsoletePlaybackCompletionCannotReturnNewCaptureToIdle() = runTest {
        val r = Rig(this); r.completeCancelledPlayback = true
        r.start(greeting = "greeting"); runCurrent(); r.hold(); runCurrent()
        assertTrue(r.call.state.value.holding); assertFalse(r.call.state.value.idle)
        assertEquals(1, r.recorders.size); assertFalse(r.recorders.single().disposed)
        r.call.stop()
    }

    @Test fun serverSegmentsAreKeptUntilReleaseInsteadOfUsingOnlyFirstFinal() = runTest {
        val r = Rig(this); r.start(); r.hold(); runCurrent()
        val asr = r.recorders.single(); asr.finish("first segment")
        asr.state.value = asr.state.value.copy(transcript = "first segment second segment")
        advanceTimeBy(1000); runCurrent(); assertTrue(r.sent.isEmpty())
        r.call.holdEnd(); advanceTimeBy(80); runCurrent()
        assertEquals(listOf("first segment second segment"), r.sent)
        r.call.stop()
    }

    @Test fun approvalStopsCaptureAndFinishingApprovalDoesNotReopenIt() = runTest {
        val r = Rig(this); r.start(); r.hold(); runCurrent()
        r.call.approval(true); runCurrent()
        assertTrue(r.recorders.single().disposed); assertTrue(r.call.state.value.awaitingApproval)
        r.hold(); runCurrent(); assertEquals(1, r.recorders.size)
        r.call.approval(false); runCurrent()
        assertTrue(r.call.state.value.idle); assertEquals(1, r.recorders.size)
        r.hold(); runCurrent(); assertEquals(2, r.recorders.size)
        r.call.stop()
    }

    @Test fun askUserPlaysQuestionThenWaitsForHeldAnswer() = runTest {
        val r = Rig(this); r.start(); runCurrent()
        val question = VoiceCallQuestion("tool:choice", "choice", "Choose a color")
        r.call.approval(true, question); runCurrent()
        assertEquals(listOf("Choose a color"), r.spoken); assertTrue(r.recorders.isEmpty())
        r.playback.complete(Unit); runCurrent(); assertTrue(r.call.state.value.idle)
        r.hold(); runCurrent(); r.recorders.single().finish("blue")
        advanceTimeBy(80); runCurrent(); assertTrue(r.answers.isEmpty())
        r.call.holdEnd(); advanceTimeBy(80); runCurrent()
        assertEquals(listOf(question to "blue"), r.answers); assertTrue(r.sent.isEmpty())
        r.call.approval(false); runCurrent()
        assertTrue(r.call.state.value.idle); assertEquals(1, r.recorders.size)
        r.call.stop()
    }

    @Test fun hangupDoesNotCancelAlreadyQueuedConversationTurn() = runTest {
        val r = Rig(this); r.start(); r.hold(); runCurrent()
        r.recorders.single().finish("keep this message"); r.call.holdEnd()
        advanceTimeBy(80); runCurrent(); assertEquals(listOf("keep this message"), r.sent)
        r.call.stop(); runCurrent(); assertFalse(r.reply.isCancelled)
        r.reply.complete("late response"); runCurrent()
        assertTrue(r.spoken.isEmpty()); assertEquals(VoicePhase.Off, r.call.state.value.phase)
    }

    @Test fun cancelledQueuedReplyEndsObservationWithoutGettingStuckWaiting() = runTest {
        val r = Rig(this); r.start(); r.hold(); runCurrent()
        r.recorders.single().finish("question"); r.call.holdEnd(); advanceTimeBy(80); runCurrent()
        r.reply.cancel(); runCurrent()
        assertEquals(VoicePhase.Error, r.call.state.value.phase)
        assertTrue(r.recorders.all { it.disposed }); r.call.stop()
    }

    @Test fun silentReplyAndShortInputReturnIdleWithoutOpeningCapture() = runTest {
        val r = Rig(this); r.start(); r.hold(); runCurrent()
        r.recorders.single().finish("嗯"); r.call.holdEnd(); advanceTimeBy(80); runCurrent()
        assertTrue(r.sent.isEmpty()); assertTrue(r.call.state.value.idle)
        r.hold(); runCurrent(); r.recorders.last().finish("hello"); r.call.holdEnd()
        advanceTimeBy(80); runCurrent(); r.reply.complete(null); runCurrent()
        assertTrue(r.call.state.value.idle); assertEquals(2, r.recorders.size)
        r.call.stop()
    }

    @Test fun noAmplitudeOrSilenceCanSubmitWhileButtonIsHeld() = runTest {
        val r = Rig(this); r.start(server = false); r.hold(); runCurrent()
        val asr = r.recorders.single()
        asr.state.value = asr.state.value.copy(amplitudes = listOf(0.8f))
        advanceTimeBy(500); runCurrent()
        asr.state.value = asr.state.value.copy(amplitudes = listOf(0f), transcript = "still holding")
        advanceTimeBy(1500); runCurrent()
        assertFalse(asr.stopped); assertTrue(r.sent.isEmpty()); assertTrue(r.call.state.value.holding)
        r.call.stop()
    }
}
