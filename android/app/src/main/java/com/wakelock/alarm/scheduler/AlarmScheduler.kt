package com.wakelock.alarm.scheduler

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.wakelock.alarm.data.Alarm
import com.wakelock.alarm.data.AlarmRepository
import com.wakelock.alarm.receiver.AlarmReceiver
import com.wakelock.alarm.receiver.WakeUpCheckReceiver
import com.wakelock.alarm.ui.MainActivity

class AlarmScheduler(private val context: Context) {

    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun canScheduleExactAlarms(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun scheduleAlarm(alarm: Alarm): Long? {
        if (!alarm.enabled) {
            cancelAlarm(alarm.id)
            return null
        }
        val triggerAtMillis = alarm.nextTriggerTimeMillis()
        scheduleExactAt(alarm.id, triggerAtMillis, isTest = false)
        return triggerAtMillis
    }

    fun scheduleSnooze(alarm: Alarm): Long {
        val triggerAtMillis = System.currentTimeMillis() + alarm.snoozeDurationMinutes * 60_000L
        scheduleExactAt(alarm.id, triggerAtMillis, isTest = false)
        return triggerAtMillis
    }

    fun scheduleTestAlarm(alarmId: String, delaySeconds: Int = 5): Long {
        val triggerAtMillis = System.currentTimeMillis() + delaySeconds * 1_000L
        scheduleExactAt(alarmId, triggerAtMillis, isTest = true)
        return triggerAtMillis
    }

    private fun scheduleExactAt(alarmId: String, triggerAtMillis: Long, isTest: Boolean) {
        val receiverIntent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_TRIGGER_ALARM
            putExtra(EXTRA_ALARM_ID, alarmId)
            putExtra(EXTRA_IS_TEST, isTest)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCodeFor(alarmId, isTest),
            receiverIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val showIntent = PendingIntent.getActivity(
            context,
            requestCodeFor(alarmId, isTest) + 10_000,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_ALARM_ID, alarmId)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val alarmClockInfo = AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent)
        try {
            alarmManager.setAlarmClock(alarmClockInfo, pendingIntent)
        } catch (_: SecurityException) {
            // Fallback if exact alarm permission was revoked by the user
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }
    }

    fun cancelAlarm(alarmId: String) {
        val receiverIntent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_TRIGGER_ALARM
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCodeFor(alarmId, false),
            receiverIntent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    fun rescheduleAllEnabled(repository: AlarmRepository) {
        repository.getAllAlarms().forEach { alarm ->
            if (alarm.enabled) {
                scheduleAlarm(alarm)
            } else {
                cancelAlarm(alarm.id)
            }
        }
    }

    fun scheduleWakeUpCheck(alarm: Alarm) {
        if (!alarm.wakeUpCheckEnabled) return
        val triggerAtMillis = System.currentTimeMillis() + alarm.wakeUpCheckDelayMinutes * 60_000L
        val intent = Intent(context, WakeUpCheckReceiver::class.java).apply {
            action = WakeUpCheckReceiver.ACTION_SHOW_CHECK
            putExtra(EXTRA_ALARM_ID, alarm.id)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCodeFor(alarm.id, false) + 20_000,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val info = AlarmManager.AlarmClockInfo(triggerAtMillis, pendingIntent)
        try {
            alarmManager.setAlarmClock(info, pendingIntent)
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        }
    }

    fun scheduleWakeUpRetrigger(alarmId: String, timeoutSeconds: Int = 60) {
        val triggerAtMillis = System.currentTimeMillis() + timeoutSeconds * 1_000L
        val intent = Intent(context, WakeUpCheckReceiver::class.java).apply {
            action = WakeUpCheckReceiver.ACTION_RETRIGGER_ALARM
            putExtra(EXTRA_ALARM_ID, alarmId)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCodeFor(alarmId, false) + 30_000,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        try {
            alarmManager.setAlarmClock(AlarmManager.AlarmClockInfo(triggerAtMillis, pendingIntent), pendingIntent)
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        }
    }

    fun cancelWakeUpRetrigger(alarmId: String) {
        val intent = Intent(context, WakeUpCheckReceiver::class.java).apply {
            action = WakeUpCheckReceiver.ACTION_RETRIGGER_ALARM
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCodeFor(alarmId, false) + 30_000,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    private fun requestCodeFor(alarmId: String, isTest: Boolean): Int {
        val base = alarmId.hashCode() and 0x0FFF_FFFF
        return if (isTest) base + 50_000 else base
    }

    companion object {
        const val EXTRA_ALARM_ID = "extra_alarm_id"
        const val EXTRA_IS_RINGING = "extra_is_ringing"
        const val EXTRA_IS_TEST = "extra_is_test"

        fun formatCountdown(nextTriggerMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
            val diffMinutes = ((nextTriggerMillis - nowMillis) / 60_000L).coerceAtLeast(0L)
            val days = diffMinutes / (60 * 24)
            val hours = (diffMinutes % (60 * 24)) / 60
            val minutes = diffMinutes % 60
            return when {
                days > 0 -> "Alarm in ${days}d ${hours}h ${minutes}m"
                hours > 0 -> "Alarm in ${hours}h ${minutes}m"
                diffMinutes > 0 -> "Alarm in ${minutes}m"
                else -> "Alarm in less than 1m"
            }
        }
    }
}
