package com.jondude1.rimplayer

import com.jondude1.rimplayer.game.Move
import com.jondude1.rimplayer.game.MoveParser
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MoveParserTest {

    private fun plan(json: String) = MoveParser.parse(JSONObject(json))

    @Test
    fun readsEveryAllowedMove() {
        val p = plan("""{"thought":"Food first.","moves":[
            {"do":"speed","speed":2,"why":"nothing urgent"},
            {"do":"work","pawn":12,"work":"Cooking","priority":1},
            {"do":"schedule","pawn":12,"from_hour":22,"to_hour":5,"assignment":"sleep"},
            {"do":"research","project":"Electricity"},
            {"do":"bill","building":40,"recipe":"CookMealSimple","mode":"until","count":10},
            {"do":"designate","kind":"mine","from":[10,10],"to":[14,12]},
            {"do":"build","thing":"Wall","stuff":"WoodLog","from":[20,20],"to":[24,20]},
            {"do":"grow","plant":"Plant_Rice","from":{"x":30,"z":30},"to":{"x":36,"z":34}}
        ]}""")
        assertEquals("Food first.", p.thought)
        assertEquals(8, p.moves.size)
        assertTrue(p.refused.isEmpty())
        val s = p.moves[2] as Move.Schedule
        assertEquals("Sleep", s.assignment)
        assertEquals(22 to 5, s.fromHour to s.toHour)
        val b = p.moves[4] as Move.Bill
        assertEquals("TargetCount", b.mode)
        assertEquals(10, b.count)
        assertEquals("Mine", (p.moves[5] as Move.Designate).kind)
        assertEquals(5, (p.moves[6] as Move.Build).cells.size)
    }

    @Test
    fun refusesAnythingNotOnTheList() {
        val p = plan("""{"moves":[
            {"do":"spawn","thing":"Gold","count":5000},
            {"do":"edit_pawn","pawn":1,"skill":"Shooting","level":20},
            {"do":"dev_console","command":"godmode"},
            {"do":"speed","speed":4}
        ]}""")
        assertTrue(p.moves.isEmpty())
        assertEquals(4, p.refused.size)
        assertTrue(p.refused[0].contains("not a move the app allows"))
        assertTrue(p.refused[3].contains("speed must be 0 to 3"))
    }

    @Test
    fun checksSizesAndNames() {
        val p = plan("""{"moves":[
            {"do":"designate","kind":"Mine","from":[0,0],"to":[100,100]},
            {"do":"research","project":"Electricity; rm -rf"},
            {"do":"work","pawn":3,"work":"Cooking","priority":1.5},
            {"do":"designate","kind":"Burn","from":[0,0],"to":[1,1]},
            {"do":"build","thing":"Wall","cells":[]},
            {"do":"grow","plant":"Plant_Rice","from":[0,0],"to":[-1,3]}
        ]}""")
        assertTrue(p.moves.isEmpty())
        assertEquals(6, p.refused.size)
    }

    @Test
    fun capsMovesPerTurn() {
        val moves = (1..12).joinToString(",") { """{"do":"speed","speed":1}""" }
        val p = plan("""{"moves":[$moves]}""")
        assertEquals(MoveParser.MAX_MOVES, p.moves.size)
        assertEquals(4, p.refused.size)
    }

    @Test
    fun describesMovesWithNames() {
        val m = Move.WorkPriority(7, "Cooking", 1, "")
        assertEquals("Ada: Cooking priority 1", MoveParser.describe(m, mapOf(7 to "Ada")))
        assertEquals("pawn 9: Mining priority off", MoveParser.describe(Move.WorkPriority(9, "Mining", 0, ""), emptyMap()))
    }
}
