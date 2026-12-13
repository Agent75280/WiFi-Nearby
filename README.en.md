# Wi-Fi Nearby

[Download Glass](https://github.com/Agent75280/WiFi-Nearby/releases/download/v1.9/WifiCheck-Glass-1.9.apk) · [Download Green](https://github.com/Agent75280/WiFi-Nearby/releases/download/v1.9/WifiCheck-Green-1.9.apk) · [Release notes](https://github.com/Agent75280/WiFi-Nearby/releases/tag/v1.9)

**Version 1.9 · The app has been tested on an Android phone.** No root is required. Both APKs in this prerelease are signed with a test key.

[Русский](README.md) · Android 9+ · Java · English and Russian

Compare signal strength room by room and check whether delays start on your home network or farther away. Glass and Green are separate Android Studio projects with different package IDs. Each stores its own map and preferences.

## Versioning

Both editions follow the same 0.1 release increment (1.9 → 2.0 → 2.1 → 2.2). Android versionCode always increases.

## Quick start

Select the gear icon, then English. Choose Home to monitor ping, Map to record room readings, Wi-Fi to scan for networks, Tests to check download speed and response times, or Router to open the manufacturer's interface. You can turn swipe feedback off in Settings.

## Build

Open Glass or Green in Android Studio with JDK 17, Android SDK Platform 35 and Build Tools 35.0.0. From that directory run ./gradlew :app:assembleDebug on macOS or Linux, or .\gradlew.bat :app:assembleDebug in PowerShell. The debug output is app/build/outputs/apk/debug/app-debug.apk. Keep release signing keys outside this repository.

## Privacy and limitations

Maps stay on the device. Android requires precise location permission for Wi-Fi scans. When enabled, ping targets 1.1.1.1 and the local router when available. Manual tests contact speed.cloudflare.com and can use around 5 MB per download. External services see your public IP. Ratings are estimates. Router controls depend on the manufacturer.

Nunito is included under the [SIL Open Font License](Glass/app/src/main/assets/Nunito-OFL.txt). The wrapper is from [Gradle](https://github.com/gradle/gradle/blob/v8.9.0/LICENSE).
