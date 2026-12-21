package com.suite.clock

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import java.time.ZoneId

object AlarmScheduler {
    fun schedule(context: Context, alarm: Alarm) {
        if (!alarm.enabled) {
            cancel(context, alarm)
            return
        }
        val manager = context.getSystemService(AlarmManager::class.java)
        if (!manager.canScheduleExactAlarms()) return
        val triggerAt = nextAlarmTrigger(
            hour = alarm.hour,
            minute = alarm.minute,
            nowMillis = System.currentTimeMillis(),
            zone = ZoneId.systemDefault(),
        )
        val show = PendingIntent.getActivity(
            context,
            alarm.id.toInt(),
            Intent(context, AlarmActivity::class.java)
                .putExtra(EXTRA_ALARM_ID, alarm.id)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        manager.setAlarmClock(
            AlarmManager.AlarmClockInfo(triggerAt, show),
            pendingIntent(context, alarm.id),
        )
    }

    fun cancel(context: Context, alarm: Alarm) {
        context.getSystemService(AlarmManager::class.java)
            .cancel(pendingIntent(context, alarm.id))
    }

    private fun pendingIntent(context: Context, alarmId: Long): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).putExtra(EXTRA_ALARM_ID, alarmId)
        return PendingIntent.getBroadcast(
            context,
            alarmId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    const val EXTRA_ALARM_ID = "alarm_id"
}
