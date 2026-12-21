package com.suite.calendar

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "events")
data class CalendarEvent(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val dateIso: String,
    val minutesFromMidnight: Int?,
)

fun formatEventClock(minutesFromMidnight: Int): String {
    val hours = minutesFromMidnight / 60
    val minutes = minutesFromMidnight % 60
    return "%02d:%02d".format(hours, minutes)
}
