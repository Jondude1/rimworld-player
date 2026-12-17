package com.jondude1.rimplayer

import com.jondude1.rimplayer.brain.Brain
import com.jondude1.rimplayer.game.RimApi
import com.jondude1.rimplayer.pilot.Pilot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class PilotTest {

    private fun game(): Pair<FakeHttp, RimApi> {
        val http = FakeHttp { _, url, _ ->
            when {
                url.contains("/colonists/detailed") -> ok("""[{"colonist":{"id":7,"name":"Ada"}}]""")
                url.contains("/research/target") -> fail("Research project not found: Lasers")
                else -> ok("{}")
            }
        }
        return http to RimApi(http) { "http://127.0.0.1:8765" }
    }

    private val opts = Pilot.Options(goals = "Stone base", announce = true, allowCamera = false)

    @Test
    fun aTurnCarriesOutAllowedMovesAndRemembersResults() {
        val (http, api) = game()
        val prompts = mutableListOf<List<String>>()
        val brain = Brain { snapshot, recent, goals ->
            assertTrue(snapshot.contains("Ada"))
            assertEquals("Stone base", goals)
            prompts += recent
            """{"thought":"Ada should cook.","moves":[
                {"do":"work","pawn":7,"work":"Cooking","priority":1,"why":"food is low"},
                {"do":"research","project":"Lasers"},
                {"do":"watch","pawn":7},
                {"do":"spawn","thing":"Gold"}]}"""
        }
        val pilot = Pilot(api, brain) { 1000L }
        val entry = pilot.turn(1, opts)

        assertEquals("Ada should cook.", entry.thought)
        assertEquals("Ada: Cooking priority 1", entry.lines[0].text)
        assertTrue(entry.lines[0].ok)
        assertEquals("food is low", entry.lines[0].why)
        assertFalse(entry.lines[1].ok)
        assertTrue(entry.lines[2].detail.startsWith("Skipped"))
        assertFalse(entry.lines[3].ok)
        // The camera move and the refused move never reach the game; the thought is shown in it.
        val posted = http.posts().map { it.second }
        assertFalse(posted.any { it.contains("camera") || it.contains("spawn") })
        assertTrue(posted.any { it.contains("/ui/announce") })

        pilot.turn(1, opts)
        assertTrue(prompts[1].any { it.contains("Lasers") && it.contains("failed") })
    }

    @Test
    fun aReplyWithoutAPlanIsReportedAndRemembered() {
        val (_, api) = game()
        val seen = mutableListOf<List<String>>()
        val pilot = Pilot(api, Brain { _, recent, _ -> seen += recent; "I'll think about it." })
        val entry = pilot.turn(1, opts)
        assertNotNull(entry.problem)
        pilot.turn(1, opts)
        assertTrue(seen[1].single().contains("no JSON plan"))
    }

    @Test(expected = IOException::class)
    fun hermesBeingUnreachableIsThrownForTheServiceToRetry() {
        val (_, api) = game()
        Pilot(api, Brain { _, _, _ -> throw IOException("timeout") }).turn(1, opts)
    }
}
