package com.jondude1.rimplayer

import com.jondude1.rimplayer.game.Area
import com.jondude1.rimplayer.game.Cell
import com.jondude1.rimplayer.game.GameStatus
import com.jondude1.rimplayer.game.Move
import com.jondude1.rimplayer.game.RimApi
import com.jondude1.rimplayer.net.HttpResult
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RimApiTest {

    private val base = "http://127.0.0.1:8765"

    @Test
    fun gameDownMeansNotRunning() {
        val api = RimApi(FakeHttp(down = true) { _, _, _ -> ok() }) { base }
        assertEquals(GameStatus.NotRunning, api.status())
    }

    @Test
    fun mainMenuMeansNoColony() {
        val api = RimApi(FakeHttp { _, _, _ -> ok("""{"program_state":"Entry","map_count":0}""") }) { base }
        assertEquals(GameStatus.NoColony, api.status())
    }

    @Test
    fun findsTheHomeMap() {
        val http = FakeHttp { _, url, _ ->
            when {
                url.endsWith("/game/state") -> ok("""{"program_state":"Playing","map_count":2,"is_paused":false,"colonist_count":3}""")
                url.endsWith("/maps") -> ok("""[{"id":5,"is_player_home":false},{"id":9,"is_player_home":true}]""")
                else -> ok()
            }
        }
        assertEquals(GameStatus.Colony(9, false, 3), RimApi(http) { base }.status())
    }

    @Test
    fun sendsMovesInTheModsShape() {
        val http = FakeHttp { _, _, _ -> ok() }
        val api = RimApi(http) { base }
        assertTrue(api.perform(Move.Speed(2, ""), 1).ok)
        assertTrue(api.perform(Move.WorkPriority(7, "Cooking", 1, ""), 1).ok)
        assertTrue(api.perform(Move.Designate("Mine", Area(Cell(1, 2), Cell(3, 4)), ""), 9).ok)
        assertTrue(api.perform(Move.Research("Electricity", ""), 1).ok)

        val posts = http.posts()
        assertEquals("$base/api/v1/game/speed?speed=2", posts[0].second)
        val w = JSONObject(posts[1].third!!)
        assertEquals(7, w.getInt("id"))
        assertEquals("Cooking", w.getString("work"))
        assertEquals(1, w.getInt("priority"))
        val d = JSONObject(posts[2].third!!)
        assertEquals(9, d.getInt("map_id"))
        assertEquals("Mine", d.getString("type"))
        assertEquals(3, d.getJSONObject("point_b").getInt("x"))
        assertEquals(4, d.getJSONObject("point_b").getInt("z"))
        assertEquals("$base/api/v1/research/target?name=Electricity&force=false", posts[3].second)
    }

    @Test
    fun blueprintsNeverClearWhatsThere() {
        val api = RimApi(FakeHttp { _, _, _ -> ok() }) { base }
        val bp = api.blueprint(Move.Build("Wall", "WoodLog", 0, listOf(Cell(10, 5), Cell(11, 5), Cell(12, 5)), false, ""), 1)
        assertFalse(bp.getBoolean("clear_obstacles"))
        assertEquals(10, bp.getJSONObject("position").getInt("x"))
        val b = bp.getJSONObject("blueprint")
        assertEquals(3, b.getInt("width"))
        assertEquals(3, b.getJSONArray("buildings").length())
        assertEquals("WoodLog", b.getJSONArray("buildings").getJSONObject(2).getString("stuff_def_name"))
        assertEquals(2, b.getJSONArray("buildings").getJSONObject(2).getInt("rel_x"))
    }

    @Test
    fun overnightScheduleWrapsPastMidnight() {
        val http = FakeHttp { _, _, _ -> ok() }
        assertTrue(RimApi(http) { base }.perform(Move.Schedule(4, 22, 1, "Sleep", ""), 1).ok)
        val hours = http.posts().map { JSONObject(it.third!!).getInt("hour") }
        assertEquals(listOf(22, 23, 0, 1), hours)
    }

    @Test
    fun reportsTheGamesOwnError() {
        val api = RimApi(FakeHttp { _, _, _ -> fail("Research project not found: Lasers") }) { base }
        val r = api.perform(Move.Research("Lasers", ""), 1)
        assertFalse(r.ok)
        assertEquals("Research project not found: Lasers", r.message)
    }

    @Test
    fun unreachableGameIsAFailedMoveNotACrash() {
        val r = RimApi(FakeHttp(down = true) { _, _, _ -> HttpResult(200, "") }) { base }.perform(Move.Speed(1, ""), 1)
        assertFalse(r.ok)
    }
}
