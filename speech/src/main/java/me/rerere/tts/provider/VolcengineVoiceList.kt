package me.rerere.tts.provider

import kotlinx.serialization.json.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.security.MessageDigest
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/** Fixed official OpenAPI destination; never sends AK/SK to the configurable synthesis relay. */
fun buildVolcengineVoiceListRequest(setting: TTSProviderSetting.Volcengine, page: Int, now: Instant = Instant.now()): Request {
    require(setting.listSpeakersAccessKey.isNotBlank() && setting.listSpeakersSecretKey.isNotBlank())
    require(page in 1..20)
    val body = buildJsonObject {
        put("ResourceIDs", buildJsonArray { add(setting.resourceId) })
        put("Page", page)
        put("Limit", 100)
    }.toString()
    val query = "Action=ListSpeakers&Version=2025-05-20"
    val host = "open.volcengineapi.com"
    val date = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'").withZone(ZoneOffset.UTC).format(now)
    val contentType = "application/json; charset=UTF-8"
    val digest = sha256(body)
    val scope = "${date.take(8)}/cn-beijing/speech_saas_prod/request"
    val headers = "content-type;host;x-content-sha256;x-date"
    val canonical = "POST\n/\n$query\ncontent-type:$contentType\nhost:$host\nx-content-sha256:$digest\nx-date:$date\n\n$headers\n$digest"
    val toSign = "HMAC-SHA256\n$date\n$scope\n${sha256(canonical)}"
    var key = setting.listSpeakersSecretKey.toByteArray(Charsets.UTF_8)
    for (part in listOf(date.take(8), "cn-beijing", "speech_saas_prod", "request")) key = hmac(key, part)
    val authorization = "HMAC-SHA256 Credential=${setting.listSpeakersAccessKey}/$scope, SignedHeaders=$headers, Signature=${hex(hmac(key, toSign))}"
    return Request.Builder().url("https://$host/?$query")
        .header("Host", host).header("X-Date", date).header("X-Content-Sha256", digest)
        .header("Authorization", authorization).post(body.toRequestBody(contentType.toMediaType())).build()
}

private fun sha256(value: String): String = hex(MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8)))
private fun hmac(key: ByteArray, value: String): ByteArray = Mac.getInstance("HmacSHA256").run {
    init(SecretKeySpec(key, "HmacSHA256")); doFinal(value.toByteArray(Charsets.UTF_8))
}
private fun hex(bytes: ByteArray): String = bytes.joinToString("") { "%02x".format(it.toInt() and 255) }
