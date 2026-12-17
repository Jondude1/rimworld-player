package com.jondude1.rimplayer

import com.jondude1.rimplayer.game.JsonTrim
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class JsonTrimTest {
    @Test
    fun cutsListsTextAndPictures() {
        val big = JSONObject()
            .put("things", JSONArray((1..100).toList()))
            .put("note", "x".repeat(500))
            .put("icon", "AAAABBBB")
            .put("hp", 0.123456)
        val t = JsonTrim.trim(big, maxArray = 10, maxString = 20) as JSONObject
        assertEquals(11, t.getJSONArray("things").length())
        assertEquals("…and 90 more", t.getJSONArray("things").getString(10))
        assertTrue(t.getString("note").length <= 21)
        assertFalse(t.has("icon"))
        assertEquals(0.12, t.getDouble("hp"), 0.0001)
    }

    @Test
    fun fitSaysWhenItCuts() {
        assertEquals("abc", JsonTrim.fit("abc", 10))
        assertTrue(JsonTrim.fit("a".repeat(50), 10).contains("cut, 40 more"))
    }
}
