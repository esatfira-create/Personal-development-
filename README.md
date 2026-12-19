# Self Control

Self Control is an offline-first Android app using the application ID and namespace
`com.example.selfcontrol`. It tracks a six-day trial on-device, checks subscription keys
locally, stores custom blocked keywords and the selected alert sound in private preferences,
and uses an Accessibility Service to react to configured keywords and protected Settings
screens. No network permission or network SDK is included.

## Build

Open the project in Android Studio with JDK 17 and Android SDK 35, or run:

```sh
gradle assembleDebug --stacktrace
```

GitHub Actions runs this build on pushes to `main` and on manual workflow dispatch. When no
Gradle wrapper is present, the workflow uses its provisioned Gradle 8.9 installation.

## Setup on device

1. Install the debug APK and open **Self Control**.
2. Allow notifications when Android asks. Then accept the one-time Accessibility setup prompt to
   open Android Accessibility Settings and enable Self Control's service. Android requires you to
   confirm this permission in system settings. Self Control temporarily allows this initial setup
   flow and never reads its own screens. Turning Accessibility off in Android Settings requires
   the Master Key.
3. Use the Device Admin toggle in the permission card. Android requires approval to turn it on;
   turning it off asks for the Turn-Off Key. Device Admin cannot prevent the device owner from
   uninstalling the app.
4. Select **Random Prayer Sound** or **Mute**, and add custom keywords. Random Prayer Sound
   randomly plays the bundled `prayer_1.mp3` or `prayer_2.mp3`. When a blocked phrase is found
   anywhere in another app's visible screen, Self Control plays the selected alert and sends
   Android's Back action instead of redirecting to Home. Restricted phrases are ignored inside
   Self Control. Removing a custom keyword requires the Turn-Off Key. The built-in
   blocked phrases are `nsfw`, `porn`, `xxx`, `onlyfans`, and `adult video`.
5. To leave protected Settings screens, enter the master PIN. The authorization expires after
   five minutes.

The Master Key is `4829`; the Turn-Off Key is `2948`. No trial or subscription messaging is shown
during days one through five. On day six, the app shows that one trial day remains and schedules a
local reminder with a Telegram **Subscribe** action. After the six-day trial expires, the plan is
locked and subscription-key entry appears. Notification permission is requested on Android 13+
and is needed for the day-six reminder.

Offline subscription keys accepted by this build are `SC-PRO-2026` and `INFULACERET-VIP`. These
values are checked locally and are not sent to a server. Tap **@infulanceET** in the app to open
the Telegram chat.

Android requires explicit user approval to enable an Accessibility Service; an ordinary app cannot
silently switch this permission on.

The interface uses a black background, blue controls, and white text.
