package com.suite.calendar

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface EventDao {
    @Query("SELECT * FROM events ORDER BY dateIso, minutesFromMidnight IS NULL DESC, minutesFromMidnight, id")
    fun observeAll(): Flow<List<CalendarEvent>>

    @Upsert
    suspend fun upsert(event: CalendarEvent): Long

    @Delete
    suspend fun delete(event: CalendarEvent)
}
