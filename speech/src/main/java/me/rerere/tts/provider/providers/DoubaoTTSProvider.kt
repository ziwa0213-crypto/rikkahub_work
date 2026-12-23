package me.rerere.tts.provider.providers

import android.content.Context
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import me.rerere.tts.model.AudioChunk
import me.rerere.tts.model.AudioFormat
import me.rerere.tts.model.TTSRequest
import me.rerere.tts.provider.TTSProvider
import me.rerere.tts.provider.TTSProviderException
import me.rerere.tts.provider.TTSProviderSetting
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.Base64
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

private val JSON_MEDIA_TYPE = "application/json".toMediaType()
private val JSON = Json { ignoreUnknownKeys = true }

/**
 * 豆包语音合成大模型 (火山引擎 openspeech) 适配器。
 *
 * 走 [POST baseUrl] HTTP 非流式接口 (unidirectional), 鉴权用
 * `X-Api-Key` (新版控制台 / Agent Plan 的 ark-xxx Key) + `X-Api-Resource-Id`
 * (seed-tts-2.0 等, 决定模型版本与计费)。
 *
 * 响应体是**多个 JSON 对象直接拼接**而成的流 (非合法整体 JSON), 结构实测:
 * - `{"code":0,"message":"","data":"<base64>"}`: 音频分块, base64 解码后顺序拼接
 * - 中间可能夹杂 sentence/words 元数据对象 (无 data 字段)
 * - 末尾 `{"code":20000000,"message":"OK"}`: 成功结束标志
 * - 其余非 0/20000000 的 code 为错误 (如 55000000 音色与资源 ID 不匹配)
 *
 * Agent Plan 用户必须用 `/api/v3/plan/tts/unidirectional` 专属路径,
 * 标准控制台用户用 `/api/v3/tts/unidirectional`, 两者 Key 不通用。
 *
 * 官方文档: https://www.volcengine.com/docs/6561/1329505
 */
class DoubaoTTSProvider : TTSProvider<TTSProviderSetting.Doubao> {
    private val httpClient = OkHttpClient.Builder()
        // 一次性合成可能比较慢 (长文本), 给足读超时
        .followRedirects(false)
        .followSslRedirects(false)
        .readTimeout(180, TimeUnit.SECONDS)
        .build()

    override fun generateSpeech(
        context: Context,
        providerSetting: TTSProviderSetting.Doubao,
        request: TTSRequest
    ): Flow<AudioChunk> = flow {
        val call = httpClient.newCall(doubaoRequest(providerSetting, request))
        val audio = suspendCancellableCoroutine<AudioChunk> { continuation ->
            continuation.invokeOnCancellation { call.cancel() }
            call.enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    continuation.resumeWithException(e)
                }

                override fun onResponse(call: Call, response: Response) {
                    val chunk = try {
                        response.use {
                            if (!it.isSuccessful) {
                                throw TTSProviderException("Doubao TTS HTTP ${it.code}", it.code)
                            }
                            decodeDoubaoAudio(providerSetting, it.body.string())
                        }
                    } catch (e: Exception) {
                        continuation.resumeWithException(e)
                        return
                    }
                    continuation.resume(chunk)
                }
            })
        }
        emit(audio)
    }
}

internal fun doubaoRequest(providerSetting: TTSProviderSetting.Doubao, request: TTSRequest): Request {
    val requestBody = buildJsonObject {
        putJsonObject("user") { put("uid", "rikkahub") }
        putJsonObject("req_params") {
            put("text", request.text)
            put("speaker", providerSetting.speaker)
            putJsonObject("audio_params") {
                put("format", providerSetting.format)
                put("sample_rate", providerSetting.sampleRate)
            }
            if (providerSetting.speechRate != 1.0f) {
                put("speech_rate", providerSetting.speechRate)
            }
        }
    }

    return Request.Builder()
        .url(providerSetting.baseUrl.trimEnd('/'))
        .addHeader("X-Api-Key", providerSetting.apiKey)
        .addHeader("X-Api-Resource-Id", providerSetting.resourceId)
        .addHeader("Content-Type", "application/json")
        .post(requestBody.toString().toRequestBody(JSON_MEDIA_TYPE))
        .build()
}

internal fun decodeDoubaoAudio(providerSetting: TTSProviderSetting.Doubao, body: String): AudioChunk {
    // 解析拼接式 JSON 流: 顺序收集 data 分块, 末尾 code 为最终状态
    val audio = ByteArrayOutputStream()
    var finalCode = Int.MIN_VALUE
    var finalMessage = ""
    for (obj in splitConcatenatedJsonObjects(body)) {
        val code = obj["code"]?.jsonPrimitive?.contentOrNull?.toIntOrNull()
        if (code != null) {
            finalCode = code
            finalMessage = obj["message"]?.jsonPrimitive?.contentOrNull.orEmpty()
        }
        obj["data"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotEmpty() }?.let {
            try {
                audio.write(Base64.getDecoder().decode(it))
            } catch (e: IllegalArgumentException) {
                throw TTSProviderException("Doubao TTS invalid audio", 400, e)
            }
        }
        if (code != null && code != 0 && code != 20000000) break
    }

    if (finalCode != 0 && finalCode != 20000000) {
        // 高频误配置的自解释提示
        val hint = when (finalCode) {
            55000000 ->
                " —— 音色与 Resource ID 版本不匹配：seed-tts-2.0 需用 _uranus/_saturn 结尾的 2.0 音色，" +
                    "seed-tts-1.0 需用 _mars 结尾的 1.0 音色"
            45000030 ->
                " —— 该 Key 未开通此资源：Agent Plan 只开通 seed-tts-2.0，Resource ID 请勿选 seed-tts-1.0"
            else -> ""
        }
        throw TTSProviderException(
            message = "Doubao TTS error: code=$finalCode message=$finalMessage$hint"
                .let { if (audio.size() == 0) it else "$it (partial audio discarded)" },
            statusCode = 400
        )
    }

    val audioBytes = audio.toByteArray()
    if (audioBytes.isEmpty()) {
        throw TTSProviderException(
            message = "Doubao TTS returned no audio: code=$finalCode message=$finalMessage",
            statusCode = 400
        )
    }

    val audioFormat = when (providerSetting.format.lowercase()) {
        "mp3" -> AudioFormat.MP3
        "wav" -> AudioFormat.WAV
        "pcm" -> AudioFormat.PCM
        "ogg" -> AudioFormat.OGG
        "opus" -> AudioFormat.OPUS
        "aac" -> AudioFormat.AAC
        else -> AudioFormat.MP3
    }

    return AudioChunk(
        data = audioBytes,
        format = audioFormat,
        sampleRate = providerSetting.sampleRate,
        isLast = true,
        metadata = mapOf(
            "provider" to "doubao",
            "resourceId" to providerSetting.resourceId,
            "speaker" to providerSetting.speaker,
        )
    )
}

/**
 * 拆分拼接式 JSON 对象流 (多个 {} 直接连在一起, 中间可能有换行)。
 * 手动扫描大括号配对并感知字符串/转义, 逐个交给 kotlinx JSON 解析,
 * 解析失败的单个对象直接跳过 (容错)。
 */
private fun splitConcatenatedJsonObjects(source: String): Sequence<kotlinx.serialization.json.JsonObject> = sequence {
    var depth = 0
    var start = -1
    var inString = false
    var escaped = false
    source.forEachIndexed { i, c ->
        if (inString) {
            when {
                escaped -> escaped = false
                c == '\\' -> escaped = true
                c == '"' -> inString = false
            }
            return@forEachIndexed
        }
        when (c) {
            '"' -> {
                inString = true
                escaped = false
            }
            '{' -> {
                if (depth == 0) start = i
                depth++
            }
            '}' -> {
                depth--
                if (depth == 0 && start >= 0) {
                    val segment = source.substring(start, i + 1)
                    start = -1
                    val parsed = runCatching {
                        JSON.parseToJsonElement(segment) as? kotlinx.serialization.json.JsonObject
                    }.getOrNull()
                    if (parsed != null) yield(parsed)
                }
                if (depth < 0) depth = 0
            }
        }
    }
}
