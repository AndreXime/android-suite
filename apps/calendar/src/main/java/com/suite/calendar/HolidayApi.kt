package com.suite.calendar

import java.net.HttpURLConnection
import java.net.URL

fun fetchHolidaysJson(year: Int): String {
    val connection = URL("https://brasilapi.com.br/api/feriados/v1/$year").openConnection() as HttpURLConnection
    connection.connectTimeout = 10_000
    connection.readTimeout = 10_000
    connection.requestMethod = "GET"
    return try {
        if (connection.responseCode != 200) error("HTTP ${connection.responseCode}")
        connection.inputStream.bufferedReader().use { it.readText() }
    } finally {
        connection.disconnect()
    }
}

fun loadHolidays(year: Int, cache: HolidayCache): List<Holiday> {
    val json = cache.read(year) ?: fetchHolidaysJson(year).also { cache.write(year, it) }
    return mergeHolidays(parseHolidays(json), fixedHolidays(year))
}
