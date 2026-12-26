<div align="center">

<img src="app/src/main/res/drawable-nodpi/remwiz_logo.jpg" alt="RemWiz Logo" width="96" />

# RemWiz

**Monochrome Liquid-Glass Reminder & Offline Voice Productivity App for Android**

[![Download APK](https://img.shields.io/badge/Download_APK-v1.0.0-ffffff?style=for-the-badge&logo=android&logoColor=000000)](https://github.com/ex0skeleton/reminder/releases/latest/download/RemWiz-v1.0.0.apk)
[![GitHub Releases](https://img.shields.io/github/v/release/ex0skeleton/reminder?style=for-the-badge&color=1f1f24&label=Latest%20Release)](https://github.com/ex0skeleton/reminder/releases)
[![Total Downloads](https://img.shields.io/github/downloads/ex0skeleton/reminder/total?style=for-the-badge&color=1f1f24&label=Downloads)](https://github.com/ex0skeleton/reminder/releases)

[Direct Releases Page](https://github.com/ex0skeleton/reminder/releases) · Android 8.0+ (Full real-time Liquid Glass blur on Android 12+)

</div>

---

## Install APK

1. Download **`RemWiz-v1.0.0.apk`** from the **Download APK** button above (or [Releases](https://github.com/ex0skeleton/reminder/releases)).
2. Open the `.apk` on your Android phone and allow **Install unknown apps** if prompted.
3. Open **RemWiz → Settings** and enable **Notifications**, **Display over other apps** (for persistent popped-out banners), and **Exact Alarms**.

---

## Core Features

* **Liquid Glass Monochrome UI:** Black, Grey, and White palette with real-time backdrop blur (`Haze`), specular glass borders, drop shadows, high-contrast typography scrims, and damped spring animations.
* **Fluid Add Flow:** Tap **`+`** to zoom upward with spring physics into the Add/Edit card; tap **Save** to animate back into the `Active` list.
* **Analog Clock + Mandatory AM/PM:** Circular interactive analog clock dial with draggable hour/minute hand and explicit `AM` / `PM` selection (both start unselected to prevent accidental AM/PM mistakes).
* **Custom Repeat & Live Review:** Select individual weekdays (`S–S`) or set custom intervals (`Minute`, `Hour`, `Day`, `Week`, `Month`, `Year`) via scroll wheel or keyboard input with live countdown & schedule summaries.
* **Persistent Heads-Up Notification & Re-Alert Loop:**
  * Pops out on screen with Alarm-volume sound (`Default (Beep)` or any local audio file) and stays visible until you act.
  * **Swipe Up** to keep it in the notification bar and automatically re-pop every **10 minutes** (or your custom Snooze duration when Snooze is enabled).
  * **`Done`** (center-aligned on one-time reminders) finishes the task; **`Repeat`** (on repeating reminders) advances to the next cycle.
* **Offline Voice Quick Task & Home Widget:**
  * Speak task, time, and repeat in any order offline (no API key needed) from the main screen or directly from the **RemWiz Home Screen Widget**.
* **Crash & Reboot Safe:** Stored in Room (SQLite WAL) + DataStore, with a `BOOT_COMPLETED` receiver that automatically restores active alarms and re-alert loops after restarts.

---

## Tech Stack

| Layer | Technology |
| :--- | :--- |
| **UI & Animations** | Kotlin, Jetpack Compose (Material 3), `Haze` backdrop blur, Spring physics |
| **Persistence** | Room (SQLite WAL) + Jetpack DataStore |
| **Scheduling & Alerts** | `AlarmManager` (`setAlarmClock`), `BOOT_COMPLETED` receiver, `WindowManager` overlay, `RemoteViews` |
| **Voice** | Android `SpeechRecognizer` (`EXTRA_PREFER_OFFLINE`) + custom fuzzy non-chronological parser |
| **Widget** | Jetpack Glance (`GlanceAppWidget`) + translucent Quick Task voice sheet |
| **Monetization** | Google Mobile Ads (Adaptive Banner isolated to main screen footer) |

---

## Build from Source

```bash
git clone https://github.com/ex0skeleton/reminder.git
cd reminder
./gradlew assembleRelease
```

The APK is output to `app/build/outputs/apk/release/app-release.apk`.
