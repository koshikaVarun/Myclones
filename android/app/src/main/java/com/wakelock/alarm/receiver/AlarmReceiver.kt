package com.wakelock.alarm.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import androidx.core.content.ContextCompat
import com.wakelock.alarm.scheduler.AlarmScheduler
import com.wakelock.alarm.service.AlarmService

class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val wakeLock = powerManager.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "WakeLockAlarm::ReceiverHandoffLock"
        ).apply {
            acquire(30_000L)
        }

        try {
            val serviceIntent = Intent(context, AlarmService::class.java).apply {
                action = AlarmService.ACTION_START_ALARM
                putExtra(
                    AlarmScheduler.EXTRA_ALARM_ID,
                    intent.getStringExtra(AlarmScheduler.EXTRA_ALARM_ID)
                )
                putExtra(
                    AlarmScheduler.EXTRA_IS_TEST,
                    intent.getBooleanExtra(AlarmScheduler.EXTRA_IS_TEST, false)
                )
            }
            ContextCompat.startForegroundService(context, serviceIntent)
        } finally {
            if (wakeLock.isHeld) {
                wakeLock.release()
            }
        }
    }

    companion object {
        const val ACTION_TRIGGER_ALARM = "com.wakelock.alarm.ACTION_TRIGGER_ALARM"
    }
}
