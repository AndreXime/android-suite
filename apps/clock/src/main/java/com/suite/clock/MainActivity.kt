package com.suite.clock

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.lifecycleScope
import com.suite.design.SuiteTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        ClockNotifications.ensureChannels(this)
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        }
        val alarmDao = ClockDatabase.create(applicationContext).alarmDao()
        lifecycleScope.launch(Dispatchers.IO) {
            alarmDao.getAll()
                .filter { it.enabled }
                .forEach { AlarmScheduler.schedule(this@MainActivity, it) }
        }
        setContent {
            SuiteTheme {
                HomeScreen(alarmDao)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        val dao = ClockDatabase.create(applicationContext).alarmDao()
        lifecycleScope.launch(Dispatchers.IO) {
            dao.getAll().filter { it.enabled }.forEach { AlarmScheduler.schedule(this@MainActivity, it) }
        }
    }
}
