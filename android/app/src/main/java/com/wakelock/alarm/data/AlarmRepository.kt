package com.wakelock.alarm.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

/**
 * Persists alarms in Device-Protected SharedPreferences so BootCompletedReceiver
 * can read and reschedule alarms on LOCKED_BOOT_COMPLETED before first unlock.
 */
class AlarmRepository private constructor(context: Context) {

    private val storageContext: Context = context.applicationContext.let { appCtx ->
        appCtx.createDeviceProtectedStorageContext()
    }

    private val prefs: SharedPreferences =
        storageContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _alarms = MutableStateFlow(loadAlarms())
    val alarms: StateFlow<List<Alarm>> = _alarms.asStateFlow()

    private fun loadAlarms(): List<Alarm> {
        val raw = prefs.getString(KEY_ALARMS_JSON, null)
        if (raw.isNullOrBlank()) {
            val defaults = Alarm.defaultAlarms()
            saveAlarmsList(defaults)
            return defaults
        }
        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    add(fromJson(array.getJSONObject(i)))
                }
            }.sortedWith(compareBy({ it.hour }, { it.minute }))
        } catch (_: Exception) {
            Alarm.defaultAlarms()
        }
    }

    private fun saveAlarmsList(list: List<Alarm>) {
        val array = JSONArray()
        list.forEach { array.put(toJson(it)) }
        prefs.edit().putString(KEY_ALARMS_JSON, array.toString()).apply()
    }

    fun getAllAlarms(): List<Alarm> = _alarms.value

    fun getAlarmById(id: String): Alarm? {
        return _alarms.value.firstOrNull { it.id == id }
    }

    fun upsertAlarm(alarm: Alarm) {
        val updated = _alarms.value
            .filterNot { it.id == alarm.id }
            .plus(alarm)
            .sortedWith(compareBy({ it.hour }, { it.minute }))
        saveAlarmsList(updated)
        _alarms.value = updated
    }

    fun deleteAlarm(id: String) {
        val updated = _alarms.value.filterNot { it.id == id }
        saveAlarmsList(updated)
        _alarms.value = updated
        clearSnoozeCount(id)
    }

    fun setAlarmEnabled(id: String, enabled: Boolean): Alarm? {
        val existing = getAlarmById(id) ?: return null
        val updatedAlarm = existing.copy(enabled = enabled)
        upsertAlarm(updatedAlarm)
        if (!enabled) clearSnoozeCount(id)
        return updatedAlarm
    }

    fun getSnoozeUsed(alarmId: String): Int {
        return prefs.getInt(KEY_SNOOZE_PREFIX + alarmId, 0)
    }

    fun incrementSnoozeUsed(alarmId: String): Int {
        val next = getSnoozeUsed(alarmId) + 1
        prefs.edit().putInt(KEY_SNOOZE_PREFIX + alarmId, next).apply()
        return next
    }

    fun clearSnoozeCount(alarmId: String) {
        prefs.edit().remove(KEY_SNOOZE_PREFIX + alarmId).apply()
    }

    fun setPendingWakeUpCheck(alarmId: String?) {
        prefs.edit().putString(KEY_PENDING_WAKEUP_ID, alarmId).apply()
    }

    fun getPendingWakeUpCheck(): String? {
        return prefs.getString(KEY_PENDING_WAKEUP_ID, null)
    }

    private fun toJson(alarm: Alarm): JSONObject = JSONObject().apply {
        put("id", alarm.id)
        put("hour", alarm.hour)
        put("minute", alarm.minute)
        put("label", alarm.label)
        put("enabled", alarm.enabled)
        put("repeatDaysMask", alarm.repeatDaysMask)
        put("soundType", alarm.soundType.name)
        put("customSoundUri", alarm.customSoundUri ?: JSONObject.NULL)
        put("customSoundName", alarm.customSoundName ?: JSONObject.NULL)
        put("volumePercent", alarm.volumePercent)
        put("gradualVolumeSeconds", alarm.gradualVolumeSeconds)
        put("vibrate", alarm.vibrate)
        put("snoozeEnabled", alarm.snoozeEnabled)
        put("snoozeDurationMinutes", alarm.snoozeDurationMinutes)
        put("maxSnoozeCount", alarm.maxSnoozeCount)
        put("missionType", alarm.missionType.name)
        put("missionDifficulty", alarm.missionDifficulty.name)
        put("missionCount", alarm.missionCount)
        put("wakeUpCheckEnabled", alarm.wakeUpCheckEnabled)
        put("wakeUpCheckDelayMinutes", alarm.wakeUpCheckDelayMinutes)
    }

    private fun fromJson(obj: JSONObject): Alarm = Alarm(
        id = obj.getString("id"),
        hour = obj.optInt("hour", 7),
        minute = obj.optInt("minute", 0),
        label = obj.optString("label", "Alarm"),
        enabled = obj.optBoolean("enabled", true),
        repeatDaysMask = obj.optInt("repeatDaysMask", 0),
        soundType = runCatching {
            SoundType.valueOf(obj.optString("soundType", SoundType.SYNTH_SIREN.name))
        }.getOrDefault(SoundType.SYNTH_SIREN),
        customSoundUri = obj.optString("customSoundUri").takeUnless { it.isBlank() || it == "null" },
        customSoundName = obj.optString("customSoundName").takeUnless { it.isBlank() || it == "null" },
        volumePercent = obj.optInt("volumePercent", 90).coerceIn(10, 100),
        gradualVolumeSeconds = obj.optInt("gradualVolumeSeconds", 15).coerceIn(0, 120),
        vibrate = obj.optBoolean("vibrate", true),
        snoozeEnabled = obj.optBoolean("snoozeEnabled", true),
        snoozeDurationMinutes = obj.optInt("snoozeDurationMinutes", 5).coerceIn(1, 30),
        maxSnoozeCount = obj.optInt("maxSnoozeCount", 3).coerceIn(0, 10),
        missionType = runCatching {
            MissionType.valueOf(obj.optString("missionType", MissionType.MATH.name))
        }.getOrDefault(MissionType.MATH),
        missionDifficulty = runCatching {
            MissionDifficulty.valueOf(obj.optString("missionDifficulty", MissionDifficulty.MEDIUM.name))
        }.getOrDefault(MissionDifficulty.MEDIUM),
        missionCount = obj.optInt("missionCount", 3).coerceIn(0, 100),
        wakeUpCheckEnabled = obj.optBoolean("wakeUpCheckEnabled", false),
        wakeUpCheckDelayMinutes = obj.optInt("wakeUpCheckDelayMinutes", 5).coerceIn(1, 30)
    )

    companion object {
        private const val PREFS_NAME = "wakelock_alarms_store"
        private const val KEY_ALARMS_JSON = "alarms_json"
        private const val KEY_SNOOZE_PREFIX = "snooze_used_"
        private const val KEY_PENDING_WAKEUP_ID = "pending_wakeup_alarm_id"

        @Volatile
        private var instance: AlarmRepository? = null

        fun getInstance(context: Context): AlarmRepository {
            return instance ?: synchronized(this) {
                instance ?: AlarmRepository(context).also { instance = it }
            }
        }
    }
}
