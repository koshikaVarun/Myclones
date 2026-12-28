# WakeLock Alarm (Native Android)

Ad-free, offline-only Android alarm clock built in Kotlin 2.0 + Jetpack Compose + Material 3 (single-activity, single-module architecture).

## Key Highlights
- **Zero internet / zero ads / zero telemetry**: `android.permission.INTERNET` is intentionally omitted from `AndroidManifest.xml`.
- **Direct Boot safe persistence**: Alarms are stored in Device-Protected `SharedPreferences` using JSON serialization so `BootCompletedReceiver` can reschedule all alarms on `LOCKED_BOOT_COMPLETED` before first unlock.
- **Exact scheduling**: Uses `AlarmManager.setAlarmClock()` with `showIntent` pointing to `MainActivity`.
- **Lock-screen ringing service**: `AlarmService` runs as a `mediaPlayback` foreground service with a high-priority silent notification channel, `FullScreenIntent`, `USAGE_ALARM` `MediaPlayer` audio, programmatic `AudioTrack` synthesized siren fallback, gradual volume ramp-up, and repeating vibration.
- **Mandatory wake-up missions**:
  - **Math**: Custom on-screen numeric keypad, difficulty scaling (`EASY` / `MEDIUM` / `HARD`), shake + crimson flash on wrong answer.
  - **Shake**: `SensorManager` (`TYPE_ACCELEROMETER`) threshold detection with countdown ring.
  - **Typing**: Exact text match with custom no-op `TextToolbar` and bulk-paste rejection.
- **Wake-Up Check**: Follow-up notification via `WakeUpCheckReceiver` giving 60 seconds to tap "I'm Awake" or automatically re-triggering `AlarmService`.

## Open & Build in Android Studio
1. Extract this folder and open it in **Android Studio Ladybug (2024.2+)** or newer.
2. Let Gradle sync (`compileSdk 35`, `minSdk 26`, Kotlin `2.0.21`, Compose BOM `2024.12.01`).
3. Run on a physical Android device to test lock-screen wake, vibration, and accelerometer shake missions.
4. Open the **Reliability Checklist** screen inside the app to grant Exact Alarms, Notifications, Full-Screen Intent (Android 14+), and Battery Optimization Exemption.
5. Tap **Test Alarm (5 sec)** on the home screen to verify the full end-to-end ringing flow.
