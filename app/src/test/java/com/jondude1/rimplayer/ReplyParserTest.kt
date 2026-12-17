package com.jondude1.rimplayer

import com.jondude1.rimplayer.brain.HermesBrain
import com.jondude1.rimplayer.brain.ReplyParser
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReplyParserTest {

    @Test
    fun findsPlanInsideProseAndFences() {
        val reply = """
            Sure! Here's my plan {not json}:
            ```json
            {"thought": "Ada is hungry, so cook. Braces in text: { }", "moves": [{"do":"speed","speed":1}]}
            ```
            Let me know.
        """.trimIndent()
        val o = ReplyParser.extract(reply)!!
        assertEquals("Ada is hungry, so cook. Braces in text: { }", o.getString("thought"))
        assertEquals(1, o.getJSONArray("moves").length())
    }

    @Test
    fun noPlanGivesNull() {
        assertNull(ReplyParser.extract("I can't see the colony right now."))
        assertNull(ReplyParser.extract("{\"unrelated\": true}"))
    }

    @Test
    fun buildsOpenAiStyleRequestAndReadsReply() {
        val body = JSONObject(HermesBrain.requestBody("", "sys", "hi"))
        assertEquals("hermes-agent", body.getString("model"))
        assertEquals("system", body.getJSONArray("messages").getJSONObject(0).getString("role"))
        val reply = """{"choices":[{"message":{"role":"assistant","content":"  hello  "}}]}"""
        assertEquals("hello", HermesBrain.content(reply))
        assertEquals("", HermesBrain.content("not json"))
    }
}
