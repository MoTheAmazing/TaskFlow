package com.taskflow.app.ui

import java.time.LocalDate
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class WeekRangeLabelTest {
    @Test
    fun sameYearHasNoYearSuffix() {
        assertEquals(
            "Dec 21 – Dec 27",
            weekRangeLabel(
                LocalDate.of(2026, 12, 21),
                LocalDate.of(2026, 12, 29),
                Locale.US,
            ),
        )
    }

    @Test
    fun crossYearUsesShortYear() {
        // The full ", 2027" form squeezed the "Coming up"
        // heading beside it down to "Coming".
        assertEquals(
            "Dec 28 – Jan 3 ’27",
            weekRangeLabel(
                LocalDate.of(2026, 12, 28),
                LocalDate.of(2026, 12, 29),
                Locale.US,
            ),
        )
    }
}
