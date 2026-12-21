package com.suite.clock

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [Alarm::class], version = 1, exportSchema = false)
abstract class ClockDatabase : RoomDatabase() {
    abstract fun alarmDao(): AlarmDao

    companion object {
        fun create(context: Context): ClockDatabase {
            return Room.databaseBuilder(context, ClockDatabase::class.java, "clock.db").build()
        }
    }
}
