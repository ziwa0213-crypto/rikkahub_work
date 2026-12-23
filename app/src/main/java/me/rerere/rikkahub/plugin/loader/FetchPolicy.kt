package me.rerere.rikkahub.plugin.loader

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.Dns
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.InetAddress
import java.net.Proxy
import java.net.UnknownHostException
import java.util.Base64
import java.util.concurrent.TimeUnit

/** All plugin HTTP APIs share this separate, cookie-less client. No app interceptors, provider credentials or proxy. */
internal object FetchPolicy {
    fun validHost(value: String): Boolean {
        val host = value.lowercase()
        return host.length in 3..253 && host.contains('.') && host.split('.').all {
            it.matches(Regex("[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?"))
        } && host.substringAfterLast('.').any { it in 'a'..'z' } &&
            !host.endsWith(".local") && !host.endsWith(".localhost")
    }

    fun isHostAllowed(host: String, allowedHosts: List<String>): Boolean =
        validHost(host) && allowedHosts.any { allowed ->
            validHost(allowed) && (host.equals(allowed, true) || host.endsWith(".$allowed", true))
        }

    fun isUrlAllowed(url: String, allowedHosts: List<String>): Boolean =
        url.toHttpUrlOrNull()?.let {
            it.isHttps && it.port == 443 && it.username.isEmpty() && it.password.isEmpty() && isHostAllowed(it.host, allowedHosts)
        } == true

    fun redirect(from: HttpUrl, location: String, allowedHosts: List<String>): HttpUrl {
        val next = requireNotNull(from.resolve(location))
        require(isUrlAllowed(next.toString(), allowedHosts))
        return next
    }

    internal fun publicAddress(ip: InetAddress): Boolean {
        if (ip.isAnyLocalAddress || ip.isLoopbackAddress || ip.isLinkLocalAddress || ip.isSiteLocalAddress ||
            ip.isMulticastAddress) return false
        val bytes = ip.address
        val first = bytes[0].toInt() and 255
        val second = bytes[1].toInt() and 255
        return if (bytes.size == 4) {
            first in 1..223 && !(first == 100 && second in 64..127) && !(first == 198 && second in 18..19)
        } else if (bytes.size == 16) {
            // Global unicast, excluding documentation/transition and benchmarking ranges.
            val third = bytes[2].toInt() and 255
            val fourth = bytes[3].toInt() and 255
            first in 0x20..0x3F &&
                !(first == 0x20 && second == 0x02) &&
                !(first == 0x20 && second == 0x01 && (third == 0 && fourth in 0..0x2F || third == 0x0D && fourth == 0xB8))
        } else false
    }

    private val client by lazy {
        OkHttpClient.Builder()
            .proxy(Proxy.NO_PROXY)
            .dns(object : Dns {
                override fun lookup(hostname: String): List<InetAddress> =
                    Dns.SYSTEM.lookup(hostname).filter(::publicAddress).ifEmpty { throw UnknownHostException("Private address") }
            })
            .followRedirects(false).followSslRedirects(false).retryOnConnectionFailure(false)
            .callTimeout(8, TimeUnit.SECONDS).build()
    }

    fun request(options: JsonObject, allowed: List<String>, permit: PluginLease): String {
        var url = requireNotNull(options["url"]?.jsonPrimitive?.contentOrNull?.toHttpUrlOrNull())
        var method = options["method"]?.jsonPrimitive?.contentOrNull?.uppercase() ?: "GET"
        require(method in setOf("GET", "POST", "PUT", "HEAD", "DELETE", "PATCH"))
        val text = options["body"]?.jsonPrimitive?.contentOrNull.orEmpty()
        require(text.length <= 512 * 1024)
        val contentType = (options["contentType"]?.jsonPrimitive?.contentOrNull ?: "application/json").toMediaType()
        var includeHeaders = true
        repeat(5) { step ->
            permit.checkActive()
            require(isUrlAllowed(url.toString(), allowed)) { "Host not allowed" }
            val builder = Request.Builder().url(url)
            if (includeHeaders) (options["headers"] as? JsonObject)?.forEach { (key, value) ->
                require(key.lowercase() !in setOf("host", "connection", "content-length", "transfer-encoding",
                    "cookie", "proxy-authorization", "upgrade", "expect"))
                builder.header(key, value.jsonPrimitive.content)
            }
            builder.method(method, if (method == "GET" || method == "HEAD") null else text.toRequestBody(contentType))
            val call = client.newCall(builder.build())
            permit.call = call
            try {
                permit.checkActive()
                call.execute().use { response ->
                    if (response.isRedirect) {
                        val next = redirect(url, requireNotNull(response.header("Location")), allowed)
                        if (method != "GET" && method != "HEAD") {
                            require(response.code == 303)
                            method = "GET"
                        }
                        if (url.host != next.host) includeHeaders = false
                        url = next
                    } else {
                        val source = response.body.source()
                        require(!source.request(1024 * 1024L + 1)) { "Response too large" }
                        val bytes = source.readByteArray()
                        permit.checkActive()
                        return buildJsonObject {
                            put("success", true)
                            put("status", response.code)
                            put("ok", response.isSuccessful)
                            put("redirected", step > 0)
                            put("url", url.toString())
                            put("headers", JsonObject(response.headers.names().filterNot { it.equals("Set-Cookie", true) }
                                .associateWith { JsonPrimitive(response.header(it)) }))
                            put("body", bytes.decodeToString())
                            put("base64", Base64.getEncoder().encodeToString(bytes))
                        }.toString()
                    }
                }
            } finally {
                permit.call = null
            }
        }
        error("Redirect limit reached")
    }
}
