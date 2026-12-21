package com.suite.calendar

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [CalendarEvent::class], version = 1, exportSchema = false)
abstract class CalendarDatabase : RoomDatabase() {
    abstract fun eventDao(): EventDao

    companion object {
        fun create(context: Context): CalendarDatabase {
            return Room.databaseBuilder(context, CalendarDatabase::class.java, "calendar.db").build()
        }
    }
}
