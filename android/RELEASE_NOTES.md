# TOVI v1.0 — Release Notes

**Release Date:** December 29, 2026  
**Package ID:** `com.aistudio.tovi.fkrmwz`  
**Version:** `1.0` (`versionCode = 1`)  
**Distribution:** GitHub-First Open Source Release  
**Min Android:** 7.0 (API 24) · **Target SDK:** API 37

---

## Highlights

- **Local-First Digital Wellbeing:** Daily Time Wallet, Purposeful Sessions, weekday/overnight Intervention Schedules, Morning/Evening Routines, Personal Goals, Private Journal, and Return Cues — with zero accounts, zero ads, and no `INTERNET` permission.
- **Full Protection Stack Preserved:**
  - `ToviAccessibilityService` for immediate cross-app mindful pauses on chosen Wallet apps (`canRetrieveWindowContent="false"`).
  - `ToviNotificationListenerService` (optional) for counting Wallet app pings and snoozing them during active focus sessions or quiet hours.
  - Cross-app `InterruptionActivity` with Breathe, Intention, Quick Reflection, Rotate & Reset, Guided 4-7-8, and Personal Check-in styles.
- **Five Resizable Native Home-Screen Widgets (Jetpack Glance):**
  - Small Time Wallet, Medium Time Wallet, Large Daily Overview, Purposeful Session, and Quick Actions.
  - Synchronized **Forest Calm** and **Botanical Light** themes with **Fraunces** and **DM Sans** typography and per-widget configuration.

## Engineering Audit Fixes Included in v1.0

1. **Widget session finish calculation:** `FinishSessionAction` now subtracts wall-clock elapsed time since the last sync while running, matching `TogglePauseSessionAction`.
2. **Session countdown drift:** Purposeful Session timers now anchor to wall-clock time instead of decrementing per tick, and widget sync runs whenever ≥30s have elapsed.
3. **Session-switching race condition:** Starting a new session now completes and cleans up the previous session sequentially before creating the new session and starting `ToviSessionService`.
4. **Notification snoozing while paused:** `ToviNotificationListenerService` now checks widget/DataStore pause state so Wallet pings are not snoozed during paused sessions (quiet hours remain honored).
5. **Foreground timer service from mindful pause:** Launching a Purposeful Session from `InterruptionActivity` now starts `ToviSessionService`.
6. **Complete, valid JSON export:** Escapes `\`, `"`, `\b`, `\f`, `\n`, `\r`, `\t`, and ASCII control characters `< 0x20`, and exports full records for Wallet apps, schedules, routines, routine items, goals, sessions, interruptions, return cues, healthy alternatives, and journal entries.
7. **Accurate daily snapshot counts:** `DailySnapshotEntity` now counts only sessions completed and pauses taken inside the current wallet day.
8. **Accurate continuous usage tracking:** `ContinuousUsageTracker` resets continuous foreground duration on pause, stop, screen off, keyguard, TOVI foreground, or switching to home/non-wallet apps.
9. **Widget preference cleanup:** All five Glance widgets override `onDelete()` to remove stored DataStore config keys when removed from the home screen.

## Installation & Verification

See [`INSTALL.md`](INSTALL.md) for sideloading steps, Android 13+/14+/15+ **Allow restricted settings** instructions, and optional permission setup.

```text
APK Asset: app-release.apk (replace with your signed release build before publishing)
SHA-256:   <run `sha256sum app/build/outputs/apk/release/app-release.apk` and paste here>
```

## Known Notes & Real-Device Checklist

- Release builds ship with `isMinifyEnabled = false` so stack traces remain readable in GitHub issue reports.
- Verify on your specific OEM device (Samsung, Xiaomi, OnePlus, Pixel) for background Accessibility persistence, Notification Listener snooze support, widget resizing, and Doze countdown accuracy.
