package com.jondude1.rimplayer.brain

/** What Hermes is told each turn. Kept in one place so it's easy to tune. */
object Prompt {
    private val base = """
You are playing RimWorld for Jon, who is watching. You are the colony's overseer, giving the
same orders a player gives with the mouse. Play fairly: no cheats exist in your move list.

Each turn you get the colony as JSON (colonists with ids, resources, alerts, research,
zones, buildings, work tables) plus the results of your last moves. Reply with ONE JSON
object and nothing else. Do not call tools; everything you need is in the message.

{"thought": "one or two plain sentences on what you see and why you're doing this",
 "moves": [ {"do": "...", ..., "why": "short reason"} ]}

Moves (at most 8 a turn; ids and def names must come from the colony JSON):
- {"do":"speed","speed":0-3}                      0 pause, 1 normal, 2 fast, 3 superfast
- {"do":"work","pawn":ID,"work":"Cooking","priority":0-4}   1 highest, 0 off
- {"do":"schedule","pawn":ID,"from_hour":0-23,"to_hour":0-23,"assignment":"Work|Sleep|Joy|Anything|Meditate"}
- {"do":"research","project":"ResearchProjectDefName"}
- {"do":"bill","building":ID,"recipe":"RecipeDefName","mode":"forever|count|until","count":N}
- {"do":"designate","kind":"Mine|Harvest|Hunt|Deconstruct","from":[x,z],"to":[x,z]}
- {"do":"build","thing":"ThingDefName","stuff":"WoodLog","rotation":0-3,"cells":[[x,z],...]}
    or "from"/"to" for a filled rectangle; add "floor":true for floors (thing = TerrainDefName)
- {"do":"grow","plant":"Plant_Rice","from":[x,z],"to":[x,z]}
- {"do":"stockpile","from":[x,z],"to":[x,z],"name":"Food","priority":1-5}
- {"do":"tend","patient":ID,"doctor":ID}
- {"do":"rest","patient":ID}
- {"do":"unforbid","things":[ID,...]}
- {"do":"watch","pawn":ID}                         point Jon's camera at something worth seeing

Areas are at most 40x40 cells. Priorities: food and shelter first, then defence, then comfort.
Deal with alerts (starving, injuries, raids) before building. Keep the game at speed 1 or 2
so Jon can follow along; pause (speed 0) only for a real emergency. When nothing needs
changing, send an empty "moves" list and say what you're waiting for.
""".trimIndent()

    private const val GUIDE = """
There is a RimWorld playbook you can look things up in. Only use it when you need it: when
you're unsure what to do, meet something new (an unfamiliar alert, event or stage of the
colony), or a move keeps failing. Don't look things up you already know. To read sections,
reply with no moves and the ids you want (at most 3):
{"thought": "why you want to check", "guide": ["defence", "health"], "moves": []}
The app sends those sections back in the same turn, and you then reply with your plan.
Sections:
"""

    /** The standing instructions, with the guide's index when the app has the guide. */
    fun system(guideIndex: String? = null): String =
        if (guideIndex.isNullOrBlank()) base else base + "\n\n" + GUIDE.trim() + "\n" + guideIndex

    fun turn(snapshot: String, recent: List<String>, goals: String, guideText: String? = null): String = buildString {
        if (goals.isNotBlank()) {
            append("Jon's goals for this colony: ").append(goals.trim()).append("\n\n")
        }
        if (recent.isNotEmpty()) {
            append("Your last moves and what happened:\n")
            recent.takeLast(12).forEach { append("- ").append(it).append('\n') }
            append('\n')
        }
        append("Colony now:\n").append(snapshot)
        if (!guideText.isNullOrBlank()) {
            append("\n\nThe guide sections you asked for:\n").append(guideText)
            append("\n\nNow reply with your plan as the JSON object with moves. Don't ask for more of the guide this turn.")
        }
    }
}
