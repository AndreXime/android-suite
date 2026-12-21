package com.suite.clock

import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class ClockTimeTest {
    @Test
    fun formatsStopwatchAndTimer() {
        assertEquals("00:00.00", formatStopwatch(0))
        assertEquals("01:02.03", formatStopwatch(62_030))
        assertEquals("1:00:00.00", formatStopwatch(3_600_000))
        assertEquals("00:00:00", formatTimerClock(0))
        assertEquals("00:02:30", formatTimerClock(150_000))
        assertEquals("00:00:01", formatTimerClock(1))
    }

    @Test
    fun describesDurationsInPortuguese() {
        assertEquals("2 minutos e 30 segundos", formatPortugueseDuration(150_000))
        assertEquals("1 hora", formatPortugueseDuration(3_600_000))
        assertEquals("1 minuto", formatPortugueseDuration(60_000))
    }

    @Test
    fun schedulesAlarmLaterTodayOrTomorrow() {
        val zone = ZoneId.of("America/Sao_Paulo")
        val now = ZonedDateTime.of(2026, 12, 19, 10, 0, 0, 0, zone).toInstant().toEpochMilli()
        val laterToday = nextAlarmTrigger(11, 30, now, zone)
        val tomorrow = nextAlarmTrigger(9, 0, now, zone)
        assertEquals(
            ZonedDateTime.of(2026, 12, 19, 11, 30, 0, 0, zone).toInstant().toEpochMilli(),
            laterToday,
        )
        assertEquals(
            ZonedDateTime.of(2026, 12, 20, 9, 0, 0, 0, zone).toInstant().toEpochMilli(),
            tomorrow,
        )
    }

    @Test
    fun picksTheSoonestEnabledAlarm() {
        val zone = ZoneId.of("America/Sao_Paulo")
        val now = ZonedDateTime.of(2026, 12, 19, 10, 0, 0, 0, zone).toInstant().toEpochMilli()
        val alarms = listOf(
            Alarm(id = 1, hour = 9, minute = 0, enabled = true),
            Alarm(id = 2, hour = 11, minute = 0, enabled = false),
            Alarm(id = 3, hour = 10, minute = 30, enabled = true),
        )
        assertEquals(
            ZonedDateTime.of(2026, 12, 19, 10, 30, 0, 0, zone).toInstant().toEpochMilli(),
            nextEnabledAlarmAt(alarms, now, zone),
        )
    }
}
