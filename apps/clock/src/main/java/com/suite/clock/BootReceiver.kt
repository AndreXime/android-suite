package com.suite.clock

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action.orEmpty()
        val boot = action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_LOCKED_BOOT_COMPLETED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED ||
            action == "android.intent.action.QUICKBOOT_POWERON" ||
            action == "com.htc.intent.action.QUICKBOOT_POWERON"
        if (!boot) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            val database = ClockDatabase.create(context.applicationContext)
            try {
                database.alarmDao().getAll()
                    .filter { it.enabled }
                    .forEach { AlarmScheduler.schedule(context, it) }
            } finally {
                database.close()
                pending.finish()
            }
        }
    }
}
