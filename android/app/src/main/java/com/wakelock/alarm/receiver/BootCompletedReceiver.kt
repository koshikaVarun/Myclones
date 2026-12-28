package com.wakelock.alarm.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.wakelock.alarm.data.AlarmRepository
import com.wakelock.alarm.scheduler.AlarmScheduler

class BootCompletedReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val relevantActions = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_LOCKED_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED
        )
        if (action in relevantActions) {
            val repository = AlarmRepository.getInstance(context)
            AlarmScheduler(context).rescheduleAllEnabled(repository)
        }
    }
}
