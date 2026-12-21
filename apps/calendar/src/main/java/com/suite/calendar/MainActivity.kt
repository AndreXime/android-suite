package com.suite.calendar

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.suite.design.SuiteTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val holidayCache = HolidayCache(filesDir)
        val eventDao = CalendarDatabase.create(applicationContext).eventDao()
        setContent {
            SuiteTheme {
                HomeScreen(holidayCache, eventDao)
            }
        }
    }
}
