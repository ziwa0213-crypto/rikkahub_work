package me.rerere.rikkahub.ui.pages.chat

import me.rerere.asr.ASRProviderSetting

internal fun voiceCallAsrConfigured(provider: ASRProviderSetting?): Boolean = when (provider) {
    null -> false
    is ASRProviderSetting.OpenAIRealtime -> provider.apiKey.isNotBlank()
    is ASRProviderSetting.DashScope -> provider.apiKey.isNotBlank()
    is ASRProviderSetting.Volcengine -> provider.apiKey.isNotBlank()
    is ASRProviderSetting.MiMo -> provider.apiKey.isNotBlank()
    is ASRProviderSetting.Step -> provider.apiKey.isNotBlank()
    is ASRProviderSetting.DeepSeek -> provider.apiKey.isNotBlank()
}

/** Pure monotonic-time endpointing policy. No microphone, networking or Android state. */
internal class VoiceCallSpeechGate {
    private var voiceSince: Long? = null
    private var silentSince: Long? = null
    private var textChangedAt = 0L
    private var previousText = ""
    private var playbackStartedAt: Long? = null
    private var protectContinuousSpeech = false

    fun playbackStarted(now: Long) {
        playbackStartedAt = now
        protectContinuousSpeech = voiceSince != null
    }

    fun playbackStopped() {
        playbackStartedAt = null
        protectContinuousSpeech = false
    }

    fun reset() {
        voiceSince = null
        silentSince = null
        previousText = ""
        textChangedAt = 0
        playbackStopped()
    }

    data class Decision(val interrupt: Boolean = false, val finish: Boolean = false)

    fun sample(now: Long, voiced: Boolean, text: String, muted: Boolean, playing: Boolean): Decision {
        if (muted) {
            reset()
            return Decision()
        }
        if (text != previousText) {
            previousText = text
            textChangedAt = now
        }
        if (voiced) {
            if (voiceSince == null) voiceSince = now
            silentSince = null
        } else {
            voiceSince = null
            if (silentSince == null) silentSince = now
            protectContinuousSpeech = false
        }
        val elapsed = playbackStartedAt?.let { now - it } ?: Long.MAX_VALUE
        val protected = elapsed < 200 || (protectContinuousSpeech && elapsed < 800)
        val interrupt = playing && !protected && voiceSince?.let { now - it >= 320 } == true
        val finish = !playing && text.trim().codePointCount(0, text.trim().length) >= 2 &&
            silentSince?.let { now - it >= 700 } == true && now - textChangedAt >= 300
        return Decision(interrupt, finish)
    }

    fun speechEstablished(now: Long): Boolean = voiceSince?.let { now - it >= 120 } == true
}

internal fun filterVoiceCallSpeech(text: String): String = text
    .replace(Regex("\\*[^*]*\\*", RegexOption.DOT_MATCHES_ALL), "")
    .replace(Regex("（[^）]*）|\\([^)]*\\)", RegexOption.DOT_MATCHES_ALL), "")
    .trim()

internal const val VOICE_CALL_OUTPUT_RULES = """
    This turn is a live voice call. Answer in short natural spoken sentences.
    Do not use Markdown, headings, lists, asterisk actions or parenthesized stage directions.
    Keep the character's identity and all existing tool approval and safety rules.
"""
