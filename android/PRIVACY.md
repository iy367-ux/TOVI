# Privacy Policy & Technical Disclosures — TOVI

*Last updated: December 29, 2026*  
*Hosted copy:* `https://iy367-ux.github.io/TOVI/privacy.html`

**TOVI** (*Time, on your terms.*) is a local-first, open-source Android digital wellbeing app. Everything TOVI reads or records remains strictly on your device. There are **no accounts**, **no cloud servers**, **no analytics SDKs**, **no ads**, and **no `INTERNET` permission** in the app manifest.

---

## 1. Data Stored Locally on Your Device

All data is stored in an on-device Room SQLite database and Jetpack DataStore preferences with `android:allowBackup="false"`:

- Apps you explicitly add to your Time Wallet, daily allowance, soft caps, and reset hour.
- Day/time Intervention Schedules, Morning/Evening Routines, Goals, Return Cues, Healthy Alternatives, and Purposeful Sessions.
- Mindful pause outcomes (e.g., stepped away, continued after pause, emergency bypass) and optional personal reflection notes/journal entries.
- Daily screen-time totals queried locally from Android's `UsageStatsManager` when Usage Access is granted.
- Daily ping counts from selected Wallet apps (numeric count only) when Notification Listener access is granted.
- Per-widget theme and quick-session duration preferences (deleted automatically when a widget is removed from your home screen).

You can export a complete JSON copy or permanently delete all local data anytime in **Settings → Privacy & Your Data**.

---

## 2. Sensitive Android Permissions Disclosure

Every sensitive permission is optional, explained before use, and runs strictly on-device.

### App Pause — Accessibility Service (`BIND_ACCESSIBILITY_SERVICE`)
- **Purpose:** Detects when you open an app you explicitly added to your Time Wallet so TOVI can display a calm mindful pause screen immediately.
- **Technical scope (`tovi_accessibility_config.xml`):**
  - `accessibilityEventTypes="typeWindowStateChanged"`
  - `canRetrieveWindowContent="false"`
  - `notificationTimeout="120"`
- **What TOVI never accesses:** Screen content, typed text, passwords, messages, images, or keystrokes.
- **How to disable:** Android Settings → Accessibility → TOVI → Off.

### Quiet Notifications — Notification Listener (`BIND_NOTIFICATION_LISTENER_SERVICE`, optional extra)
- **Purpose:** When explicitly turned on inside **Settings → Protection & Health → Optional extras**, counts notification pings from selected Wallet apps and optionally snoozes them during active (non-paused) Purposeful Sessions or quiet hours.
- **What TOVI never accesses:** Notification titles, message text, sender names, images, or notifications from non-Wallet apps.
- **How to disable:** Android Settings → Apps → Special app access → Notification access → TOVI → Off.

### Usage Access (`PACKAGE_USAGE_STATS`)
- **Purpose:** Reads local daily foreground screen-time statistics on your phone to power the Time Wallet, Insights chart, continuous-use checks, and home-screen widgets.
- **How to disable:** Android Settings → Apps → Special app access → Usage access → TOVI → Off.

### Notifications (`POST_NOTIFICATIONS`) & Foreground Service (`FOREGROUND_SERVICE_SPECIAL_USE`)
- **Purpose:** Keeps an active Purposeful Session countdown visible while running and posts optional Return Cues.

### Permissions Explicitly NOT Requested
- `INTERNET` — TOVI cannot send data over the network.
- `QUERY_ALL_PACKAGES` — App selection uses Android's scoped `<queries>` launcher intent filter.
- `SYSTEM_ALERT_WINDOW` — Mindful pauses launch as a standard full-screen Activity (`InterruptionActivity`).

---

## 3. Data Deletion & Export

- **Export:** **Settings → Privacy & Your Data → Export data as JSON** exports your full local preferences, Wallet apps, schedules, routines, goals, sessions, interruptions, return cues, alternatives, and journal entries.
- **Delete:** **Settings → Privacy & Your Data → Clear all local data** wipes every local database table and resets preferences immediately. Uninstalling TOVI also removes all local data permanently.

## 4. Contact & Source Transparency

Because TOVI is open source, you can inspect the complete Kotlin source code, `AndroidManifest.xml`, and `tovi_accessibility_config.xml` directly in this repository or open an issue on GitHub for privacy questions.
