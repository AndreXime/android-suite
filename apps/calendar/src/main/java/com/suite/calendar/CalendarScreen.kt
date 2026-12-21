package com.suite.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    year: Int,
    month: Int,
    today: LocalDate,
    selectedDate: LocalDate,
    anchorYear: Int,
    anchorMonth: Int,
    pagerState: PagerState,
    holidaysByYear: Map<Int, List<Holiday>>,
    holidaysFailed: Boolean,
    selectedHolidayName: String?,
    events: List<CalendarEvent>,
    adding: Boolean,
    onSelectDay: (LocalDate) -> Unit,
    onAdd: () -> Unit,
    onDismissAdd: () -> Unit,
    onSaveEvent: (title: String, minutesFromMidnight: Int?) -> Unit,
    onDeleteEvent: (CalendarEvent) -> Unit,
) {
    val locale = Locale.forLanguageTag("pt-BR")
    val weekdayLabels = listOf(
        stringResource(R.string.weekday_sunday),
        stringResource(R.string.weekday_monday),
        stringResource(R.string.weekday_tuesday),
        stringResource(R.string.weekday_wednesday),
        stringResource(R.string.weekday_thursday),
        stringResource(R.string.weekday_friday),
        stringResource(R.string.weekday_saturday),
    )
    val monthTitle = YearMonth.of(year, month)
        .format(DateTimeFormatter.ofPattern("LLLL yyyy", locale))
        .replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() }
    val eventDates = remember(events) { events.map { it.dateIso }.toSet() }
    val dayEvents = events.filter { it.dateIso == selectedDate.toString() }
    val selectedLabel = selectedDate.format(DateTimeFormatter.ofPattern("d 'de' MMMM", locale))

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name)) },
                actions = {
                    IconButton(onClick = onAdd) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = stringResource(R.string.add_event),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Text(
                text = monthTitle,
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 16.dp),
            )
            Row(modifier = Modifier.fillMaxWidth()) {
                weekdayLabels.forEach { label ->
                    Text(
                        text = label,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxWidth(),
            ) { page ->
                val shown = monthForPage(page, anchorYear, anchorMonth)
                MonthPage(
                    year = shown.first,
                    month = shown.second,
                    today = today,
                    selectedDate = selectedDate,
                    holidays = holidaysByYear[shown.first].orEmpty(),
                    eventDates = eventDates,
                    onSelectDay = onSelectDay,
                )
            }
            if (holidaysFailed) {
                Text(
                    text = stringResource(R.string.holidays_failed),
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(top = 16.dp),
                )
            }
            Text(
                text = selectedLabel.replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() },
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 20.dp, bottom = 8.dp),
            )
            if (selectedHolidayName != null) {
                Text(
                    text = selectedHolidayName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }
            dayEvents.forEach { event ->
                EventRow(event = event, onDelete = { onDeleteEvent(event) })
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    if (adding) {
        AddEventDialog(
            selectedDate = selectedDate,
            onDismiss = onDismissAdd,
            onSave = onSaveEvent,
        )
    }
}

@Composable
private fun EventRow(
    event: CalendarEvent,
    onDelete: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = event.minutesFromMidnight?.let { formatEventClock(it) } ?: stringResource(R.string.all_day),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(end = 12.dp),
        )
        Text(
            text = event.title,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onDelete) {
            Icon(
                imageVector = Icons.Filled.Delete,
                contentDescription = stringResource(R.string.delete_event),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddEventDialog(
    selectedDate: LocalDate,
    onDismiss: () -> Unit,
    onSave: (title: String, minutesFromMidnight: Int?) -> Unit,
) {
    var title by rememberSaveable { mutableStateOf("") }
    var hasTime by rememberSaveable { mutableStateOf(false) }
    var pickingTime by rememberSaveable { mutableStateOf(false) }
    val timePickerState = rememberTimePickerState(is24Hour = true)
    val locale = Locale.forLanguageTag("pt-BR")
    val dateLabel = selectedDate.format(DateTimeFormatter.ofPattern("d 'de' MMMM", locale))

    if (pickingTime) {
        AlertDialog(
            onDismissRequest = { pickingTime = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        hasTime = true
                        pickingTime = false
                    },
                ) {
                    Text(stringResource(R.string.save))
                }
            },
            dismissButton = {
                TextButton(onClick = { pickingTime = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
            text = { TimePicker(state = timePickerState) },
        )
        return
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.add_event)) },
        text = {
            Column {
                Text(
                    text = dateLabel.replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() },
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(bottom = 12.dp),
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(stringResource(R.string.event_title)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                TextButton(onClick = { pickingTime = true }) {
                    Text(
                        if (hasTime) {
                            formatEventClock(timePickerState.hour * 60 + timePickerState.minute)
                        } else {
                            stringResource(R.string.event_time)
                        },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = title.isNotBlank(),
                onClick = {
                    val minutes = if (hasTime) timePickerState.hour * 60 + timePickerState.minute else null
                    onSave(title.trim(), minutes)
                },
            ) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

@Composable
private fun MonthPage(
    year: Int,
    month: Int,
    today: LocalDate,
    selectedDate: LocalDate,
    holidays: List<Holiday>,
    eventDates: Set<String>,
    onSelectDay: (LocalDate) -> Unit,
) {
    val holidayDates = holidays.groupBy { it.date }
    Column(modifier = Modifier.fillMaxWidth()) {
        monthGrid(year, month).chunked(7).forEach { week ->
            Row(modifier = Modifier.fillMaxWidth()) {
                week.forEach { cell ->
                    val holiday = holidayDates[cell.date.toString()].orEmpty().isNotEmpty()
                    val hasEvent = cell.date.toString() in eventDates
                    val isToday = cell.date == today
                    val isSelected = cell.date == selectedDate
                    val background = when {
                        isSelected -> MaterialTheme.colorScheme.secondaryContainer
                        isToday -> MaterialTheme.colorScheme.primaryContainer
                        else -> MaterialTheme.colorScheme.surface
                    }
                    val foreground = when {
                        isSelected -> MaterialTheme.colorScheme.onSecondaryContainer
                        isToday -> MaterialTheme.colorScheme.onPrimaryContainer
                        else -> MaterialTheme.colorScheme.onSurface
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .padding(2.dp)
                            .clip(MaterialTheme.shapes.medium)
                            .background(background)
                            .clickable { onSelectDay(cell.date) }
                            .alpha(if (cell.inCurrentMonth) 1f else 0.38f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = cell.date.dayOfMonth.toString(),
                            color = foreground,
                        )
                        Box(
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(
                                    if (holiday || hasEvent) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.surface.copy(alpha = 0f)
                                    },
                                ),
                        )
                    }
                }
            }
        }
    }
}
