package com.jondude1.rimplayer.pilot

import com.jondude1.rimplayer.brain.Brain
import com.jondude1.rimplayer.brain.ReplyParser
import com.jondude1.rimplayer.game.Move
import com.jondude1.rimplayer.game.MoveParser
import com.jondude1.rimplayer.game.RimApi
import java.io.IOException

/** One line of a turn in the log: a move and how it went, or a move the app refused. */
data class LogLine(val text: String, val why: String, val ok: Boolean, val detail: String)

/** One of Hermes's turns, as Jon sees it in the panel and the log. */
data class LogEntry(val at: Long, val thought: String, val lines: List<LogLine>, val problem: String? = null)

/**
 * A turn of play: look at the colony, ask Hermes, check its moves against the allowed list,
 * carry them out, and remember the results so Hermes sees them next turn.
 */
class Pilot(private val game: RimApi, private val brain: Brain, private val clock: () -> Long = System::currentTimeMillis) {

    private val recent = ArrayDeque<String>()

    data class Options(val goals: String, val announce: Boolean, val allowCamera: Boolean)

    @Throws(IOException::class)
    fun turn(mapId: Int, options: Options): LogEntry {
        val snapshot = game.snapshot(mapId)
        val reply = brain.decide(snapshot.text, recent.toList(), options.goals)
        val json = ReplyParser.extract(reply)
        if (json == null) {
            remember("Your last reply had no JSON plan. Reply with only the JSON object.")
            return LogEntry(clock(), "", emptyList(), "Hermes answered without a plan: " + reply.take(160))
        }
        val plan = MoveParser.parse(json)
        val lines = mutableListOf<LogLine>()
        for (move in plan.moves) {
            val text = MoveParser.describe(move, snapshot.pawnNames)
            if (move is Move.Watch && !options.allowCamera) {
                lines += LogLine(text, move.why, true, "Skipped: camera moves are off in Settings")
                continue
            }
            val res = game.perform(move, mapId)
            lines += LogLine(text, move.why, res.ok, res.message)
            remember("$text: " + if (res.ok) "done" else "failed (${res.message})")
        }
        for (r in plan.refused) {
            lines += LogLine(r, "", false, "Not sent to the game")
            remember(r)
        }
        if (options.announce && plan.thought.isNotBlank()) game.announce("Hermes: " + plan.thought)
        return LogEntry(clock(), plan.thought, lines)
    }

    private fun remember(s: String) {
        recent.addLast(s)
        while (recent.size > 16) recent.removeFirst()
    }
}
