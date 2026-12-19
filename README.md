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
2. Enable the Accessibility Service from the permission card. The service watches window state
   and content changes, and never reads Self Control's own screens.
3. Optionally enable Device Admin from the permission card. Android requires the user to approve
   this setting; Device Admin does not make an app impossible for the device owner to uninstall.
4. Select an alert profile and add or remove custom keywords. The built-in blocked phrases are
   `nsfw`, `porn`, `xxx`, `onlyfans`, and `adult video`.
5. To leave protected Settings screens, enter the master PIN. The authorization expires after
   five minutes.

The master PIN is `4829`. Offline subscription keys accepted by this build are `SC-PRO-2026`
and `INFULACERET-VIP`. These values are checked locally and are not sent to a server. Contact
support at **@infulanceET**.
