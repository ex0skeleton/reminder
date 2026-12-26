<div align="center">

<img src="app/src/main/res/drawable-nodpi/remwiz_logo.jpg" alt="RemWiz Logo" width="96" />

# RemWiz

**Monochrome Matte-Glass Reminder & Offline Voice Productivity App for Android**

[![Download APK](https://img.shields.io/badge/Download_APK-v1.1.1-ffffff?style=for-the-badge&logo=android&logoColor=000000)](https://github.com/ex0skeleton/reminder/releases/latest/download/RemWiz-v1.1.1.apk)
[![GitHub Releases](https://img.shields.io/github/v/release/ex0skeleton/reminder?style=for-the-badge&color=1f1f24&label=Latest%20Release)](https://github.com/ex0skeleton/reminder/releases)
[![Total Downloads](https://img.shields.io/github/downloads/ex0skeleton/reminder/total?style=for-the-badge&color=1f1f24&label=Downloads)](https://github.com/ex0skeleton/reminder/releases)

[Direct Releases Page](https://github.com/ex0skeleton/reminder/releases) · Android 8.0+

</div>

---

## Install APK

1. Download **`RemWiz-v1.1.1.apk`** from the **Download APK** button above (or [Releases](https://github.com/ex0skeleton/reminder/releases)).
2. Open the `.apk` on your Android phone and allow **Install unknown apps** if prompted.
3. Open **RemWiz → Settings** and enable **Notifications Permission** and **Unrestricted Battery**.

---

## Core Features

* **Matte Frost Glass Monochrome UI:** Clean Black, Grey, and White palette with subtle upper-left ambient light, matte frosted cards, crisp borders, soft drop shadows, gliding `Active / Finished` tab pills, and 60fps spring transitions.
* **Fluid Add Flow:** Tap **`+`** to spring-open the Add card (auto-focusing the title keyboard with a default time of `now + 15 minutes`); hardware Back prompts before discarding unsaved edits.
* **Analog Clock + Mandatory AM/PM:** Circular interactive analog clock dial with radial tap indicator and explicit `AM` / `PM` selection (both start unselected and flash red if skipped).
* **Custom Repeat & Missed-Alert Cards:** Select weekdays (`S to S`) or custom intervals (`Minute`, `Hour`, `Day`, `Week`, `Month`, `Year`) via scroll wheel or manual input. Active cards show live human countdowns and highlight missed reminders in subtle red with `Repeat` / `Done` pills.
* **Heads-Up Notifications & Default Snooze:**
  * Pops out with Alarm-volume sound (`Default (Beep)` or any local audio file) and full multi-line notes, then retracts cleanly into the notification bar.
  * Optional **Default Snooze (10 minutes)** in Settings keeps re-alerting until `Done` or `Repeat` is pressed.
* **Free-Form Offline Voice Quick Task & Home Widget:**
  * Continuous pause-tolerant offline speech capture with self-correction parsing (e.g. *"ummm set a reminder named drink water, repeat Monday Tuesday, no no repeat everyday at 6:30 PM, no no 6:30 AM"*), also accessible directly from the **RemWiz Home Screen Widget**.
* **Crash & Reboot Safe:** Stored in Room (SQLite WAL) + DataStore, with a `BOOT_COMPLETED` receiver restoring all active alarms after restarts.

---

## Tech Stack

| Layer | Technology |
| :--- | :--- |
| **UI & Animations** | Kotlin, Jetpack Compose (Material 3), Matte Frost Glass, Spring physics |
| **Persistence** | Room (SQLite WAL) + Jetpack DataStore |
| **Scheduling & Alerts** | `AlarmManager` (`setAlarmClock`), `BOOT_COMPLETED` receiver, `RemoteViews` |
| **Voice** | Android `SpeechRecognizer` (`EXTRA_PREFER_OFFLINE`, continuous mode) + self-correcting clause parser |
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
