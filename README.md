# Wakey
<img width="120" height="120" alt="Wakey Icon" src="https://github.com/user-attachments/assets/03da6e32-ad8a-4124-b8dc-eb7a882a8b8e" />

**Wakey** is an ad-free, offline-first native Android alarm clock built with Kotlin and Jetpack Compose. Designed for heavy sleepers, it wakes up over the lock screen, survives device reboots, and requires completing a wake-up mission before you can silence the alarm.

## Download APK

- **Latest Build (GitHub Actions):** [Download `wakelock-alarm-apk` from Actions](https://github.com/koshikaVarun/Myclones/actions)  
  *(Open the latest green **Build Android APK** run → scroll to **Artifacts** → click `wakelock-alarm-apk` → unzip to get the `.apk`.)*
- **Direct Release Download:** [Latest GitHub Release](https://github.com/koshikaVarun/Myclones/releases/latest) *(once published under Releases)*

## Features

- **100% Ad-Free & Offline:** No ads, tracking, subscriptions, or internet dependency.
- **Exact Background Scheduling:** Uses `AlarmManager.setAlarmClock()` so alarms fire on time even in Doze mode.
- **Lock-Screen Takeover & Audio:** Foreground media playback service with looping alarm tones, vibration, wake-lock, and full-screen intent over the lock screen.
- **Reboot & Time-Change Safe:** Automatically reschedules enabled alarms after a reboot, time/timezone change, or app update.
- **Wake-Up Missions:** Dismiss alarms only after completing your chosen challenge:
  - **Math** (custom on-screen numpad, scaled by difficulty)
  - **Shake** (accelerometer-based shake counter)
  - **Typing** (exact phrase matching)
- **Wake-Up Check:** Optional follow-up confirmation to make sure you don't fall back asleep.
- **Modern Dark UI:** Styled with a refined Charcoal, Dusty Purple, and Gold color palette.

## How to Install on Android

1. Download the `.apk` from the link above (unzip the file first if downloaded from **Actions**).
2. Transfer it to your Android phone (or download it directly on the phone) and tap the `.apk`.
3. When prompted, allow **Install unknown apps** for your browser or file manager.
4. Open **Wakey**, go to the **Reliability** tab, and enable:
   - **Notifications**
   - **Exact Alarms**
   - **Full-Screen Intent** (Android 14+)
   - **Battery Optimization Exemption**
5. Tap **Test Alarm (5s)** and immediately lock your screen to verify lock-screen ringing.

## Built With

- **Kotlin** & **Jetpack Compose** (Material 3)
- **GitHub Actions** (Gradle 8.9 + JDK 21) for automated cloud APK builds
