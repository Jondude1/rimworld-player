package com.jondude1.rimplayer.game

import org.json.JSONArray
import org.json.JSONObject

/**
 * Shrinks the game's JSON before it goes to Hermes: long lists are cut, long text is clipped,
 * deep nesting is folded and picture data is dropped. Hermes gets the shape of the colony,
 * not megabytes of it.
 */
object JsonTrim {
    private val dropKeys = setOf("icon", "image", "texture", "portrait", "base64", "timestamp", "warnings")

    fun trim(value: Any?, maxArray: Int = 25, maxString: Int = 160, maxDepth: Int = 5): Any? =
        walk(value, maxArray, maxString, maxDepth, 0)

    private fun walk(v: Any?, maxArray: Int, maxString: Int, maxDepth: Int, depth: Int): Any? = when (v) {
        null, JSONObject.NULL -> null
        is JSONObject -> if (depth >= maxDepth) "…" else {
            val out = JSONObject()
            for (key in v.keys()) {
                if (key.lowercase() in dropKeys) continue
                val t = walk(v.opt(key), maxArray, maxString, maxDepth, depth + 1) ?: continue
                if (t is String && t.isEmpty()) continue
                out.put(key, t)
            }
            out
        }
        is JSONArray -> if (depth >= maxDepth) "…${v.length()} items" else {
            val out = JSONArray()
            val n = minOf(v.length(), maxArray)
            for (i in 0 until n) walk(v.opt(i), maxArray, maxString, maxDepth, depth + 1)?.let { out.put(it) }
            if (v.length() > n) out.put("…and ${v.length() - n} more")
            out
        }
        is String -> if (v.length > maxString) v.take(maxString) + "…" else v
        is Double -> if (v.isNaN() || v.isInfinite()) null else Math.round(v * 100) / 100.0
        is Float -> if (v.isNaN() || v.isInfinite()) null else Math.round(v * 100) / 100.0
        else -> v
    }

    /** Clips [text] to [budget] characters, saying so when it does. */
    fun fit(text: String, budget: Int): String =
        if (text.length <= budget) text else text.take(budget) + " …(cut, ${text.length - budget} more characters)"
}
