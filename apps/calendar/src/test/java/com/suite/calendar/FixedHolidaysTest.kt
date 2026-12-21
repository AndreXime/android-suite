package com.suite.calendar

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FixedHolidaysTest {
    @Test
    fun christmasEveIsAlwaysDecember24() {
        val holidays = fixedHolidays(2026)
        assertTrue(holidays.any { it.date == "2026-12-24" && it.name == "Véspera de Natal" })
        assertTrue(fixedHolidays(2030).any { it.date == "2030-12-24" && it.name == "Véspera de Natal" })
    }

    @Test
    fun mergeKeepsApiHolidayAndAddsFixedDateOnSameDay() {
        val api = listOf(Holiday(date = "2026-10-12", name = "Nossa Senhora Aparecida"))
        val merged = mergeHolidays(api, fixedHolidays(2026))
        val octoberTwelfth = merged.filter { it.date == "2026-10-12" }.map { it.name }
        assertEquals(
            listOf("Nossa Senhora Aparecida", "Dia das Crianças"),
            octoberTwelfth,
        )
    }
}
