# Installing TOVI (GitHub Release / Sideloading Guide)

Because TOVI is distributed directly through GitHub Releases rather than the Google Play Store, Android requires a few one-time confirmation steps during installation and permission setup.

## 1. Download & Verify the APK

1. Open the **Releases** page of this GitHub repository and download the latest `app-release.apk` (or `TOVI-v1.0.apk`).
2. *(Optional, recommended)* Verify the SHA-256 checksum listed in the release notes:
   - **macOS / Linux:** `shasum -a 256 app-release.apk` or `sha256sum app-release.apk`
   - **Windows (PowerShell):** `Get-FileHash app-release.apk -Algorithm SHA256`

## 2. Allow Sideloading ("Install unknown apps")

1. Tap the downloaded APK in your browser or Files app.
2. Android will prompt: *"For your security, your phone isn't allowed to install unknown apps from this source."*
3. Tap **Settings**, turn on **Allow from this source**, go back, and tap **Install**.
4. You may turn **Allow from this source** back off after installation if you prefer.

*(On Android 14+, Google Play Protect may show an info dialog for newly released open-source APKs. You can tap **More details → Install anyway** after verifying the APK came from this repository's official Release.)*

## 3. Enable "Restricted Settings" on Android 13, 14, 15+

Android automatically restricts **Accessibility Service** and **Notification Listener** permissions for sideloaded APKs until you explicitly approve them:

1. Open **Android Settings → Apps → TOVI**.
2. Tap the **⋮** (three-dot menu) in the top-right corner.
3. Tap **Allow restricted settings** and confirm with your fingerprint/PIN.

*(If you don't see the ⋮ menu yet, try tapping the Accessibility toggle for TOVI once first, then return to **Apps → TOVI** — the option will appear.)*

## 4. Grant Permissions (Each Is Optional)

Open **TOVI → Settings → Protection & Health** (or follow onboarding):

1. **Instant app pause (Accessibility Service):**
   - Tap **Turn on** → read TOVI's in-app disclosure → tap **Continue to Settings** → **Installed apps / Downloaded apps → TOVI** → enable.
   - *Why:* Detects only when a Wallet app you chose opens so TOVI can show your calm pause screen immediately. `canRetrieveWindowContent` is `false`.
2. **Usage Access:**
   - Tap **Allow** → select **TOVI** → toggle **Permit usage access**.
   - *Why:* Reads local daily foreground usage minutes so your Time Wallet, Insights chart, and widgets show real screen time.
3. **Notifications (Android 13+):**
   - Tap **Allow** on the system prompt.
   - *Why:* Displays active Purposeful Session countdown timers and optional Return Cues.
4. **Quiet notifications (Notification Listener — optional extra):**
   - Found under **Settings → Protection & Health → Optional extras**.
   - Tap **Allow** → select **TOVI** → toggle **Allow notification access**.
   - *Why:* Counts notification pings from your chosen Wallet apps and optionally snoozes them during active (non-paused) Purposeful Sessions or quiet hours. TOVI never reads message text, titles, or senders.
5. **Unrestricted battery (optional extra):**
   - Recommended on Samsung, Xiaomi, OnePlus, and Huawei phones if the OS stops active Purposeful Session timers or delays Accessibility pauses.

## 5. Add Home-Screen Widgets

Long-press your Android home screen → **Widgets** → **TOVI** and choose from:
- **Small Time Wallet** (remaining time + compact bar)
- **Medium Time Wallet** (used/remaining + top Wallet apps)
- **Large Daily Overview** (Wallet, screen time, pauses, active session, quick actions)
- **Purposeful Session** (live timer + Start / Pause / Resume / Finish)
- **Quick Actions** (Session, Insights, Protect shortcuts)

All widgets support horizontal/vertical resizing and per-widget theme selection (**Match TOVI**, **Forest Calm**, **Botanical Light**, or **Match phone**).
