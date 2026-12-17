package com.jondude1.rimplayer.brain

import android.content.Context

/**
 * The RimWorld playbook Hermes can look things up in. Hermes only ever sees the one-line
 * index; it asks for a section by id when it's unsure, and the app sends just that section.
 */
class Guide(text: String) {

    data class Section(val id: String, val title: String, val whenToRead: String, val body: String)

    data class Lookup(val text: String, val titles: List<String>, val unknown: List<String>)

    val sections: Map<String, Section> = parse(text)

    /** One line per section, for the system prompt. */
    fun index(): String = sections.values.joinToString("\n") { "- ${it.id}: ${it.title} (${it.whenToRead})" }

    /** The sections Hermes asked for, at most [MAX_PER_TURN], plus a note on any it got wrong. */
    fun lookup(ids: List<String>): Lookup {
        val wanted = ids.map { it.trim().lowercase() }.filter { it.isNotEmpty() }.distinct().take(MAX_PER_TURN)
        val found = wanted.mapNotNull { sections[it] }
        val unknown = wanted.filter { it !in sections }
        val text = buildString {
            for (s in found) append("## ").append(s.title).append('\n').append(s.body).append("\n\n")
            if (unknown.isNotEmpty()) {
                append("There is no section called ").append(unknown.joinToString()).append(". The ids are: ")
                append(sections.keys.joinToString()).append(".\n")
            }
        }.trim()
        return Lookup(text, found.map { it.title }, unknown)
    }

    companion object {
        const val MAX_PER_TURN = 3
        const val ASSET = "rimworld_guide.md"

        fun load(context: Context): Guide? = try {
            Guide(context.assets.open(ASSET).bufferedReader().use { it.readText() })
        } catch (e: Exception) {
            null
        }

        private fun parse(text: String): Map<String, Section> {
            val out = linkedMapOf<String, Section>()
            var head: List<String>? = null
            val body = StringBuilder()
            fun flush() {
                val h = head ?: return
                out[h[0]] = Section(h[0], h[1], h[2], body.toString().trim())
            }
            for (line in text.lines()) {
                if (line.startsWith("## ")) {
                    flush()
                    body.clear()
                    val parts = line.removePrefix("## ").split("|").map { it.trim() }
                    head = if (parts.size == 3 && parts.all { it.isNotEmpty() }) listOf(parts[0].lowercase(), parts[1], parts[2]) else null
                } else if (head != null) {
                    body.append(line).append('\n')
                }
            }
            flush()
            return out
        }
    }
}
