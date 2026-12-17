package com.jondude1.rimplayer.game

import org.json.JSONArray
import org.json.JSONObject

data class Cell(val x: Int, val z: Int)

/** A rectangle of map cells, corners included. */
data class Area(val a: Cell, val b: Cell) {
    val width: Int get() = kotlin.math.abs(a.x - b.x) + 1
    val depth: Int get() = kotlin.math.abs(a.z - b.z) + 1
    override fun toString(): String = "(${a.x},${a.z})–(${b.x},${b.z})"
}

/**
 * Everything Hermes is allowed to do in the game. These are the orders a player gives with
 * the mouse; nothing here spawns items, edits pawns, triggers events or uses dev mode.
 * If a move isn't in this list, the app can't send it.
 */
sealed interface Move {
    val why: String

    data class Speed(val speed: Int, override val why: String) : Move
    data class WorkPriority(val pawn: Int, val work: String, val priority: Int, override val why: String) : Move
    data class Schedule(val pawn: Int, val fromHour: Int, val toHour: Int, val assignment: String, override val why: String) : Move
    data class Research(val project: String, override val why: String) : Move
    data class Bill(val building: Int, val recipe: String, val mode: String, val count: Int?, override val why: String) : Move
    data class Designate(val kind: String, val area: Area, override val why: String) : Move
    data class Build(val thing: String, val stuff: String?, val rotation: Int, val cells: List<Cell>, val floor: Boolean, override val why: String) : Move
    data class GrowZone(val plant: String, val area: Area, override val why: String) : Move
    data class Stockpile(val area: Area, val name: String?, val priority: Int?, override val why: String) : Move
    data class Tend(val patient: Int, val doctor: Int?, override val why: String) : Move
    data class BedRest(val patient: Int, override val why: String) : Move
    data class Unforbid(val things: List<Int>, override val why: String) : Move
    data class Watch(val pawn: Int, override val why: String) : Move
}

/** What Hermes decided this turn: its reasoning, the moves the app accepted, and any it refused. */
data class Plan(val thought: String, val moves: List<Move>, val refused: List<String>)

object MoveParser {
    const val MAX_MOVES = 8
    const val MAX_AREA_SIDE = 40
    const val MAX_BUILD_CELLS = 80
    const val MAX_MAP_COORD = 400

    val assignments = listOf("Anything", "Work", "Joy", "Sleep", "Meditate")
    val designations = listOf("Mine", "Harvest", "Hunt", "Deconstruct")
    val billModes = mapOf("forever" to "Forever", "count" to "RepeatCount", "until" to "TargetCount")

    fun parse(reply: JSONObject): Plan {
        val thought = reply.optString("thought").trim().take(600)
        val raw = reply.optJSONArray("moves") ?: reply.optJSONArray("actions") ?: JSONArray()
        val moves = mutableListOf<Move>()
        val refused = mutableListOf<String>()
        for (i in 0 until raw.length()) {
            val o = raw.optJSONObject(i)
            if (o == null) { refused += "Move ${i + 1} wasn't an object"; continue }
            if (moves.size >= MAX_MOVES) { refused += "Skipped \"${o.optString("do")}\": only $MAX_MOVES moves a turn"; continue }
            try {
                moves += one(o)
            } catch (e: IllegalArgumentException) {
                refused += "Refused \"${o.optString("do").ifBlank { "?" }}\": ${e.message}"
            }
        }
        return Plan(thought, moves, refused)
    }

    private fun one(o: JSONObject): Move {
        val why = o.optString("why").trim().take(240)
        return when (val kind = o.optString("do").trim().lowercase()) {
            "speed" -> Move.Speed(int(o, "speed", 0, 3), why)
            "work" -> Move.WorkPriority(id(o, "pawn"), name(o, "work"), int(o, "priority", 0, 4), why)
            "schedule" -> {
                val from = int(o, "from_hour", 0, 23)
                val to = if (o.has("to_hour")) int(o, "to_hour", 0, 23) else from
                Move.Schedule(id(o, "pawn"), from, to, oneOf(o, "assignment", assignments), why)
            }
            "research" -> Move.Research(name(o, "project"), why)
            "bill" -> {
                val mode = billModes[o.optString("mode", "count").trim().lowercase()]
                    ?: throw IllegalArgumentException("mode must be forever, count or until")
                val count = if (mode == "Forever") null else int(o, "count", 1, 500)
                Move.Bill(id(o, "building"), name(o, "recipe"), mode, count, why)
            }
            "designate" -> Move.Designate(oneOf(o, "kind", designations), area(o), why)
            "build" -> {
                val cells = cells(o)
                Move.Build(name(o, "thing"), o.optString("stuff").trim().takeIf { it.isNotEmpty() }?.also { requireName(it, "stuff") },
                    if (o.has("rotation")) int(o, "rotation", 0, 3) else 0, cells, o.optBoolean("floor", false), why)
            }
            "grow" -> Move.GrowZone(name(o, "plant"), area(o), why)
            "stockpile" -> Move.Stockpile(area(o), o.optString("name").trim().take(40).ifBlank { null },
                if (o.has("priority")) int(o, "priority", 1, 5) else null, why)
            "tend" -> Move.Tend(id(o, "patient"), if (o.has("doctor")) id(o, "doctor") else null, why)
            "rest" -> Move.BedRest(id(o, "patient"), why)
            "unforbid" -> {
                val arr = o.optJSONArray("things") ?: throw IllegalArgumentException("things must be a list of ids")
                require(arr.length() in 1..50) { "things must list 1 to 50 ids" }
                Move.Unforbid((0 until arr.length()).map { arr.optInt(it, -1).also { v -> require(v >= 0) { "bad thing id" } } }, why)
            }
            "watch" -> Move.Watch(id(o, "pawn"), why)
            "" -> throw IllegalArgumentException("no \"do\"")
            else -> throw IllegalArgumentException("not a move the app allows")
        }
    }

    private fun int(o: JSONObject, key: String, min: Int, max: Int): Int {
        val v = o.opt(key) ?: throw IllegalArgumentException("$key is missing")
        val n = when (v) {
            is Number -> if (v.toDouble() % 1.0 == 0.0) v.toInt() else throw IllegalArgumentException("$key must be a whole number")
            is String -> v.trim().toIntOrNull() ?: throw IllegalArgumentException("$key must be a number")
            else -> throw IllegalArgumentException("$key must be a number")
        }
        require(n in min..max) { "$key must be $min to $max" }
        return n
    }

    private fun id(o: JSONObject, key: String): Int = int(o, key, 0, Int.MAX_VALUE)

    private val nameChars = Regex("^[A-Za-z0-9_.\\- ]{1,80}$")

    private fun requireName(v: String, key: String) =
        require(nameChars.matches(v)) { "$key has characters a game name can't have" }

    private fun name(o: JSONObject, key: String): String {
        val v = o.optString(key).trim()
        require(v.isNotEmpty()) { "$key is missing" }
        requireName(v, key)
        return v
    }

    private fun oneOf(o: JSONObject, key: String, allowed: List<String>): String {
        val v = o.optString(key).trim()
        return allowed.firstOrNull { it.equals(v, ignoreCase = true) }
            ?: throw IllegalArgumentException("$key must be one of ${allowed.joinToString()}")
    }

    private fun cell(v: Any?, what: String): Cell {
        val (x, z) = when (v) {
            is JSONArray -> Pair(v.opt(0), v.opt(1))
            is JSONObject -> Pair(v.opt("x"), v.opt("z") ?: v.opt("y"))
            else -> throw IllegalArgumentException("$what must be [x, z]")
        }
        val xi = (x as? Number)?.toInt() ?: throw IllegalArgumentException("$what must be [x, z]")
        val zi = (z as? Number)?.toInt() ?: throw IllegalArgumentException("$what must be [x, z]")
        require(xi in 0..MAX_MAP_COORD && zi in 0..MAX_MAP_COORD) { "$what is off the map" }
        return Cell(xi, zi)
    }

    private fun area(o: JSONObject): Area {
        val a = Area(cell(o.opt("from"), "from"), cell(o.opt("to"), "to"))
        require(a.width <= MAX_AREA_SIDE && a.depth <= MAX_AREA_SIDE) { "area is bigger than ${MAX_AREA_SIDE}x$MAX_AREA_SIDE" }
        return a
    }

    private fun cells(o: JSONObject): List<Cell> {
        val list = mutableListOf<Cell>()
        o.optJSONArray("cells")?.let { arr -> for (i in 0 until arr.length()) list += cell(arr.opt(i), "cell") }
        if (o.has("from") && o.has("to")) {
            val a = area(o)
            for (x in minOf(a.a.x, a.b.x)..maxOf(a.a.x, a.b.x)) for (z in minOf(a.a.z, a.b.z)..maxOf(a.a.z, a.b.z)) list += Cell(x, z)
        } else if (o.has("at")) list += cell(o.opt("at"), "at")
        val distinct = list.distinct()
        require(distinct.isNotEmpty()) { "give cells, at, or from and to" }
        require(distinct.size <= MAX_BUILD_CELLS) { "more than $MAX_BUILD_CELLS cells at once" }
        return distinct
    }

    /** A short line for the move log and the panel over the game. */
    fun describe(m: Move, names: Map<Int, String> = emptyMap()): String {
        fun p(id: Int) = names[id] ?: "pawn $id"
        return when (m) {
            is Move.Speed -> "Game speed → " + listOf("paused", "normal", "fast", "superfast")[m.speed]
            is Move.WorkPriority -> "${p(m.pawn)}: ${m.work} priority ${if (m.priority == 0) "off" else m.priority}"
            is Move.Schedule -> "${p(m.pawn)}: ${m.assignment} " + if (m.fromHour == m.toHour) "at ${m.fromHour}h" else "${m.fromHour}h–${m.toHour}h"
            is Move.Research -> "Research ${m.project}"
            is Move.Bill -> "Bill ${m.recipe}" + (m.count?.let { " ×$it" } ?: " forever")
            is Move.Designate -> "${m.kind} ${m.area}"
            is Move.Build -> "Build ${m.thing}" + (m.stuff?.let { " from $it" } ?: "") + " on ${m.cells.size} cell" + if (m.cells.size == 1) "" else "s"
            is Move.GrowZone -> "Grow ${m.plant} ${m.area}"
            is Move.Stockpile -> "Stockpile ${m.name ?: ""} ${m.area}".replace("  ", " ")
            is Move.Tend -> "Tend ${p(m.patient)}" + (m.doctor?.let { " by ${p(it)}" } ?: "")
            is Move.BedRest -> "Bed rest for ${p(m.patient)}"
            is Move.Unforbid -> "Unforbid ${m.things.size} item" + if (m.things.size == 1) "" else "s"
            is Move.Watch -> "Camera on ${p(m.pawn)}"
        }
    }
}
