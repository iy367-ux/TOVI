# TOVI Chrome Extension — Privacy Policy

**Status:** Pre-release privacy draft  
**Last updated:** 29 November 2026  
**Applies to:** The TOVI Chrome extension source in `extension/` (currently version 17.2.0). This document does not automatically cover other TOVI products, including the Android app or website.

TOVI is being built around a simple principle: your time is yours, and your browsing activity should not become an advertising profile.

This draft describes the data handling visible in the extension source reviewed for this release. It is not a security certification. The policy and implementation must be checked again before the extension is submitted to the Chrome Web Store.

## 1. Information TOVI uses

To provide its features, the extension may process:

- **Website activity needed for limits:** the active tab's URL is checked by the extension so it can identify the current domain and calculate time spent on websites the user has chosen to monitor. The current tracking state records a domain and timing information; it is not intended to build a complete browsing-history database.
- **Usage and focus information:** daily usage totals, per-site totals, focus-session details and a limited session ledger.
- **Settings:** selected monitoring sites, site limits, blocked sites, ad-block exceptions, boundary mode, reminders/cues and Shield settings.
- **New Tab information:** optional name, bookmarks, selected search engine, clock preferences, theme, accent colour, tasks, events and notes.

Some of this information can be personal. For example, a user may choose a sensitive website as a monitored site or write personal information in a note. Treat locally stored information accordingly.

## 2. Where information is stored

The reviewed extension code stores its main settings and usage state using Chrome's `chrome.storage.local`. The New Tab dashboard also uses browser `localStorage` and writes its dashboard configuration to `chrome.storage.local`.

These are local browser-profile storage mechanisms. TOVI's reviewed extension code does not include an account system or a TOVI-operated server that receives this usage state.

**Local storage is not a promise of encryption.** Someone who can access an unlocked computer or its browser profile may be able to access locally stored extension data. Device security, operating-system backups and browser-profile management are outside TOVI's control.

## 3. What TOVI does not intend to do

TOVI is designed not to:

- require you to create a TOVI account;
- sell your browsing activity or personal dashboard data;
- use your monitored-site activity to build advertising profiles;
- transmit your usage totals, notes, tasks or focus history to a TOVI analytics server.

The JavaScript files reviewed for this draft contained no obvious analytics or telemetry upload calls. This is a source-code review observation, not proof that every future build, dependency or browser environment will behave identically. The complete packaged extension must be audited and tested before release.

## 4. Website access and permissions

The extension requests broad website access because its features need to identify active sites for time limits and apply network-level and cosmetic ad-blocking rules across websites.

In particular:

- The `tabs` permission is used to inspect the active tab and its URL for usage tracking and enforcement.
- Content scripts run on websites to apply cosmetic cleanup; the YouTube script also interacts with YouTube's player to attempt to handle ads.
- Declarative network rules block matching requests in the browser. These rules operate as part of normal page loading; they are not a TOVI analytics upload.
- Storage and alarms support settings, usage state and scheduled resets.
- The New Tab search box sends a search query to the search provider you select when you submit a search.
- When you open a bookmark or navigate to a website, that destination receives the normal request associated with your visit.

TOVI cannot control the privacy practices of search providers, websites you visit, Chrome, your operating system or other installed extensions. Review their policies separately.

## 5. Sharing and sale

TOVI does not intend to sell personal information or share locally stored usage information with advertisers. The reviewed extension source does not show an intentional transfer of that information to a TOVI-operated backend.

This statement does not cover information you independently submit to third-party websites or search providers, nor data handled by your browser, operating system or device administrator.

## 6. Retention and deletion

The extension's local data remains in the browser profile while it is stored there. The Settings page now includes a **Delete all TOVI data** action. It asks for confirmation, removes the extension's main state and New Tab configuration from `chrome.storage.local`, removes the New Tab's `quietTab` entry from `localStorage`, and clears TOVI's custom dynamic blocking rules. The bundled static ad/tracker rules remain installed because they are extension configuration, not personal data.

This deletion flow has been added to the source but still requires runtime testing in Chrome before it can be described as fully verified. Open TOVI Settings, choose **Delete all TOVI data**, and confirm. TOVI pages are then reloaded so open dashboard pages do not continue showing stale saved data.

## 7. Security

TOVI aims to minimise the information it handles and keep it on the device. We will review permissions, dependencies, storage, network activity and release packages as part of the release process.

No software or local-storage design can guarantee absolute security. Keep your browser and operating system updated, protect your device account and avoid sharing an unlocked browser profile.

## 8. Children's privacy

The current extension is not presented as a child-monitoring service and does not require a child's identity or account. Any future child-focused feature would require a separate assessment and clear disclosures before release.

## 9. Changes to this policy

If TOVI's data practices change, this policy should be updated before or alongside the affected release. The policy's date and the extension version it covers should remain visible.

## 10. Questions and privacy reports

For questions or to report a privacy concern, open an issue in the [TOVI GitHub repository](https://github.com/iy367-ux/TOVI/issues). Do not include passwords, private browsing details or other sensitive personal information in a public issue.

---

**Release note:** This is a pre-release policy draft based on a review of selected extension source files. It must be reconciled with a complete source/dependency audit, Chrome runtime network testing, the final packaged build and applicable Chrome Web Store disclosures before public release.
