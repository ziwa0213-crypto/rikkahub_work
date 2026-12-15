package me.rerere.rikkahub.ui.pages.chat

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import me.rerere.asr.ASRController
import me.rerere.asr.ASRStatus

data class VoiceCallState(
    val phase: VoicePhase = VoicePhase.Off,
    val muted: Boolean = false,
    val awaitingApproval: Boolean = false,
    val transcript: String = "",
    val response: String = "",
    val error: String? = null,
) {
    val active: Boolean get() = phase != VoicePhase.Off
}

/** One actor owns capture/playback transitions. No queue item or model request is speculative. */
class VoiceCallController(
    private val scope: CoroutineScope,
    private val enqueue: (String) -> Deferred<String?>,
    private val now: () -> Long,
) {
    private val mutableState = MutableStateFlow(VoiceCallState())
    val state = mutableState.asStateFlow()
    private var session: Job? = null
    private var recorder: ASRController? = null
    private var stopAudio: () -> Unit = {}
    private var events: Channel<Event>? = null
    private var generation = 0L

    private sealed interface Event {
        data class Text(val epoch: Long, val text: String) : Event
        data class Reply(val text: String?) : Event
        data class Played(val epoch: Long) : Event
        data class Failed(val error: Exception) : Event
        data class CaptureFailed(val epoch: Long, val error: Exception) : Event
        data object CaptureChanged : Event
        data object Interrupt : Event
        data object Submit : Event
        data class Approval(val blocked: Boolean, val question: VoiceCallQuestion?) : Event
    }

    fun start(
        createAsr: () -> ASRController,
        serverVad: Boolean,
        speak: suspend (String) -> Unit,
        stopSpeaking: () -> Unit,
        isPlaying: () -> Boolean,
        greeting: String = "",
        answerQuestion: (VoiceCallQuestion, String) -> Unit = { _, _ -> },
    ) {
        if (session?.isActive == true) return
        mutableState.value = VoiceCallState(VoicePhase.Connecting)
        stopAudio = stopSpeaking
        val channel = Channel<Event>(Channel.UNLIMITED)
        val owner = ++generation
        events = channel
        session = scope.launch {
            try {
                coroutineScope {
                    var capture: Job? = null
                    var playback: Job? = null
                    var captureEpoch = 0L
                    var playbackEpoch = 0L
                    var question: VoiceCallQuestion? = null
                    var questionKey: String? = null
                    var manualEnd: Long? = null
                    val gate = VoiceCallSpeechGate()

                    suspend fun closeCapture() {
                        captureEpoch++
                        recorder?.dispose()
                        recorder = null
                        capture?.cancelAndJoin()
                        capture = null
                    }

                    fun openCapture() {
                        if (capture != null || state.value.muted ||
                            (state.value.awaitingApproval && question == null)) {
                            return
                        }
                        val epoch = ++captureEpoch
                        gate.reset()
                        capture = launch {
                            val asr = createAsr()
                            recorder = asr
                            try {
                                asr.start {}
                                withTimeout(15_000) {
                                    asr.state.first {
                                        check(it.errorMessage == null) { it.errorMessage.orEmpty() }
                                        it.status != ASRStatus.Connecting
                                    }
                                }
                                if (state.value.phase != VoicePhase.Speaking) {
                                    mutableState.update { it.copy(phase = VoicePhase.Listening) }
                                }
                                var heardSpeech = false
                                var lastVoiceAt = now()
                                var wasPlaying = false
                                while (isActive) {
                                    val sample = asr.state.value
                                    check(sample.errorMessage == null) { sample.errorMessage.orEmpty() }
                                    check(sample.status != ASRStatus.Error) { "Speech recognition disconnected" }
                                    val playing = isPlaying()
                                    if (playing && !wasPlaying) gate.playbackStarted(now())
                                    if (!playing && wasPlaying) gate.playbackStopped()
                                    wasPlaying = playing
                                    // ASR amplitudes are log-normalized (-60..0 dB), not linear PCM RMS.
                                    val voiced = (sample.amplitudes.lastOrNull() ?: 0f) >= if (playing) 0.62f else 0.45f
                                    if (voiced) lastVoiceAt = now()
                                    mutableState.update { it.copy(transcript = sample.transcript) }
                                    val decision = gate.sample(
                                        now(),
                                        voiced,
                                        sample.transcript,
                                        state.value.muted,
                                        playing
                                    )
                                    if (gate.speechEstablished(now())) heardSpeech = true
                                    if (decision.interrupt) channel.send(Event.Interrupt)
                                    val localEnd = !serverVad && heardSpeech && !playing &&
                                        (decision.finish || (sample.transcript.isBlank() && now() - lastVoiceAt >= 700))
                                    val forced = manualEnd == epoch
                                    if ((!playing && serverVad && sample.voiceTurn.speechEnded) || localEnd || forced) {
                                        mutableState.update { it.copy(phase = VoicePhase.Transcribing) }
                                        val text = if (forced) {
                                            asr.stop()
                                            withTimeout(30_000) {
                                                asr.state.first {
                                                    check(it.errorMessage == null) { it.errorMessage.orEmpty() }
                                                    it.status == ASRStatus.Idle || it.voiceTurn.isComplete
                                                }
                                            }.let { it.voiceTurn.finalText ?: it.transcript }
                                        } else if (serverVad) {
                                            asr.pauseCapture()
                                            withTimeout(15_000) { asr.state.first { it.voiceTurn.isComplete } }
                                                .voiceTurn.finalText.orEmpty()
                                        } else {
                                            // HTTP recognizers publish their first text only AFTER stop.
                                            asr.stop()
                                            withTimeout(30_000) {
                                                asr.state.first {
                                                    check(it.errorMessage == null) { it.errorMessage.orEmpty() }
                                                    it.status == ASRStatus.Idle
                                                }
                                            }.transcript
                                        }
                                        channel.send(Event.Text(epoch, text.trim()))
                                        break
                                    }
                                    delay(40)
                                }
                            } catch (e: CancellationException) {
                                if (isActive) {
                                    channel.send(Event.CaptureFailed(
                                        epoch,
                                        IllegalStateException("Speech recognition was interrupted or timed out", e)
                                    ))
                                } else {
                                    throw e
                                }
                            } catch (e: Exception) {
                                channel.send(Event.CaptureFailed(epoch, e))
                            } finally {
                                asr.dispose()
                                if (recorder === asr) recorder = null
                            }
                        }
                    }

                    fun play(text: String) {
                        val epoch = ++playbackEpoch
                        mutableState.update { it.copy(phase = VoicePhase.Speaking, response = text) }
                        playback = launch {
                            try {
                                speak(text)
                                channel.send(Event.Played(epoch))
                            } catch (e: CancellationException) {
                                if (isActive) {
                                    channel.send(
                                        Event.Failed(IllegalStateException("Speech playback was interrupted", e))
                                    )
                                } else {
                                    throw e
                                }
                            } catch (e: Exception) {
                                channel.send(Event.Failed(e))
                            }
                        }
                        openCapture()
                    }

                    stopSpeaking()
                    if (greeting.isNotBlank()) play(greeting) else openCapture()
                    for (event in channel) {
                        when (event) {
                            is Event.Text -> {
                                if (event.epoch != captureEpoch || state.value.muted) continue
                                closeCapture()
                                playbackEpoch++
                                stopSpeaking()
                                playback?.cancelAndJoin()
                                if (event.text.codePointCount(0, event.text.length) < 2) {
                                    openCapture()
                                    continue
                                }
                                mutableState.update { it.copy(phase = VoicePhase.Waiting, transcript = event.text) }
                                val pendingQuestion = question
                                if (pendingQuestion != null) {
                                    question = null
                                    answerQuestion(pendingQuestion, event.text)
                                } else {
                                    val reply = enqueue(event.text)
                                    launch {
                                        try {
                                            channel.send(Event.Reply(reply.await()))
                                        } catch (
                                            e: CancellationException
                                        ) {
                                            if (isActive) {
                                                channel.send(
                                                    Event.Failed(IllegalStateException("Voice reply was cancelled", e))
                                                )
                                            } else {
                                                throw e
                                            }
                                        } catch (e: Exception) {
                                            channel.send(Event.Failed(e))
                                        }
                                    }
                                }
                            }
                            is Event.Reply -> {
                                closeCapture()
                                playback?.cancelAndJoin()
                                if (!event.text.isNullOrBlank()) {
                                    play(event.text)
                                } else {
                                    mutableState.update { it.copy(phase = VoicePhase.Listening) }
                                    openCapture()
                                }
                            }
                            is Event.Played -> if (event.epoch == playbackEpoch) {
                                gate.playbackStopped()
                                mutableState.update { it.copy(phase = VoicePhase.Listening) }
                                openCapture()
                            }
                            Event.Interrupt -> {
                                if (state.value.phase == VoicePhase.Speaking && !state.value.muted) {
                                    playbackEpoch++
                                    stopSpeaking()
                                    playback?.cancelAndJoin()
                                    gate.playbackStopped()
                                    mutableState.update { it.copy(phase = VoicePhase.Listening) }
                                }
                            }
                            Event.CaptureChanged -> {
                                closeCapture()
                                if (state.value.phase != VoicePhase.Waiting || question != null) openCapture()
                            }
                            Event.Submit -> if (!state.value.muted) manualEnd = captureEpoch
                            is Event.Approval -> {
                                mutableState.update { it.copy(awaitingApproval = event.blocked) }
                                closeCapture()
                                question = event.question
                                if (event.blocked) {
                                    stopSpeaking()
                                    playback?.cancelAndJoin()
                                    mutableState.update { it.copy(phase = VoicePhase.Waiting) }
                                    if (question != null && question?.key != questionKey) {
                                        questionKey = question?.key
                                        play(checkNotNull(question).prompt)
                                    }
                                } else if (state.value.phase != VoicePhase.Waiting) {
                                    openCapture()
                                }
                            }
                            is Event.Failed -> throw event.error
                            is Event.CaptureFailed -> if (event.epoch == captureEpoch &&
                                !state.value.muted) {
                                throw event.error
                            }
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (generation == owner) mutableState.update { it.copy(phase = VoicePhase.Error, error = e.message) }
            } finally {
                if (generation == owner) {
                    recorder?.dispose()
                    recorder = null
                    stopSpeaking()
                }
                channel.close()
                if (events === channel) events = null
            }
        }
    }

    fun setMuted(muted: Boolean) {
        if (state.value.muted == muted) return
        mutableState.update { it.copy(muted = muted) }
        // Synchronously release capture; queued final transcripts cannot escape the muted guard.
        recorder?.dispose()
        recorder = null
        events?.trySend(Event.CaptureChanged)
    }

    fun interrupt() {
        events?.trySend(Event.Interrupt)
    }
    fun submit() {
        events?.trySend(Event.Submit)
    }
    fun approval(blocked: Boolean, question: VoiceCallQuestion? = null) {
        events?.trySend(Event.Approval(blocked, question))
    }
    fun stop() {
        generation++
        recorder?.dispose()
        recorder = null
        stopAudio()
        session?.cancel()
        session = null
        mutableState.value = VoiceCallState()
    }
}

data class VoiceCallQuestion(val key: String, val questionId: String, val prompt: String)
