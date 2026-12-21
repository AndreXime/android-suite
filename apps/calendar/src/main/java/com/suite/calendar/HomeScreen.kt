package com.suite.calendar

import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun HomeScreen(holidayCache: HolidayCache, eventDao: EventDao) {
    var today by remember { mutableStateOf(LocalDate.now()) }
    val anchorYear = rememberSaveable { today.year }
    val anchorMonth = rememberSaveable { today.monthValue }
    var year by rememberSaveable { mutableIntStateOf(today.year) }
    var month by rememberSaveable { mutableIntStateOf(today.monthValue) }
    var holidaysByYear by remember { mutableStateOf(mapOf<Int, List<Holiday>>()) }
    var failedYears by remember { mutableStateOf(setOf<Int>()) }
    var selectedHolidayName by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedIso by rememberSaveable { mutableStateOf(today.toString()) }
    var adding by rememberSaveable { mutableStateOf(false) }
    val events by eventDao.observeAll().collectAsStateWithLifecycle(initialValue = emptyList())
    val scope = rememberCoroutineScope()
    val selectedDate = LocalDate.parse(selectedIso)
    val pagerState = rememberPagerState(
        initialPage = pageForMonth(year, month, anchorYear, anchorMonth),
        pageCount = { MonthPagerCount },
    )
    val latestYear by rememberUpdatedState(year)
    val latestMonth by rememberUpdatedState(month)

    fun selectDay(date: LocalDate) {
        year = date.year
        month = date.monthValue
        selectedIso = date.toString()
        val names = holidaysByYear[date.year].orEmpty()
            .filter { it.date == date.toString() }
            .map { it.name }
        selectedHolidayName = names.takeIf { it.isNotEmpty() }?.joinToString(" · ")
    }

    LaunchedEffect(Unit) {
        while (true) {
            today = LocalDate.now()
            delay(60_000)
        }
    }

    LaunchedEffect(year, month, anchorYear, anchorMonth) {
        val target = pageForMonth(year, month, anchorYear, anchorMonth)
        if (pagerState.currentPage != target) {
            pagerState.scrollToPage(target)
        }
    }

    LaunchedEffect(pagerState, anchorYear, anchorMonth) {
        snapshotFlow { pagerState.currentPage }.collect { page ->
            val shown = monthForPage(page, anchorYear, anchorMonth)
            if (shown.first != latestYear || shown.second != latestMonth) {
                year = shown.first
                month = shown.second
            }
        }
    }

    LaunchedEffect(year) {
        for (targetYear in listOf(year - 1, year, year + 1)) {
            if (targetYear in holidaysByYear) continue
            val loaded = runCatching {
                withContext(Dispatchers.IO) { loadHolidays(targetYear, holidayCache) }
            }
            loaded.onSuccess { holidays ->
                holidaysByYear = holidaysByYear + (targetYear to holidays)
                failedYears = failedYears - targetYear
            }.onFailure {
                holidaysByYear = holidaysByYear + (targetYear to fixedHolidays(targetYear))
                failedYears = failedYears + targetYear
            }
        }
    }

    CalendarScreen(
        year = year,
        month = month,
        today = today,
        selectedDate = selectedDate,
        anchorYear = anchorYear,
        anchorMonth = anchorMonth,
        pagerState = pagerState,
        holidaysByYear = holidaysByYear,
        holidaysFailed = year in failedYears,
        selectedHolidayName = selectedHolidayName,
        events = events,
        adding = adding,
        onSelectDay = { selectDay(it) },
        onAdd = { adding = true },
        onDismissAdd = { adding = false },
        onSaveEvent = { title, minutes ->
            scope.launch {
                eventDao.upsert(
                    CalendarEvent(
                        title = title,
                        dateIso = selectedIso,
                        minutesFromMidnight = minutes,
                    ),
                )
                adding = false
            }
        },
        onDeleteEvent = { event ->
            scope.launch { eventDao.delete(event) }
        },
    )
}
