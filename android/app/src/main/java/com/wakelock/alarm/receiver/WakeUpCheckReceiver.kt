package com.wakelock.alarm.receiver

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.wakelock.alarm.AlarmApp
import com.wakelock.alarm.R
import com.wakelock.alarm.data.AlarmRepository
import com.wakelock.alarm.scheduler.AlarmScheduler
import com.wakelock.alarm.service.AlarmService

class WakeUpCheckReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val alarmId = intent.getStringExtra(AlarmScheduler.EXTRA_ALARM_ID) ?: return
        val repository = AlarmRepository.getInstance(context)
        val scheduler = AlarmScheduler(context)
        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        when (intent.action) {
            ACTION_SHOW_CHECK -> {
                val confirmIntent = Intent(context, WakeUpCheckReceiver::class.java).apply {
                    action = ACTION_CONFIRM_AWAKE
                    putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
                }
                val confirmPending = PendingIntent.getBroadcast(
                    context,
                    7001,
                    confirmIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                val notification = NotificationCompat.Builder(context, AlarmApp.CHANNEL_WAKEUP_ID)
                    .setSmallIcon(R.drawable.ic_alarm_notification)
                    .setContentTitle("Are you awake?")
                    .setContentText("Tap \"I'm Awake\" within 60 seconds or the alarm will ring again.")
                    .setPriority(NotificationCompat.PRIORITY_MAX)
                    .setCategory(NotificationCompat.CATEGORY_ALARM)
                    .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                    .setOngoing(true)
                    .setTimeoutAfter(60_000L)
                    .addAction(0, "I'm Awake", confirmPending)
                    .setContentIntent(confirmPending)
                    .build()

                notificationManager.notify(WAKEUP_NOTIFICATION_ID, notification)
                scheduler.scheduleWakeUpRetrigger(alarmId, timeoutSeconds = 60)
            }

            ACTION_CONFIRM_AWAKE -> {
                scheduler.cancelWakeUpRetrigger(alarmId)
                repository.setPendingWakeUpCheck(null)
                notificationManager.cancel(WAKEUP_NOTIFICATION_ID)
            }

            ACTION_RETRIGGER_ALARM -> {
                notificationManager.cancel(WAKEUP_NOTIFICATION_ID)
                val serviceIntent = Intent(context, AlarmService::class.java).apply {
                    action = AlarmService.ACTION_START_ALARM
                    putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
                    putExtra(AlarmScheduler.EXTRA_IS_TEST, false)
                }
                ContextCompat.startForegroundService(context, serviceIntent)
            }
        }
    }

    companion object {
        const val ACTION_SHOW_CHECK = "com.wakelock.alarm.ACTION_SHOW_WAKEUP_CHECK"
        const val ACTION_CONFIRM_AWAKE = "com.wakelock.alarm.ACTION_CONFIRM_AWAKE"
        const val ACTION_RETRIGGER_ALARM = "com.wakelock.alarm.ACTION_RETRIGGER_ALARM"
        private const val WAKEUP_NOTIFICATION_ID = 4209
    }
}
