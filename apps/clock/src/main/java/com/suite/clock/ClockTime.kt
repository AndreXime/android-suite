package com.suite.clock

import java.time.Instant
import java.time.ZoneId
import java.util.Locale

fun formatDuration(millis: Long): String = formatStopwatch(millis)

fun formatStopwatch(millis: Long): String {
    val safe = millis.coerceAtLeast(0)
    val totalSeconds = safe / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    val centiseconds = (safe % 1000) / 10
    return if (hours > 0) {
        String.format(Locale.US, "%d:%02d:%02d.%02d", hours, minutes, seconds, centiseconds)
    } else {
        String.format(Locale.US, "%02d:%02d.%02d", minutes, seconds, centiseconds)
    }
}

fun formatTimerClock(millis: Long): String {
    val totalSeconds = if (millis <= 0L) 0L else (millis + 999L) / 1000L
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
}

fun formatPortugueseDuration(millis: Long): String {
    val totalSeconds = (millis.coerceAtLeast(0) + 999L) / 1000L
    if (totalSeconds < 60L) {
        return if (totalSeconds == 1L) "1 segundo" else "$totalSeconds segundos"
    }
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    val parts = buildList {
        if (hours == 1L) add("1 hora") else if (hours > 1L) add("$hours horas")
        if (minutes == 1L) add("1 minuto") else if (minutes > 1L) add("$minutes minutos")
        if (hours == 0L && seconds == 1L) add("1 segundo")
        if (hours == 0L && seconds > 1L) add("$seconds segundos")
    }
    return when (parts.size) {
        0 -> "0 segundos"
        1 -> parts[0]
        2 -> "${parts[0]} e ${parts[1]}"
        else -> "${parts[0]}, ${parts[1]} e ${parts[2]}"
    }
}

fun nextAlarmTrigger(hour: Int, minute: Int, nowMillis: Long, zone: ZoneId): Long {
    val now = Instant.ofEpochMilli(nowMillis).atZone(zone)
    var candidate = now.withHour(hour).withMinute(minute).withSecond(0).withNano(0)
    if (!candidate.isAfter(now)) candidate = candidate.plusDays(1)
    return candidate.toInstant().toEpochMilli()
}

fun nextEnabledAlarmAt(alarms: List<Alarm>, nowMillis: Long, zone: ZoneId): Long? =
    alarms.filter { it.enabled }
        .minOfOrNull { nextAlarmTrigger(it.hour, it.minute, nowMillis, zone) }
