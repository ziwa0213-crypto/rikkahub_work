package me.rerere.rikkahub.data.model

import me.rerere.tts.provider.TTSProviderSetting

data class TtsVoice(val provider: String, val id: String, val name: String = id)

/** Provider-scoped IDs. A deleted provider must never transfer a foreign voice to its fallback. */
object TtsVoiceCatalog {
    val builtIn: List<TtsVoice> = buildList {
        fun voices(provider: String, ids: String) {
            addAll(ids.split(' ').map { TtsVoice(provider, it) })
        }
        voices("openai", "alloy echo fable onyx nova shimmer")
        // Official prebuilt Gemini voices; no endpoint/model changes are made here.
        voices("gemini", "Zephyr Puck Charon Kore Fenrir Leda Orus Aoede Callirrhoe Autonoe Enceladus Iapetus Umbriel Algieba Despina Erinome Algenib Rasalgethi Laomedeia Achernar Alnilam Schedar Gacrux Pulcherrima Achird Zubenelgenubi Vindemiatrix Sadachbia Sadaltager Sulafat")
        voices("minimax", "male-qn-qingse male-qn-jingying male-qn-badao male-qn-daxuesheng female-shaonv female-yujie female-chengshu female-tianmei audiobook_male_1 audiobook_female_1 cartoon_pig")
        voices("volcengine", "zh_female_vv_uranus_bigtts")
        voices("doubao", "zh_male_kuailexiaodong_uranus_bigtts zh_female_cancan_uranus_bigtts zh_female_tianmeitaozi_uranus_bigtts zh_female_tianmeixiaoyuan_uranus_bigtts zh_female_qingxinnvsheng_uranus_bigtts zh_female_gaolengyujie_uranus_bigtts zh_female_shuangkuaisisi_uranus_bigtts zh_female_sajiaoxuemei_uranus_bigtts zh_female_qiaopinv_uranus_bigtts zh_female_popo_uranus_bigtts zh_female_peiqi_uranus_bigtts zh_female_sophie_uranus_bigtts zh_female_jitangnv_uranus_bigtts zh_female_mizai_saturn_bigtts")
        voices("deepseek", "stella tide")
        voices("groq", "austin natalie kailin")
    }

    fun type(provider: TTSProviderSetting): String = when (provider) {
        is TTSProviderSetting.OpenAI -> "openai"
        is TTSProviderSetting.Gemini -> "gemini"
        is TTSProviderSetting.MiniMax -> "minimax"
        is TTSProviderSetting.Volcengine -> "volcengine"
        is TTSProviderSetting.Doubao -> "doubao"
        is TTSProviderSetting.DeepSeek -> "deepseek"
        is TTSProviderSetting.Groq -> "groq"
        else -> provider.javaClass.simpleName.lowercase()
    }

    fun defaultVoice(provider: TTSProviderSetting): String = when (provider) {
        is TTSProviderSetting.OpenAI -> provider.voice
        is TTSProviderSetting.Gemini -> provider.voiceName
        is TTSProviderSetting.MiniMax -> provider.voiceId
        is TTSProviderSetting.Volcengine -> provider.speaker
        is TTSProviderSetting.Doubao -> provider.speaker
        is TTSProviderSetting.DeepSeek -> provider.voiceId
        is TTSProviderSetting.Groq -> provider.voice
        is TTSProviderSetting.Qwen -> provider.voice
        is TTSProviderSetting.XAI -> provider.voiceId
        is TTSProviderSetting.MiMo -> provider.voice
        is TTSProviderSetting.ElevenLabs -> provider.voiceId
        is TTSProviderSetting.Step -> provider.voice
        is TTSProviderSetting.FishAudio -> provider.referenceId
        is TTSProviderSetting.SystemTTS -> ""
    }

    fun withVoice(provider: TTSProviderSetting, voice: String): TTSProviderSetting = when (provider) {
        is TTSProviderSetting.OpenAI -> provider.copy(voice = voice)
        is TTSProviderSetting.Gemini -> provider.copy(voiceName = voice)
        is TTSProviderSetting.MiniMax -> provider.copy(voiceId = voice)
        is TTSProviderSetting.Volcengine -> provider.copy(speaker = voice)
        is TTSProviderSetting.Doubao -> provider.copy(speaker = voice)
        is TTSProviderSetting.DeepSeek -> provider.copy(voiceId = voice)
        is TTSProviderSetting.Groq -> provider.copy(voice = voice)
        is TTSProviderSetting.Qwen -> provider.copy(voice = voice)
        is TTSProviderSetting.XAI -> provider.copy(voiceId = voice)
        is TTSProviderSetting.MiMo -> provider.copy(voice = voice)
        is TTSProviderSetting.ElevenLabs -> provider.copy(voiceId = voice)
        is TTSProviderSetting.Step -> provider.copy(voice = voice)
        is TTSProviderSetting.FishAudio -> provider.copy(referenceId = voice)
        is TTSProviderSetting.SystemTTS -> provider
    }

    fun resolve(character: Character, providers: List<TTSProviderSetting>, fallback: TTSProviderSetting?): TTSProviderSetting? {
        val selected = providers.firstOrNull { it.id == character.ttsProviderId }
        val provider = selected ?: fallback ?: return null
        val voice = character.ttsVoice
        val valid = selected != null || voice == defaultVoice(provider) ||
            builtIn.any { it.provider == type(provider) && it.id == voice }
        return if (voice.isNotBlank() && valid) withVoice(provider, voice) else provider
    }
}
