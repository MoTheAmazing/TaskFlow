package com.taskflow.app.core.deeplink

import com.taskflow.app.core.data.Priority
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DeepLinkTest {
    @Test fun fullAddLink() {
        val link = parseAddTaskUri(
            "taskflow://add?title=Gym%20session&date=tomorrow%205pm&project=Personal&priority=high",
        )!!
        assertEquals("Gym session", link.title)
        assertEquals("tomorrow 5pm", link.date)
        assertEquals("Personal", link.project)
        assertEquals(Priority.HIGH, link.priority)
    }

    @Test fun legacyNewHostAndAliases() {
        val link = parseAddTaskUri("taskflow://new?text=Call+bank&category=Work&priority=med")!!
        assertEquals("Call bank", link.title)
        assertEquals("Work", link.project)
        assertEquals(Priority.MEDIUM, link.priority)
    }

    @Test fun isoDateKeptAsText() {
        assertEquals("2026-12-29T17:00", parseAddTaskUri("taskflow://add?date=2026-12-29T17:00")!!.date)
    }

    @Test fun emptyParamsAndUnknownPriorityIgnored() {
        val link = parseAddTaskUri("taskflow://add?title=&priority=urgent&foo=bar")!!
        assertNull(link.title)
        assertNull(link.priority)
    }

    @Test fun bareAddLink() {
        assertEquals(AddTaskLink(), parseAddTaskUri("taskflow://add"))
    }

    @Test fun editLinkByQuery() {
        assertEquals("abc-123", parseEditTaskUri("taskflow://edit?id=abc-123"))
    }

    @Test fun editLinkByPathAndEncoded() {
        assertEquals("a b", parseEditTaskUri("taskflow://edit/a%20b"))
        assertEquals("x/y", parseEditTaskUri("taskflow://edit?id=x%2Fy"))
    }

    @Test fun editLinkRejectsMissingIdAndOtherHosts() {
        assertNull(parseEditTaskUri("taskflow://edit"))
        assertNull(parseEditTaskUri("taskflow://edit?id="))
        assertNull(parseEditTaskUri("taskflow://add?id=abc"))
        assertNull(parseEditTaskUri("https://edit?id=abc"))
    }

    @Test fun rejectsOtherHostsAndSchemes() {
        assertNull(parseAddTaskUri("taskflow://search?title=x"))
        assertNull(parseAddTaskUri("https://add?title=x"))
        assertNull(parseAddTaskUri("not a uri"))
        assertNull(parseAddTaskUri(""))
    }
}
