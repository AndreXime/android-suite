package com.suite.calendar

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class Holiday(
    val date: String,
    val name: String,
    val type: String = "national",
)

private val holidayJson = Json { ignoreUnknownKeys = true }

fun parseHolidays(json: String): List<Holiday> {
    return holidayJson.decodeFromString(json)
}
