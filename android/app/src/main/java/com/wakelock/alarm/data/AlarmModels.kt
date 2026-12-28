package com.wakelock.alarm.data

import java.util.Calendar
import java.util.UUID

enum class SoundType(val displayName: String) {
    DEFAULT_ALARM("Default Alarm"),
    SYNTH_SIREN("Synthesized Siren"),
    SYNTH_PULSE("Square Pulse"),
    SYNTH_CHIME("Harmonic Chime"),
    CUSTOM_URI("Local Audio File")
}

enum class MissionType(val displayName: String) {
    NONE("None"),
    MATH("Math"),
    SHAKE("Shake"),
    TYPING("Typing")
}

enum class MissionDifficulty(val displayName: String) {
    EASY("Easy"),
    MEDIUM("Medium"),
    HARD("Hard")
}

/**
 * Repeat bitmask uses Monday = bit 0 (1) through Sunday = bit 6 (64).
 */
data class Alarm(
    val id: String = UUID.randomUUID().toString(),
    val hour: Int = 7,
    val minute: Int = 0,
    val label: String = "Morning Alarm",
    val enabled: Boolean = true,
    val repeatDaysMask: Int = 0b0011111, // Mon-Fri
    val soundType: SoundType = SoundType.SYNTH_SIREN,
    val customSoundUri: String? = null,
    val customSoundName: String? = null,
    val volumePercent: Int = 90,
    val gradualVolumeSeconds: Int = 15,
    val vibrate: Boolean = true,
    val snoozeEnabled: Boolean = true,
    val snoozeDurationMinutes: Int = 5,
    val maxSnoozeCount: Int = 3,
    val missionType: MissionType = MissionType.MATH,
    val missionDifficulty: MissionDifficulty = MissionDifficulty.MEDIUM,
    val missionCount: Int = 3,
    val wakeUpCheckEnabled: Boolean = true,
    val wakeUpCheckDelayMinutes: Int = 5
) {
    val isRepeating: Boolean get() = repeatDaysMask != 0

    fun isDayEnabled(dayIndexMonZero: Int): Boolean {
        return (repeatDaysMask and (1 shl dayIndexMonZero)) != 0
    }

    fun toggleDay(dayIndexMonZero: Int): Alarm {
        return copy(repeatDaysMask = repeatDaysMask xor (1 shl dayIndexMonZero))
    }

    fun formatRepeatSummary(): String {
        return when (repeatDaysMask) {
            0 -> "Once"
            0b1111111 -> "Every day"
            0b0011111 -> "Weekdays"
            0b1100000 -> "Weekends"
            else -> DAY_LABELS.filterIndexed { index, _ -> isDayEnabled(index) }.joinToString(" ")
        }
    }

    fun formatTime(use24Hour: Boolean = false): Pair<String, String> {
        if (use24Hour) {
            return String.format("%02d:%02d", hour, minute) to ""
        }
        val period = if (hour < 12) "AM" else "PM"
        val displayHour = when {
            hour == 0 -> 12
            hour > 12 -> hour - 12
            else -> hour
        }
        return String.format("%d:%02d", displayHour, minute) to period
    }

    fun nextTriggerTimeMillis(nowMillis: Long = System.currentTimeMillis()): Long {
        val candidate = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        if (!isRepeating) {
            if (candidate.timeInMillis <= nowMillis) {
                candidate.add(Calendar.DAY_OF_YEAR, 1)
            }
            return candidate.timeInMillis
        }

        for (offset in 0..7) {
            val check = (candidate.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, offset)
            }
            val monZeroIndex = calendarDayToMonZero(check.get(Calendar.DAY_OF_WEEK))
            if (isDayEnabled(monZeroIndex) && check.timeInMillis > nowMillis) {
                return check.timeInMillis
            }
        }
        candidate.add(Calendar.DAY_OF_YEAR, 1)
        return candidate.timeInMillis
    }

    companion object {
        val DAY_LABELS = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
        val DAY_SHORT = listOf("M", "T", "W", "T", "F", "S", "S")

        private fun calendarDayToMonZero(calendarDay: Int): Int {
            return when (calendarDay) {
                Calendar.MONDAY -> 0
                Calendar.TUESDAY -> 1
                Calendar.WEDNESDAY -> 2
                Calendar.THURSDAY -> 3
                Calendar.FRIDAY -> 4
                Calendar.SATURDAY -> 5
                Calendar.SUNDAY -> 6
                else -> 0
            }
        }

        fun defaultMissionCount(type: MissionType, difficulty: MissionDifficulty): Int {
            return when (type) {
                MissionType.NONE -> 0
                MissionType.MATH -> when (difficulty) {
                    MissionDifficulty.EASY -> 2
                    MissionDifficulty.MEDIUM -> 3
                    MissionDifficulty.HARD -> 4
                }
                MissionType.SHAKE -> when (difficulty) {
                    MissionDifficulty.EASY -> 15
                    MissionDifficulty.MEDIUM -> 30
                    MissionDifficulty.HARD -> 50
                }
                MissionType.TYPING -> when (difficulty) {
                    MissionDifficulty.EASY -> 1
                    MissionDifficulty.MEDIUM -> 2
                    MissionDifficulty.HARD -> 3
                }
            }
        }

        fun defaultAlarms(): List<Alarm> = listOf(
            Alarm(
                id = "alarm-weekday-morning",
                hour = 6,
                minute = 30,
                label = "Morning Run",
                enabled = true,
                repeatDaysMask = 0b0011111,
                soundType = SoundType.SYNTH_SIREN,
                volumePercent = 95,
                gradualVolumeSeconds = 15,
                vibrate = true,
                snoozeEnabled = true,
                snoozeDurationMinutes = 5,
                maxSnoozeCount = 2,
                missionType = MissionType.MATH,
                missionDifficulty = MissionDifficulty.MEDIUM,
                missionCount = 3,
                wakeUpCheckEnabled = true,
                wakeUpCheckDelayMinutes = 5
            ),
            Alarm(
                id = "alarm-weekend-reset",
                hour = 8,
                minute = 15,
                label = "Weekend Reset",
                enabled = false,
                repeatDaysMask = 0b1100000,
                soundType = SoundType.SYNTH_CHIME,
                volumePercent = 75,
                gradualVolumeSeconds = 30,
                vibrate = true,
                snoozeEnabled = true,
                snoozeDurationMinutes = 10,
                maxSnoozeCount = 3,
                missionType = MissionType.SHAKE,
                missionDifficulty = MissionDifficulty.EASY,
                missionCount = 15,
                wakeUpCheckEnabled = false,
                wakeUpCheckDelayMinutes = 5
            )
        )
    }
}
