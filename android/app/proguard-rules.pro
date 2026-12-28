# Keep WakeLock Alarm manifest entry points
-keep class com.wakelock.alarm.AlarmApp { *; }
-keep class com.wakelock.alarm.ui.MainActivity { *; }
-keep class com.wakelock.alarm.receiver.** { *; }
-keep class com.wakelock.alarm.service.** { *; }
