package com.wakelock.alarm.ui

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.wakelock.alarm.data.Alarm
import com.wakelock.alarm.data.AlarmRepository
import com.wakelock.alarm.data.MissionType
import com.wakelock.alarm.scheduler.AlarmScheduler
import com.wakelock.alarm.service.AlarmService
import com.wakelock.alarm.ui.screens.AlarmEditorScreen
import com.wakelock.alarm.ui.screens.HomeScreen
import com.wakelock.alarm.ui.screens.MissionScreen
import com.wakelock.alarm.ui.screens.PermissionsScreen
import com.wakelock.alarm.ui.screens.RingingScreen
import com.wakelock.alarm.ui.theme.WakeLockAlarmTheme

private sealed interface AppRoute {
    data object Home : AppRoute
    data class Editor(val alarmId: String?) : AppRoute
    data object Permissions : AppRoute
    data class Ringing(val alarm: Alarm, val snoozesUsed: Int, val isTest: Boolean) : AppRoute
    data class Mission(val alarm: Alarm, val isTest: Boolean) : AppRoute
}

class MainActivity : ComponentActivity() {

    private val isRingingIntentState = mutableStateOf(false)
    private lateinit var repository: AlarmRepository
    private lateinit var scheduler: AlarmScheduler

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        repository = AlarmRepository.getInstance(this)
        scheduler = AlarmScheduler(this)
        handleLaunchIntent(intent)

        setContent {
            WakeLockAlarmTheme {
                val alarms by repository.alarms.collectAsState()
                val activeAlarmState by AlarmService.activeState.collectAsState()
                val launchRinging by isRingingIntentState
                var route by remember { mutableStateOf<AppRoute>(AppRoute.Home) }

                LaunchedEffect(activeAlarmState.alarm, launchRinging) {
                    val active = activeAlarmState.alarm
                    if (active != null && (launchRinging || route !is AppRoute.Mission)) {
                        applyLockScreenFlags(enabled = true)
                        if (route !is AppRoute.Mission) {
                            route = AppRoute.Ringing(
                                alarm = active,
                                snoozesUsed = activeAlarmState.snoozesUsed,
                                isTest = activeAlarmState.isTest
                            )
                        }
                    } else if (active == null && (route is AppRoute.Ringing || route is AppRoute.Mission)) {
                        applyLockScreenFlags(enabled = false)
                        isRingingIntentState.value = false
                        route = AppRoute.Home
                    }
                }

                when (val current = route) {
                    is AppRoute.Home -> HomeScreen(
                        alarms = alarms,
                        onToggleAlarm = { alarm, enabled ->
                            val updated = repository.setAlarmEnabled(alarm.id, enabled)
                            if (updated != null) {
                                if (enabled) scheduler.scheduleAlarm(updated)
                                else scheduler.cancelAlarm(updated.id)
                            }
                        },
                        onEditAlarm = { alarm -> route = AppRoute.Editor(alarm.id) },
                        onCreateAlarm = { route = AppRoute.Editor(null) },
                        onDeleteAlarm = { alarm ->
                            scheduler.cancelAlarm(alarm.id)
                            repository.deleteAlarm(alarm.id)
                        },
                        onOpenPermissions = { route = AppRoute.Permissions },
                        onTestAlarm = {
                            val target = alarms.firstOrNull() ?: Alarm.defaultAlarms().first().also {
                                repository.upsertAlarm(it)
                            }
                            scheduler.scheduleTestAlarm(target.id, delaySeconds = 5)
                            Toast.makeText(
                                this,
                                "Test alarm scheduled in 5 seconds",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    )

                    is AppRoute.Editor -> {
                        val existing = current.alarmId?.let { repository.getAlarmById(it) }
                        AlarmEditorScreen(
                            initialAlarm = existing ?: Alarm(),
                            isNew = existing == null,
                            onSave = { saved ->
                                repository.upsertAlarm(saved)
                                if (saved.enabled) {
                                    scheduler.scheduleAlarm(saved)
                                } else {
                                    scheduler.cancelAlarm(saved.id)
                                }
                                route = AppRoute.Home
                            },
                            onDelete = existing?.let { toDelete ->
                                {
                                    scheduler.cancelAlarm(toDelete.id)
                                    repository.deleteAlarm(toDelete.id)
                                    route = AppRoute.Home
                                }
                            },
                            onBack = { route = AppRoute.Home }
                        )
                    }

                    is AppRoute.Permissions -> PermissionsScreen(
                        onBack = { route = AppRoute.Home }
                    )

                    is AppRoute.Ringing -> RingingScreen(
                        alarm = current.alarm,
                        snoozesRemaining = (current.alarm.maxSnoozeCount - current.snoozesUsed).coerceAtLeast(0),
                        isTest = current.isTest,
                        onSnooze = {
                            AlarmService.snooze(this)
                            applyLockScreenFlags(enabled = false)
                            isRingingIntentState.value = false
                            route = AppRoute.Home
                        },
                        onStartMissionOrDismiss = {
                            if (current.alarm.missionType == MissionType.NONE) {
                                AlarmService.completeMission(this)
                                applyLockScreenFlags(enabled = false)
                                isRingingIntentState.value = false
                                route = AppRoute.Home
                            } else {
                                route = AppRoute.Mission(current.alarm, current.isTest)
                            }
                        }
                    )

                    is AppRoute.Mission -> MissionScreen(
                        alarm = current.alarm,
                        onMissionCompleted = {
                            AlarmService.completeMission(this)
                            applyLockScreenFlags(enabled = false)
                            isRingingIntentState.value = false
                            route = AppRoute.Home
                        }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleLaunchIntent(intent)
    }

    private fun handleLaunchIntent(intent: Intent?) {
        val isRinging = intent?.getBooleanExtra(AlarmScheduler.EXTRA_IS_RINGING, false) == true
        if (isRinging) {
            applyLockScreenFlags(enabled = true)
            isRingingIntentState.value = true
        }
    }

    private fun applyLockScreenFlags(enabled: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(enabled)
            setTurnScreenOn(enabled)
        }
        if (enabled) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val km = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
                km.requestDismissKeyguard(this, null)
            }
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }
}
