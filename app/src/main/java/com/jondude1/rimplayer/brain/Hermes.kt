package com.jondude1.rimplayer.brain

import com.jondude1.rimplayer.net.Http
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException

/** Whatever picks the moves. Hermes on Athena in the app, a stand-in in tests. */
fun interface Brain {
    /** Returns Hermes's raw reply. Throws IOException when it can't be reached or answers badly. */
    @Throws(IOException::class)
    fun decide(snapshot: String, recent: List<String>, goals: String, guideText: String?): String
}

data class HermesConfig(val url: String, val key: String, val model: String)

/**
 * Hermes on Athena, through its OpenAI-style chat endpoint (the same one ATLAS uses).
 * Each turn is one request: the colony as it stands, the last few results, Jon's goals.
 */
class HermesBrain(
    private val http: Http,
    private val guide: Guide? = null,
    private val config: () -> HermesConfig,
) : Brain {

    override fun decide(snapshot: String, recent: List<String>, goals: String, guideText: String?): String {
        val c = config()
        if (c.url.isBlank()) throw IOException("Hermes's address is empty (Settings)")
        val headers = if (c.key.isBlank()) emptyMap() else mapOf("Authorization" to "Bearer ${c.key.trim()}")
        val body = requestBody(c.model, Prompt.system(guide?.index()), Prompt.turn(snapshot, recent, goals, guideText))
        val r = http.post(c.url.trim().trimEnd('/') + "/chat/completions", body, headers, timeoutMs = 150_000)
        when {
            r.code == 401 || r.code == 403 -> throw IOException("Hermes turned the key down (HTTP ${r.code}). Check the key in Settings")
            !r.ok -> throw IOException("Hermes answered HTTP ${r.code}")
        }
        return content(r.body).ifBlank { throw IOException("Hermes sent back nothing") }
    }

    companion object {
        fun requestBody(model: String, system: String, user: String): String {
            val messages = JSONArray()
                .put(JSONObject().put("role", "system").put("content", system))
                .put(JSONObject().put("role", "user").put("content", user))
            return JSONObject()
                .put("model", model.trim().ifBlank { "hermes-agent" })
                .put("messages", messages)
                .put("temperature", 0.4)
                .toString()
        }

        fun content(body: String): String = try {
            JSONObject(body).getJSONArray("choices").getJSONObject(0).getJSONObject("message").optString("content").trim()
        } catch (e: Exception) {
            ""
        }

        /** A quick hello, for the Test button in Settings. */
        fun ping(http: Http, c: HermesConfig): String {
            val headers = if (c.key.isBlank()) emptyMap() else mapOf("Authorization" to "Bearer ${c.key.trim()}")
            val r = http.post(c.url.trim().trimEnd('/') + "/chat/completions",
                requestBody(c.model, "Answer in five words or fewer.", "Say hello to Jon."), headers, timeoutMs = 60_000)
            if (r.code == 401 || r.code == 403) throw IOException("Hermes turned the key down (HTTP ${r.code})")
            if (!r.ok) throw IOException("Hermes answered HTTP ${r.code}")
            return content(r.body).ifBlank { "(empty reply)" }
        }
    }
}

object ReplyParser {
    /**
     * Pulls the JSON plan out of Hermes's reply, which may wrap it in prose or a code fence.
     * Returns the first complete top-level JSON object, or null.
     */
    fun extract(reply: String): JSONObject? {
        var start = reply.indexOf('{')
        while (start >= 0) {
            val end = matchingBrace(reply, start)
            if (end > start) {
                try {
                    val o = JSONObject(reply.substring(start, end + 1))
                    if (o.has("moves") || o.has("actions") || o.has("thought") || o.has("guide")) return o
                } catch (_: Exception) {
                    // Not JSON after all; look for the next opening brace.
                }
            }
            start = reply.indexOf('{', start + 1)
        }
        return null
    }

    private fun matchingBrace(s: String, open: Int): Int {
        var depth = 0
        var inString = false
        var escaped = false
        for (i in open until s.length) {
            val ch = s[i]
            if (inString) {
                when {
                    escaped -> escaped = false
                    ch == '\\' -> escaped = true
                    ch == '"' -> inString = false
                }
                continue
            }
            when (ch) {
                '"' -> inString = true
                '{' -> depth++
                '}' -> if (--depth == 0) return i
            }
        }
        return -1
    }
}
