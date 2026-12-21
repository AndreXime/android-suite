package com.suite.calendar

import java.io.File

class HolidayCache(private val directory: File) {
    fun read(year: Int): String? {
        val file = File(directory, "holidays-$year.json")
        if (!file.exists()) return null
        val age = System.currentTimeMillis() - file.lastModified()
        if (age > SEVEN_DAYS_MS) return null
        return file.readText()
    }

    fun write(year: Int, json: String) {
        File(directory, "holidays-$year.json").writeText(json)
    }

    companion object {
        private const val SEVEN_DAYS_MS = 7L * 24 * 60 * 60 * 1000
    }
}
