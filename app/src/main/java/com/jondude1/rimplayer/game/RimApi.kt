package com.jondude1.rimplayer.game

import com.jondude1.rimplayer.net.Http
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.URLEncoder

sealed interface GameStatus {
    /** RIMAPI didn't answer: RimDroid is closed, the game is still loading, or the mod isn't on. */
    data object NotRunning : GameStatus
    /** The game answers but no colony is loaded (main menu, loading screen). */
    data object NoColony : GameStatus
    data class Colony(val mapId: Int, val paused: Boolean, val colonists: Int) : GameStatus
}

data class MoveResult(val ok: Boolean, val message: String)

/** What the game looks like right now, ready to hand to Hermes. */
data class Snapshot(val text: String, val pawnNames: Map<Int, String>)

/**
 * Talks to the RIMAPI mod running inside RimWorld (in RimDroid, on this phone).
 * Every order goes through [perform], which only knows the moves in [Move].
 */
class RimApi(private val http: Http, private val baseUrl: () -> String) {

    private fun url(path: String, query: Map<String, Any?> = emptyMap()): String {
        val q = query.filterValues { it != null }.entries.joinToString("&") { (k, v) ->
            "${enc(k)}=${enc(v.toString())}"
        }
        return baseUrl().trim().trimEnd('/') + path + if (q.isEmpty()) "" else "?$q"
    }

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

    /** Reads `data` from a RIMAPI answer, or throws with the game's own error. */
    private fun data(body: String): Any? {
        val o = JSONObject(body)
        if (!o.optBoolean("success", true)) throw IOException(errors(o) ?: "The game said no")
        return o.opt("data")
    }

    private fun errors(o: JSONObject): String? {
        val arr = o.optJSONArray("errors") ?: return o.optString("message").ifBlank { null }
        return (0 until arr.length()).joinToString("; ") { arr.optString(it) }.ifBlank { null }
    }

    fun status(): GameStatus {
        return try {
            val r = http.get(url("/api/v1/game/state"), timeoutMs = 3_000)
            if (!r.ok) return GameStatus.NotRunning
            val st = data(r.body) as? JSONObject ?: return GameStatus.NoColony
            val playing = st.optString("program_state").equals("Playing", ignoreCase = true)
            if (!playing || st.optInt("map_count", 0) <= 0) return GameStatus.NoColony
            val mapId = homeMap() ?: return GameStatus.NoColony
            GameStatus.Colony(mapId, st.optBoolean("is_paused"), st.optInt("colonist_count"))
        } catch (e: IOException) {
            GameStatus.NotRunning
        } catch (e: org.json.JSONException) {
            GameStatus.NotRunning
        }
    }

    private fun homeMap(): Int? {
        val r = http.get(url("/api/v1/maps"), timeoutMs = 4_000)
        if (!r.ok) return null
        val maps = data(r.body) as? JSONArray ?: return null
        var first: Int? = null
        for (i in 0 until maps.length()) {
            val m = maps.optJSONObject(i) ?: continue
            val id = if (m.has("id")) m.optInt("id") else continue
            if (first == null) first = id
            if (m.optBoolean("is_player_home")) return id
        }
        return first
    }

    /** One look at the colony: each part fetched on its own, so one failing part doesn't blind Hermes. */
    fun snapshot(mapId: Int, budget: Int = 24_000): Snapshot {
        val parts = linkedMapOf(
            "game" to url("/api/v1/game/state"),
            "time" to url("/api/v1/datetime"),
            "weather" to url("/api/v1/map/weather", mapOf("map_id" to mapId)),
            "alerts" to url("/api/v1/ui/alerts"),
            "colonists" to url("/api/v1/colonists/detailed"),
            "resources" to url("/api/v1/resources/summary", mapOf("map_id" to mapId)),
            "research" to url("/api/v1/research/summary"),
            "current_research" to url("/api/v1/research/project"),
            "work_types" to url("/api/v1/work-list"),
            "zones" to url("/api/v1/map/zones", mapOf("map_id" to mapId)),
            "rooms" to url("/api/v1/map/rooms", mapOf("map_id" to mapId)),
            "buildings" to url("/api/v1/map/buildings", mapOf("map_id" to mapId)),
            "work_tables" to url("/api/v1/map/work-tables", mapOf("map_id" to mapId)),
            "farm" to url("/api/v1/map/farm/summary", mapOf("map_id" to mapId)),
        )
        val out = JSONObject().put("map_id", mapId)
        var names = emptyMap<Int, String>()
        for ((key, u) in parts) {
            val value: Any? = try {
                val r = http.get(u, timeoutMs = 6_000)
                if (r.ok) data(r.body) else "unavailable (HTTP ${r.code})"
            } catch (e: Exception) {
                "unavailable"
            }
            if (key == "colonists") names = pawnNames(value)
            val arrays = if (key == "buildings") 60 else 25
            out.put(key, JsonTrim.trim(value, maxArray = arrays) ?: "none")
        }
        return Snapshot(JsonTrim.fit(out.toString(), budget), names)
    }

    private fun pawnNames(v: Any?): Map<Int, String> {
        val arr = v as? JSONArray ?: return emptyMap()
        val map = mutableMapOf<Int, String>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val c = o.optJSONObject("colonist") ?: o.optJSONObject("pawn") ?: o
            val id = when {
                c.has("id") -> c.optInt("id")
                c.has("pawn_id") -> c.optInt("pawn_id")
                else -> continue
            }
            val name = c.optString("name").ifBlank { c.optString("label") }
            if (name.isNotBlank()) map[id] = name
        }
        return map
    }

    /** Carries out one allowed move. Never throws: the result goes in the log either way. */
    fun perform(move: Move, mapId: Int): MoveResult = try {
        val r = when (move) {
            is Move.Speed -> http.post(url("/api/v1/game/speed", mapOf("speed" to move.speed)), null)
            is Move.WorkPriority -> http.post(url("/api/v1/colonist/work-priority"),
                JSONObject().put("id", move.pawn).put("work", move.work).put("priority", move.priority).toString())
            is Move.Schedule -> return schedule(move)
            is Move.Research -> http.post(url("/api/v1/research/target", mapOf("name" to move.project, "force" to false)), null)
            is Move.Bill -> {
                val body = JSONObject().put("recipe_def_name", move.recipe).put("repeat_mode", move.mode)
                when (move.mode) {
                    "RepeatCount" -> body.put("repeat_count", move.count)
                    "TargetCount" -> body.put("target_count", move.count)
                }
                http.post(url("/api/v1/buildings/bills/add", mapOf("building_id" to move.building)), body.toString())
            }
            is Move.Designate -> http.post(url("/api/v1/order/designate/area"),
                JSONObject().put("map_id", mapId).put("type", move.kind)
                    .put("point_a", pos(move.area.a)).put("point_b", pos(move.area.b)).toString())
            is Move.Build -> http.post(url("/api/v1/builder/blueprint"), blueprint(move, mapId).toString(), timeoutMs = 10_000)
            is Move.GrowZone -> http.post(url("/api/v1/map/zone/growing"),
                JSONObject().put("map_id", mapId).put("plant_def", move.plant)
                    .put("point_a", pos(move.area.a)).put("point_b", pos(move.area.b)).toString())
            is Move.Stockpile -> http.post(url("/api/v1/map/zone/stockpile"),
                JSONObject().put("map_id", mapId).put("point_a", pos(move.area.a)).put("point_b", pos(move.area.b))
                    .apply { move.name?.let { put("name", it) }; move.priority?.let { put("priority", it) } }.toString())
            is Move.Tend -> http.post(url("/api/v1/pawn/medical/tend"),
                JSONObject().put("patient_pawn_id", move.patient).apply { move.doctor?.let { put("doctor_pawn_id", it) } }.toString())
            is Move.BedRest -> http.post(url("/api/v1/pawn/medical/bed-rest"),
                JSONObject().put("patient_pawn_id", move.patient).toString())
            is Move.Unforbid -> http.post(url("/api/v1/things/set-forbidden"),
                JSONObject().put("map_id", mapId).put("thing_ids", JSONArray(move.things)).put("forbidden", false).toString())
            is Move.Watch -> http.post(url("/api/v1/camera/follow/pawn", mapOf("pawn_id" to move.pawn)), null)
        }
        result(r.code, r.body)
    } catch (e: Exception) {
        MoveResult(false, "Couldn't reach the game: ${e.message ?: e.javaClass.simpleName}")
    }

    private fun schedule(m: Move.Schedule): MoveResult {
        val hours = if (m.fromHour <= m.toHour) (m.fromHour..m.toHour).toList()
        else (m.fromHour..23).toList() + (0..m.toHour).toList()
        for (h in hours) {
            val r = http.post(url("/api/v1/colonist/time-assignment"),
                JSONObject().put("pawn_id", m.pawn).put("hour", h).put("assignment", m.assignment).toString())
            val res = result(r.code, r.body)
            if (!res.ok) return res
        }
        return MoveResult(true, "Done")
    }

    private fun result(code: Int, body: String): MoveResult {
        val o = try { JSONObject(body) } catch (e: Exception) { null }
        return when {
            o != null && o.optBoolean("success", code in 200..299) -> MoveResult(true, "Done")
            o != null -> MoveResult(false, errors(o) ?: "The game said no (HTTP $code)")
            code in 200..299 -> MoveResult(true, "Done")
            else -> MoveResult(false, "The game said no (HTTP $code)")
        }
    }

    private fun pos(c: Cell) = JSONObject().put("x", c.x).put("y", 0).put("z", c.z)

    /** Places real blueprints for colonists to build; never spawns finished things or clears what's there. */
    internal fun blueprint(m: Move.Build, mapId: Int): JSONObject {
        val minX = m.cells.minOf { it.x }
        val minZ = m.cells.minOf { it.z }
        val floors = JSONArray()
        val buildings = JSONArray()
        for (c in m.cells) {
            val item = JSONObject().put("def_name", m.thing).put("rel_x", c.x - minX).put("rel_z", c.z - minZ)
            if (m.floor) floors.put(item) else {
                m.stuff?.let { item.put("stuff_def_name", it) }
                buildings.put(item.put("rotation", m.rotation))
            }
        }
        val width = m.cells.maxOf { it.x } - minX + 1
        val height = m.cells.maxOf { it.z } - minZ + 1
        return JSONObject()
            .put("map_id", mapId)
            .put("position", pos(Cell(minX, minZ)))
            .put("clear_obstacles", false)
            .put("blueprint", JSONObject().put("width", width).put("height", height).put("floors", floors).put("buildings", buildings))
    }

    /** Shows a line of text over the game, so what Hermes is doing is visible right in RimWorld. */
    fun announce(text: String) {
        try {
            http.post(url("/api/v1/ui/announce"),
                JSONObject().put("text", text.take(140)).put("duration", 6.0).put("color", "#9FD3FF").put("scale", 1.4).toString(),
                timeoutMs = 3_000)
        } catch (_: Exception) {
            // Showing the line is a nicety; the move log still has it.
        }
    }
}
