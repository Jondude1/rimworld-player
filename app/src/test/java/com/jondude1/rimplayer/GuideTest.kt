package com.jondude1.rimplayer

import com.jondude1.rimplayer.brain.Guide
import com.jondude1.rimplayer.brain.Prompt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class GuideTest {

    private val guide = Guide(File("src/main/assets/${Guide.ASSET}").readText())

    @Test
    fun theShippedGuideHasEverySectionWeNeed() {
        val needed = listOf("limits", "coords", "first-day", "early", "mid", "late", "food", "farming", "shelter",
            "power", "work", "schedule", "research", "defence", "events", "mood", "health", "temperature",
            "storage", "crafting", "animals", "emergency")
        assertEquals(needed.sorted(), guide.sections.keys.sorted())
        guide.sections.values.forEach { assertTrue("${it.id} is too short", it.body.length > 200) }
    }

    @Test
    fun hermesSeesOnlyTheIndexUntilItAsks() {
        val system = Prompt.system(guide.index())
        guide.sections.keys.forEach { assertTrue(system.contains("- $it:")) }
        // The index is short; the full guide is not in the standing prompt.
        assertFalse(system.contains(guide.sections.getValue("defence").body))
        assertTrue(guide.index().length < 3_000)
        assertFalse(Prompt.system(null).contains("playbook"))
    }

    @Test
    fun lookupGivesAtMostThreeSectionsAndNamesWrongIds() {
        val l = guide.lookup(listOf("FOOD", "health", "food", "power", "mood", "nope"))
        assertEquals(listOf("Food, cooking and the freezer", "Health and medicine", "Electricity"), l.titles)
        assertTrue(l.unknown.isEmpty())
        assertFalse(l.text.contains("Mood and mental breaks"))

        val bad = guide.lookup(listOf("lasers"))
        assertTrue(bad.titles.isEmpty())
        assertEquals(listOf("lasers"), bad.unknown)
        assertTrue(bad.text.contains("The ids are: limits"))
    }

    @Test
    fun turnCarriesTheSectionsOnlyWhenAsked() {
        assertFalse(Prompt.turn("{}", emptyList(), "", null).contains("guide sections"))
        assertTrue(Prompt.turn("{}", emptyList(), "", "## Food\nCook.").contains("The guide sections you asked for"))
    }
}
