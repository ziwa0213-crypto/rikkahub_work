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
    val idle: Boolean = true,
    val holding: Boolean = false,
) {
    val active: Boolean get() = phase != VoicePhase.Off
}

/** One actor owns capture/playback transitions. Only a held gesture can open the microphone. */
class VoiceCallController(
    private val scope: CoroutineScope,
    private val enqueue: (String) -> Deferred<String?>,
    @Suppress("UNUSED_PARAMETER") now: () -> Long,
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
        data class PlaybackFailed(val epoch: Long, val error: Exception) : Event
        data class Failed(val error: Exception) : Event
        data class CaptureFailed(val epoch: Long, val error: Exception) : Event
        data object CaptureChanged : Event
        data object HoldStart : Event
        data object HoldEnd : Event
        data object HoldCancel : Event
        data class Approval(val blocked: Boolean, val question: VoiceCallQuestion?) : Event
    }

    fun start(
        createAsr: () -> ASRController,
        serverVad: Boolean,
        speak: suspend (String) -> Unit,
        stopSpeaking: () -> Unit,
        @Suppress("UNUSED_PARAMETER") isPlaying: () -> Boolean,
        greeting: String = "",
        answerQuestion: (VoiceCallQuestion, String) -> Unit = { _, _ -> },
    ) {
        if (session?.isActive == true) return
        mutableState.value = VoiceCallState(VoicePhase.Connecting, idle = false)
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
                    var replyPending = false

                    fun enterIdle() {
                        mutableState.update {
                            it.copy(phase = VoicePhase.Listening, idle = true, holding = false, transcript = "")
                        }
                    }

                    suspend fun closeCapture() {
                        captureEpoch++
                        recorder?.dispose()
                        recorder = null
                        capture?.cancelAndJoin()
                        capture = null
                        manualEnd = null
                    }

                    suspend fun stopPlayback() {
                        // Invalidate even a completion/failure that was queued before cancellation.
                        playbackEpoch++
                        stopSpeaking()
                        playback?.cancelAndJoin()
                        playback = null
                    }

                    fun openCapture() {
                        if (capture != null || state.value.muted ||
                            (state.value.awaitingApproval && question == null)) {
                            return
                        }
                        val epoch = ++captureEpoch
                        manualEnd = null
                        mutableState.update {
                            it.copy(
                                phase = VoicePhase.Listening,
                                idle = false,
                                holding = true,
                                transcript = "",
                                response = "",
                                error = null
                            )
                        }
                        capture = launch {
                            var asr: ASRController? = null
                            try {
                                val activeAsr = createAsr()
                                asr = activeAsr
                                recorder = activeAsr
                                activeAsr.start {}
                                withTimeout(15_000) {
                                    activeAsr.state.first {
                                        check(it.errorMessage == null) { it.errorMessage.orEmpty() }
                                        check(it.status != ASRStatus.Error) { "Speech recognition disconnected" }
                                        it.status != ASRStatus.Connecting
                                    }
                                }
                                while (isActive) {
                                    val sample = activeAsr.state.value
                                    check(sample.errorMessage == null) { sample.errorMessage.orEmpty() }
                                    check(sample.status != ASRStatus.Error) { "Speech recognition disconnected" }
                                    mutableState.update { it.copy(transcript = sample.transcript) }
                                    // Server VAD and silence may produce text, but only release submits it.
                                    if (manualEnd == epoch) {
                                        activeAsr.stop()
                                        val final = withTimeout(30_000) {
                                            activeAsr.state.first {
                                                check(it.errorMessage == null) { it.errorMessage.orEmpty() }
                                                check(
                                                    it.status != ASRStatus.Error
                                                ) { "Speech recognition disconnected" }
                                                it.status == ASRStatus.Idle
                                            }
                                        }
                                        // The aggregate transcript includes all server-VAD segments of this hold.
                                        val text = final.transcript.ifBlank {
                                            if (serverVad) final.voiceTurn.finalText.orEmpty() else ""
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
                                asr?.dispose()
                                if (recorder === asr) recorder = null
                            }
                        }
                    }

                    suspend fun play(text: String) {
                        closeCapture()
                        stopPlayback()
                        val epoch = ++playbackEpoch
                        mutableState.update {
                            it.copy(phase = VoicePhase.Speaking, response = text, idle = false, holding = false)
                        }
                        playback = launch {
                            try {
                                speak(text)
                                channel.send(Event.Played(epoch))
                            } catch (e: CancellationException) {
                                if (isActive) {
                                    channel.send(Event.PlaybackFailed(
                                        epoch,
                                        IllegalStateException("Speech playback was interrupted", e)
                                    ))
                                } else {
                                    throw e
                                }
                            } catch (e: Exception) {
                                channel.send(Event.PlaybackFailed(epoch, e))
                            }
                        }
                    }

                    stopSpeaking()
                    if (greeting.isNotBlank()) play(greeting) else enterIdle()
                    for (event in channel) {
                        when (event) {
                            is Event.Text -> {
                                if (event.epoch != captureEpoch || state.value.muted) continue
                                closeCapture()
                                if (event.text.codePointCount(0, event.text.length) < 2) {
                                    enterIdle()
                                    continue
                                }
                                mutableState.update {
                                    it.copy(
                                        phase = VoicePhase.Waiting,
                                        transcript = event.text,
                                        idle = false,
                                        holding = false
                                    )
                                }
                                val pendingQuestion = question
                                if (pendingQuestion != null) {
                                    question = null
                                    answerQuestion(pendingQuestion, event.text)
                                } else {
                                    replyPending = true
                                    val reply = enqueue(event.text)
                                    launch {
                                        try {
                                            channel.send(Event.Reply(reply.await()))
                                        } catch (e: CancellationException) {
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
                                replyPending = false
                                closeCapture()
                                stopPlayback()
                                if (!event.text.isNullOrBlank()) play(event.text) else enterIdle()
                            }
                            is Event.Played -> if (event.epoch == playbackEpoch) enterIdle()
                            Event.HoldStart -> {
                                if (state.value.phase == VoicePhase.Speaking) {
                                    stopPlayback()
                                    enterIdle()
                                }
                                if (state.value.muted || !state.value.idle ||
                                    (replyPending && question == null)) {
                                    continue
                                }
                                openCapture()
                            }
                            Event.HoldEnd -> if (capture != null && state.value.holding && !state.value.muted) {
                                mutableState.update { it.copy(phase = VoicePhase.Transcribing, holding = false) }
                                manualEnd = captureEpoch
                                recorder?.pauseCapture()
                            }
                            Event.HoldCancel -> if (capture != null) {
                                closeCapture()
                                enterIdle()
                            }
                            Event.CaptureChanged -> {
                                val wasCapturing = capture != null
                                closeCapture()
                                if (wasCapturing) enterIdle()
                            }
                            is Event.Approval -> {
                                if (state.value.awaitingApproval == event.blocked &&
                                    question == event.question) {
                                    continue
                                }
                                mutableState.update { it.copy(awaitingApproval = event.blocked, holding = false) }
                                closeCapture()
                                stopPlayback()
                                question = event.question
                                if (event.blocked) {
                                    if (question != null && question.key != questionKey) {
                                        questionKey = question.key
                                        play(question.prompt)
                                    } else if (question != null) {
                                        enterIdle()
                                    } else {
                                        mutableState.update { it.copy(phase = VoicePhase.Waiting, idle = false) }
                                    }
                                } else if (replyPending) {
                                    mutableState.update { it.copy(phase = VoicePhase.Waiting, idle = false) }
                                } else {
                                    enterIdle()
                                }
                            }
                            is Event.PlaybackFailed -> if (event.epoch == playbackEpoch) throw event.error
                            is Event.Failed -> throw event.error
                            is Event.CaptureFailed -> if (event.epoch == captureEpoch && !state.value.muted) {
                                throw event.error
                            }
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (generation == owner) {
                    mutableState.update {
                        it.copy(phase = VoicePhase.Error, error = e.message, holding = false, idle = false)
                    }
                }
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

    fun holdStart() {
        events?.trySend(Event.HoldStart)
    }
    fun holdEnd() {
        events?.trySend(Event.HoldEnd)
    }
    fun cancelHold() {
        events?.trySend(Event.HoldCancel)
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
