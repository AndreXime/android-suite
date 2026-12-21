package com.suite.calendar

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MonthGridTest {
    @Test
    fun december2026StartsOnTuesdayAndHasFortyTwoCells() {
        val cells = monthGrid(2026, 12)
        assertEquals(42, cells.size)
        assertEquals(LocalDate.of(2026, 11, 29), cells.first().date)
        assertFalse(cells.first().inCurrentMonth)
        val firstOfMonth = cells.first { it.date == LocalDate.of(2026, 12, 1) }
        assertTrue(firstOfMonth.inCurrentMonth)
        assertEquals(2, cells.indexOf(firstOfMonth))
    }

    @Test
    fun pagerMovesAcrossYearBoundary() {
        assertEquals(2027 to 1, monthForPage(MonthPagerCenter + 1, 2026, 12))
        assertEquals(2026 to 11, monthForPage(MonthPagerCenter - 1, 2026, 12))
        assertEquals(MonthPagerCenter + 1, pageForMonth(2027, 1, 2026, 12))
    }
}
