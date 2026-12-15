package me.rerere.rikkahub.data.model

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.*
import me.rerere.common.http.await
import me.rerere.tts.provider.TTSProviderSetting
import me.rerere.tts.provider.buildVolcengineVoiceListRequest
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

/** Public voice metadata only. Credentials and raw error responses are never logged. */
internal suspend fun refreshTtsVoices(provider: TTSProviderSetting, client: OkHttpClient): List<TtsVoice> =
    withContext(Dispatchers.IO) {
        val http = client.newBuilder().apply {
            // Keep proxy/TLS configuration, not chat logging or Content-Type rewriting:
            // both can expose credentials or invalidate the signed canonical request.
            interceptors().clear()
            networkInterceptors().clear()
            followRedirects(false)
            followSslRedirects(false)
            callTimeout(20, TimeUnit.SECONDS)
        }.build()
        suspend fun read(request: Request): String = http.newCall(request).await().use { response ->
            check(response.isSuccessful) { "Voice list request failed (${response.code})" }
            val source = response.body.source()
            val limit = 1024L * 1024L
            check(!source.request(limit + 1)) { "Voice list response too large" }
            val bytes = source.readByteArray()
            bytes.toString(Charsets.UTF_8)
        }
        when (provider) {
            is TTSProviderSetting.ElevenLabs -> {
                require(provider.apiKey.isNotBlank())
                parseElevenLabsVoices(read(Request.Builder().url("${provider.baseUrl.trimEnd('/')}/v1/voices")
                    .header("xi-api-key", provider.apiKey).get().build()))
            }
            is TTSProviderSetting.Volcengine -> {
                val result = mutableListOf<TtsVoice>()
                for (page in 1..20) {
                    val parsed = parseVolcengineVoices(read(buildVolcengineVoiceListRequest(provider, page)))
                    result.addAll(parsed.first)
                    if (parsed.first.isEmpty() || result.size >= parsed.second) break
                }
                result.distinctBy { it.id }
            }
            else -> error("No voice list endpoint for this provider")
        }
    }

internal fun canRefreshTtsVoices(provider: TTSProviderSetting?): Boolean = when (provider) {
    is TTSProviderSetting.ElevenLabs -> provider.apiKey.isNotBlank()
    is TTSProviderSetting.Volcengine -> provider.listSpeakersAccessKey.isNotBlank() && provider.listSpeakersSecretKey.isNotBlank()
    else -> false
}

internal fun parseVolcengineVoices(json: String): Pair<List<TtsVoice>, Int> {
    val root = Json.parseToJsonElement(json).jsonObject
    val error = root["ResponseMetadata"]?.jsonObject?.get("Error")
    check(error == null || error == JsonNull) { "Voice list API rejected the request" }
    val result = requireNotNull(root["Result"]?.jsonObject) { "Missing voice list result" }
    val voices = result["Speakers"]?.jsonArray.orEmpty().mapNotNull { value ->
        val item = value.jsonObject
        val id = item["VoiceType"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
        TtsVoice("volcengine", id, item["Name"]?.jsonPrimitive?.contentOrNull ?: id)
    }
    return voices to (result["Total"]?.jsonPrimitive?.intOrNull ?: voices.size)
}

internal fun parseElevenLabsVoices(json: String): List<TtsVoice> =
    Json.parseToJsonElement(json).jsonObject["voices"]?.jsonArray.orEmpty().mapNotNull { value ->
        val item = value.jsonObject
        val id = item["voice_id"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
        TtsVoice("elevenlabs", id, item["name"]?.jsonPrimitive?.contentOrNull ?: id)
    }.distinctBy { it.id }.take(1000)
