package com.suite.clock

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val alarmId = intent.getLongExtra(AlarmScheduler.EXTRA_ALARM_ID, -1L)
        if (alarmId < 0) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            val database = ClockDatabase.create(context.applicationContext)
            try {
                val alarm = database.alarmDao().findById(alarmId) ?: return@launch
                if (!alarm.enabled) return@launch
                ClockNotifications.showAlarm(context, alarm)
                AlarmScheduler.schedule(context, alarm)
            } finally {
                database.close()
                pending.finish()
            }
        }
    }
}
