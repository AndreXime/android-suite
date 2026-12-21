package com.suite.calendar

import java.time.LocalDate
import java.time.YearMonth

data class MonthCell(
    val date: LocalDate,
    val inCurrentMonth: Boolean,
)

fun monthGrid(year: Int, month: Int): List<MonthCell> {
    val yearMonth = YearMonth.of(year, month)
    val first = yearMonth.atDay(1)
    val shift = first.dayOfWeek.value % 7
    val start = first.minusDays(shift.toLong())
    return (0 until 42).map { offset ->
        val date = start.plusDays(offset.toLong())
        MonthCell(date = date, inCurrentMonth = date.monthValue == month && date.year == year)
    }
}

fun previousMonth(year: Int, month: Int): Pair<Int, Int> {
    val previous = YearMonth.of(year, month).minusMonths(1)
    return previous.year to previous.monthValue
}

fun nextMonth(year: Int, month: Int): Pair<Int, Int> {
    val next = YearMonth.of(year, month).plusMonths(1)
    return next.year to next.monthValue
}

const val MonthPagerCenter = 1200
const val MonthPagerCount = 2400

fun monthForPage(page: Int, anchorYear: Int, anchorMonth: Int): Pair<Int, Int> {
    val shifted = YearMonth.of(anchorYear, anchorMonth).plusMonths((page - MonthPagerCenter).toLong())
    return shifted.year to shifted.monthValue
}

fun pageForMonth(year: Int, month: Int, anchorYear: Int, anchorMonth: Int): Int {
    val anchor = YearMonth.of(anchorYear, anchorMonth)
    val target = YearMonth.of(year, month)
    return MonthPagerCenter + ((target.year - anchor.year) * 12 + (target.monthValue - anchor.monthValue))
}
