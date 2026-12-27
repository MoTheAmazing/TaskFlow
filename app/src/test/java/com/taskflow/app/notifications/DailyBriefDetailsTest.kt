package com.taskflow.app.notifications

import org.junit.Assert.assertEquals
import org.junit.Test

class DailyBriefDetailsTest {
    @Test
    fun shortListIsShownInFull() {
        assertEquals("Gym\nCall Sam", dailyBriefDetails(listOf("Gym", "Call Sam")))
    }

    @Test
    fun longListIsCappedWithMoreLine() {
        val titles = (1..8).map { "Task $it" }
        assertEquals(
            "Task 1\nTask 2\nTask 3\nTask 4\nTask 5\n+3 more",
            dailyBriefDetails(titles),
        )
    }

    @Test
    fun exactlyAtCapHasNoMoreLine() {
        val titles = (1..5).map { "Task $it" }
        assertEquals(titles.joinToString("\n"), dailyBriefDetails(titles))
    }

    @Test
    fun longAndMultilineTitlesCollapseToOneEllipsisedLine() {
        val long = "word ".repeat(30).trim()
        val details = dailyBriefDetails(listOf("first\nsecond", long))
        val lines = details.lines()
        assertEquals(2, lines.size)
        assertEquals("first second", lines[0])
        assertEquals(true, lines[1].endsWith("\u2026"))
        assertEquals(true, lines[1].length <= 60)
    }
}
