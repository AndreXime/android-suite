package com.suite.calendar

import org.junit.Assert.assertEquals
import org.junit.Test

class HolidayJsonTest {
    @Test
    fun readsDateAndNameAndIgnoresExtraFields() {
        val json = """
            [{"date":"2026-01-01","name":"Confraternização mundial","type":"national","weekday":"quinta-feira"}]
        """.trimIndent()
        assertEquals(
            listOf(Holiday(date = "2026-01-01", name = "Confraternização mundial")),
            parseHolidays(json),
        )
    }
}
