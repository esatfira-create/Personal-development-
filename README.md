# Self Control

Self Control is an offline-first Android app using the application ID and namespace
`com.example.selfcontrol`. It tracks a seven-day trial on-device, checks subscription keys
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
2. Enable the Accessibility Service from the permission card. The service page is opened directly
   where Android supports it and otherwise falls back to Accessibility Settings. Android requires
   the user to confirm this permission. During this setup flow, Self Control temporarily allows
   the system settings screen instead of intercepting it. The service watches window state and
   content changes, and never reads Self Control's own screens.
3. Optionally enable Device Admin from the permission card. Android requires the user to approve
   this setting; Device Admin does not make an app impossible for the device owner to uninstall.
4. Select **Random Prayer Sound** or **Mute**, and add custom keywords. Random Prayer Sound
   randomly plays the bundled `prayer_1.mp3` or `prayer_2.mp3`. When a blocked phrase is found
   anywhere in another app's visible screen, Self Control plays the selected alert and sends
   Android's Back action instead of redirecting to Home. Restricted phrases are ignored inside
   Self Control. Removing a custom keyword requires the master PIN. The built-in
   blocked phrases are `nsfw`, `porn`, `xxx`, `onlyfans`, and `adult video`.
5. To leave protected Settings screens, enter the master PIN. The authorization expires after
   five minutes.

The master PIN is `4829`. The trial and subscription-key entry are shown in the app; after the
seven-day trial expires, the plan status changes to locked and prompts for a subscription key.
The free-plan text is hidden until the final two days, including the sixth day. On the sixth day,
the app schedules a local notification with a Telegram **Subscribe** action.
Notification permission is requested once on Android 13 and later; Android may prevent delivery
if notifications are denied or disabled.

Once Accessibility or Device Admin is enabled, its controls are hidden. Use **Unlock permission
controls** and enter the master PIN to show them again. Device Admin can be removed from inside
the app after unlocking; Accessibility must still be switched off in Android Settings.
Offline subscription keys accepted by this build are `SC-PRO-2026` and `INFULACERET-VIP`. These
values are checked locally and are not sent to a server. Tap **@infulanceET** in the app to open
the Telegram chat.

Android requires explicit user approval to enable an Accessibility Service. The app button opens
Self Control's service page directly on supported Android versions and falls back to Accessibility
Settings otherwise; Android does not allow an ordinary app to silently switch this permission on.
