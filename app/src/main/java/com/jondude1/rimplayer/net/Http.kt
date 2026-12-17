package com.jondude1.rimplayer.net

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

data class HttpResult(val code: Int, val body: String) {
    val ok: Boolean get() = code in 200..299
}

/** The little HTTP the app needs. An interface so tests can stand in for the game and Hermes. */
interface Http {
    @Throws(IOException::class)
    fun get(url: String, headers: Map<String, String> = emptyMap(), timeoutMs: Int = 8_000): HttpResult

    @Throws(IOException::class)
    fun post(url: String, body: String?, headers: Map<String, String> = emptyMap(), timeoutMs: Int = 8_000): HttpResult
}

object UrlHttp : Http {
    override fun get(url: String, headers: Map<String, String>, timeoutMs: Int): HttpResult =
        send("GET", url, null, headers, timeoutMs)

    override fun post(url: String, body: String?, headers: Map<String, String>, timeoutMs: Int): HttpResult =
        send("POST", url, body, headers, timeoutMs)

    private fun send(method: String, url: String, body: String?, headers: Map<String, String>, timeoutMs: Int): HttpResult {
        val conn = URL(url).openConnection() as HttpURLConnection
        try {
            conn.requestMethod = method
            conn.connectTimeout = minOf(timeoutMs, 4_000)
            conn.readTimeout = timeoutMs
            conn.setRequestProperty("Accept", "application/json")
            headers.forEach { (k, v) -> conn.setRequestProperty(k, v) }
            if (body != null) {
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            }
            val code = conn.responseCode
            val stream = if (code >= 400) conn.errorStream else conn.inputStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
            return HttpResult(code, text)
        } finally {
            conn.disconnect()
        }
    }
}
