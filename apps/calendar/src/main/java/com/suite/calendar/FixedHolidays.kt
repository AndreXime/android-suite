package com.suite.calendar

private data class FixedHoliday(
    val monthDay: String,
    val name: String,
    val type: String,
)

private val fixedHolidayDefinitions = listOf(
    FixedHoliday("03-08", "Dia Internacional da Mulher", "commemorative"),
    FixedHoliday("04-19", "Dia dos Povos Indígenas", "commemorative"),
    FixedHoliday("04-22", "Descobrimento do Brasil", "commemorative"),
    FixedHoliday("06-12", "Dia dos Namorados", "commemorative"),
    FixedHoliday("10-12", "Dia das Crianças", "commemorative"),
    FixedHoliday("10-15", "Dia do Professor", "commemorative"),
    FixedHoliday("10-28", "Dia do Servidor Público", "optional"),
    FixedHoliday("11-19", "Dia da Bandeira", "commemorative"),
    FixedHoliday("12-24", "Véspera de Natal", "optional"),
    FixedHoliday("12-31", "Véspera de Ano-Novo", "optional"),
)

fun fixedHolidays(year: Int): List<Holiday> {
    return fixedHolidayDefinitions.map { definition ->
        Holiday(
            date = "$year-${definition.monthDay}",
            name = definition.name,
            type = definition.type,
        )
    }
}

fun mergeHolidays(apiHolidays: List<Holiday>, extraHolidays: List<Holiday>): List<Holiday> {
    val seen = apiHolidays.map { it.date to it.name }.toMutableSet()
    val merged = apiHolidays.toMutableList()
    extraHolidays.forEach { holiday ->
        val key = holiday.date to holiday.name
        if (seen.add(key)) merged.add(holiday)
    }
    return merged.sortedBy { it.date }
}
