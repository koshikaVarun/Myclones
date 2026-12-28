package com.wakelock.alarm.service

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import com.wakelock.alarm.AlarmApp
import com.wakelock.alarm.R
import com.wakelock.alarm.audio.ToneGeneratorEngine
import com.wakelock.alarm.data.Alarm
import com.wakelock.alarm.data.AlarmRepository
import com.wakelock.alarm.data.SoundType
import com.wakelock.alarm.scheduler.AlarmScheduler
import com.wakelock.alarm.ui.MainActivity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ActiveAlarmState(
    val alarm: Alarm? = null,
    val snoozesUsed: Int = 0,
    val isTest: Boolean = false
)

class AlarmService : Service() {

    private var mediaPlayer: MediaPlayer? = null
    private val toneEngine = ToneGeneratorEngine()
    private var vibrator: Vibrator? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private var volumeRampRunnable: Runnable? = null
    private var currentAlarmId: String? = null
    private var currentIsTest: Boolean = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action ?: ACTION_START_ALARM
        val repository = AlarmRepository.getInstance(this)

        when (action) {
            ACTION_COMPLETE_MISSION -> {
                val id = currentAlarmId
                if (id != null) {
                    val alarm = repository.getAlarmById(id)
                    repository.clearSnoozeCount(id)
                    if (alarm != null) {
                        val scheduler = AlarmScheduler(this)
                        if (!currentIsTest) {
                            if (alarm.isRepeating) {
                                scheduler.scheduleAlarm(alarm)
                            } else {
                                repository.setAlarmEnabled(alarm.id, false)
                            }
                            if (alarm.wakeUpCheckEnabled) {
                                repository.setPendingWakeUpCheck(alarm.id)
                                scheduler.scheduleWakeUpCheck(alarm)
                            }
                        }
                    }
                }
                stopAlarmAndSelf()
                return START_NOT_STICKY
            }

            ACTION_SNOOZE_ALARM -> {
                val id = currentAlarmId
                if (id != null) {
                    val alarm = repository.getAlarmById(id)
                    if (alarm != null && alarm.snoozeEnabled) {
                        val used = repository.getSnoozeUsed(id)
                        if (used < alarm.maxSnoozeCount) {
                            repository.incrementSnoozeUsed(id)
                            AlarmScheduler(this).scheduleSnooze(alarm)
                            stopAlarmAndSelf()
                            return START_NOT_STICKY
                        }
                    }
                }
                return START_STICKY
            }

            else -> {
                val alarmId = intent?.getStringExtra(AlarmScheduler.EXTRA_ALARM_ID)
                val isTest = intent?.getBooleanExtra(AlarmScheduler.EXTRA_IS_TEST, false) ?: false
                val alarm = alarmId?.let { repository.getAlarmById(it) }
                    ?: Alarm(id = alarmId ?: "emergency-alarm", label = "Alarm")

                currentAlarmId = alarm.id
                currentIsTest = isTest
                val snoozesUsed = repository.getSnoozeUsed(alarm.id)

                acquireServiceWakeLock()
                startForeground(NOTIFICATION_ID, buildNotification(alarm))

                _activeState.value = ActiveAlarmState(
                    alarm = alarm,
                    snoozesUsed = snoozesUsed,
                    isTest = isTest
                )

                startAudio(alarm)
                if (alarm.vibrate) startVibration()

                // Launch full-screen activity directly in addition to FullScreenIntent
                val uiIntent = Intent(this, MainActivity::class.java).apply {
                    addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_SINGLE_TOP or
                            Intent.FLAG_ACTIVITY_CLEAR_TOP
                    )
                    putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarm.id)
                    putExtra(AlarmScheduler.EXTRA_IS_RINGING, true)
                    putExtra(AlarmScheduler.EXTRA_IS_TEST, isTest)
                }
                startActivity(uiIntent)

                return START_STICKY
            }
        }
    }

    private fun buildNotification(alarm: Alarm): Notification {
        val fullScreenIntent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarm.id)
            putExtra(AlarmScheduler.EXTRA_IS_RINGING, true)
            putExtra(AlarmScheduler.EXTRA_IS_TEST, currentIsTest)
        }
        val fullScreenPendingIntent = PendingIntent.getActivity(
            this,
            9001,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val (timeStr, periodStr) = alarm.formatTime()
        val timeDisplay = if (periodStr.isEmpty()) timeStr else "$timeStr $periodStr"

        return NotificationCompat.Builder(this, AlarmApp.CHANNEL_ALARM_ID)
            .setSmallIcon(R.drawable.ic_alarm_notification)
            .setContentTitle(alarm.label.ifBlank { "Alarm" })
            .setContentText("$timeDisplay · Complete mission to dismiss")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .setContentIntent(fullScreenPendingIntent)
            .build()
    }

    private fun startAudio(alarm: Alarm) {
        stopAudio()

        val audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM)
        val targetStreamVol = ((alarm.volumePercent / 100f) * maxVol).toInt().coerceAtLeast(1)
        try {
            audioManager.setStreamVolume(AudioManager.STREAM_ALARM, targetStreamVol, 0)
        } catch (_: SecurityException) {
            // Leave volume as-is if restricted by Do Not Disturb policy
        }

        val targetPlayerVolume = (alarm.volumePercent / 100f).coerceIn(0.15f, 1f)

        if (alarm.soundType == SoundType.SYNTH_SIREN ||
            alarm.soundType == SoundType.SYNTH_PULSE ||
            alarm.soundType == SoundType.SYNTH_CHIME
        ) {
            toneEngine.start(alarm.soundType, targetPlayerVolume, alarm.gradualVolumeSeconds)
            return
        }

        val uri: Uri? = when (alarm.soundType) {
            SoundType.CUSTOM_URI -> alarm.customSoundUri?.let { Uri.parse(it) }
            else -> RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        }

        if (uri == null) {
            toneEngine.start(SoundType.SYNTH_SIREN, targetPlayerVolume, alarm.gradualVolumeSeconds)
            return
        }

        try {
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setDataSource(this@AlarmService, uri)
                isLooping = true
                prepare()
            }

            val startVol = if (alarm.gradualVolumeSeconds > 0) 0.1f else targetPlayerVolume
            player.setVolume(startVol, startVol)
            player.start()
            mediaPlayer = player

            if (alarm.gradualVolumeSeconds > 0) {
                startGradualVolumeRamp(player, startVol, targetPlayerVolume, alarm.gradualVolumeSeconds)
            }
        } catch (_: Exception) {
            // Guarantee loud audio even if the custom URI was removed or unavailable
            toneEngine.start(SoundType.SYNTH_SIREN, targetPlayerVolume, alarm.gradualVolumeSeconds)
        }
    }

    private fun startGradualVolumeRamp(
        player: MediaPlayer,
        startVol: Float,
        targetVol: Float,
        durationSeconds: Int
    ) {
        val steps = (durationSeconds * 2).coerceAtLeast(1)
        var step = 0
        val runnable = object : Runnable {
            override fun run() {
                if (mediaPlayer !== player || step >= steps) return
                step++
                val progress = step.toFloat() / steps.toFloat()
                val vol = startVol + (targetVol - startVol) * progress
                try {
                    player.setVolume(vol, vol)
                } catch (_: IllegalStateException) {
                    return
                }
                mainHandler.postDelayed(this, 500L)
            }
        }
        volumeRampRunnable = runnable
        mainHandler.postDelayed(runnable, 500L)
    }

    private fun startVibration() {
        val pattern = longArrayOf(0, 650, 350, 650, 500)
        vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vm.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
        vibrator?.vibrate(VibrationEffect.createWaveform(pattern, 0))
    }

    private fun stopAudio() {
        volumeRampRunnable?.let { mainHandler.removeCallbacks(it) }
        volumeRampRunnable = null
        toneEngine.stop()
        mediaPlayer?.run {
            try {
                if (isPlaying) stop()
            } catch (_: Exception) {
            } finally {
                release()
            }
        }
        mediaPlayer = null
    }

    private fun stopVibration() {
        vibrator?.cancel()
        vibrator = null
    }

    private fun acquireServiceWakeLock() {
        if (wakeLock?.isHeld == true) return
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = pm.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "WakeLockAlarm::AlarmServiceLock"
        ).apply {
            acquire(15 * 60_000L) // 15-minute safety ceiling
        }
    }

    private fun releaseServiceWakeLock() {
        wakeLock?.let {
            if (it.isHeld) it.release()
        }
        wakeLock = null
    }

    private fun stopAlarmAndSelf() {
        stopAudio()
        stopVibration()
        releaseServiceWakeLock()
        _activeState.value = ActiveAlarmState()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        stopAudio()
        stopVibration()
        releaseServiceWakeLock()
        _activeState.value = ActiveAlarmState()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START_ALARM = "com.wakelock.alarm.ACTION_START_ALARM"
        const val ACTION_COMPLETE_MISSION = "com.wakelock.alarm.ACTION_COMPLETE_MISSION"
        const val ACTION_SNOOZE_ALARM = "com.wakelock.alarm.ACTION_SNOOZE_ALARM"
        private const val NOTIFICATION_ID = 4201

        private val _activeState = MutableStateFlow(ActiveAlarmState())
        val activeState: StateFlow<ActiveAlarmState> = _activeState.asStateFlow()

        fun completeMission(context: Context) {
            context.startService(
                Intent(context, AlarmService::class.java).apply {
                    action = ACTION_COMPLETE_MISSION
                }
            )
        }

        fun snooze(context: Context) {
            context.startService(
                Intent(context, AlarmService::class.java).apply {
                    action = ACTION_SNOOZE_ALARM
                }
            )
        }
    }
}
