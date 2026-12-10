# WiFi Guard AI

Universal-first Android Wi-Fi security helper. Build pipeline refreshed for current Android SDK tooling. Initial MVP supports Android 8.0+ (API 26), including Huawei nova 9 SE / EMUI 13.

## Current MVP
- Shows connected Wi-Fi SSID, BSSID, signal strength, link speed and default gateway (subject to Android permissions and Location settings).
- Opens the router's local administration page in the browser. Router login is performed by the user directly with the router; the app does not collect admin credentials.
- Checks a Wi-Fi passphrase locally on the device and clears the input after scoring.
- No password guessing, brute force, packet injection, or automatic router changes.

## Compatibility
The app is not limited to Huawei routers. It uses Android's standard Wi-Fi APIs, so it can display basic connection information for many router brands. Advanced security settings and authenticated administration differ by vendor/model and are not yet implemented universally.

## Build
Open this repository in Android Studio (JDK 17, Android SDK 35), then run the Gradle task `assembleDebug`.
The APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.

GitHub Actions is configured to build a debug APK on pushes, pull requests, and manual runs, then upload it as an artifact.

## Privacy
Passphrase strength analysis runs locally. Do not enter your router administrator password into this app. Router admin login takes place in the browser on the router's local page.
