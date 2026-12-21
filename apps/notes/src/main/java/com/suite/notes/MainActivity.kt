package com.suite.notes

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.suite.design.SuiteTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val noteDao = NotesDatabase.create(applicationContext).noteDao()
        setContent {
            SuiteTheme {
                HomeScreen(noteDao)
            }
        }
    }
}
