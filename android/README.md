# TOVI — *Time, on your terms.*

TOVI is a local-first Android digital wellbeing app designed around calm pauses instead of harsh locks. It helps you keep a daily **Time Wallet**, run **Purposeful Sessions**, follow gentle **Routines & Schedules**, track private **Insights**, and pin **five native Android home-screen widgets** styled in **Forest Calm** and **Botanical Light**.

## Distribution: GitHub-First

TOVI is distributed directly via **GitHub Releases** (open source) so it can preserve its full core capabilities without removing device-level features:

- **`ToviAccessibilityService`** — detects only when you open a user-selected Wallet app to show an immediate mindful pause (`canRetrieveWindowContent="false"` — never reads screen text, messages, passwords, or keystrokes).
- **`ToviNotificationListenerService`** (optional) — counts pings from selected Wallet apps and optionally snoozes them during active Purposeful Sessions or quiet hours (never reads message text, titles, or senders).
- **Cross-app mindful interruption** (`InterruptionActivity`) — calm breathing, intention, reflection, tilt-reset, and 4-7-8 pause flows.
- **Usage Access** — reads local daily screen-time statistics on your device.
- **Five resizable Jetpack Glance home-screen widgets** — Small Time Wallet, Medium Time Wallet, Large Daily Overview, Purposeful Session, and Quick Actions.

> **Privacy promise:** No `INTERNET` permission, no accounts, no cloud servers, no ads, no analytics trackers, and `android:allowBackup="false"`. Everything stays on your phone.

## Quick Links

- [Installation & Sideloading Guide (`INSTALL.md`)](INSTALL.md)
- [Release Notes (`RELEASE_NOTES.md`)](RELEASE_NOTES.md)
- [Privacy Policy & Technical Disclosures (`PRIVACY.md`)](PRIVACY.md)
- Hosted Privacy Policy: `https://iy367-ux.github.io/TOVI/privacy.html`

## App Identity

- **Package Name (`applicationId`):** `com.aistudio.tovi.fkrmwz`
- **Version:** `1.0` (`versionCode = 1`)
- **Min Android Version:** Android 7.0 (API 24)
- **Target / Compile SDK:** API 37

## Building a Signed Release APK

1. Generate an upload keystore (keep it private — **never** commit `.jks` files to GitHub):
   ```bash
   keytool -genkey -v -keystore my-upload-key.jks -keyalg RSA -keysize 2048 -validity 10000 -alias upload
   ```
2. Set environment variables (or GitHub Actions Secrets):
   ```bash
   export KEYSTORE_PATH="$(pwd)/my-upload-key.jks"
   export STORE_PASSWORD="your-store-password"
   export KEY_PASSWORD="your-key-password"
   ```
3. Build the signed release APK and generate its SHA-256 checksum:
   ```bash
   ./gradlew :app:assembleRelease
   sha256sum app/build/outputs/apk/release/app-release.apk
   ```
4. Create a GitHub Release tagged `v1.0`, attach `app-release.apk`, paste the SHA-256 checksum, and copy the contents of [`RELEASE_NOTES.md`](RELEASE_NOTES.md).

## Running Automated Tests

```bash
./gradlew :app:testDebugUnitTest
```

(On-device instrumentation tests under `app/src/androidTest/` require a physical Android device or emulator with ADB.)
