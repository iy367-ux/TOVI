# TOVI Chrome Extension (v17.2)

TOVI is designed around local-first usage tracking and mindful browsing boundaries.

## Source map

- `brand.css` – shared TOVI design tokens.
- `newtab.html/js` – dashboard, bookmarks, clocks, tasks, events and notes.
- `background.js` – active-tab domain checks, usage accounting, limit enforcement, sessions and settings.
- `rules.json` – static declarative network rules used by the ad/tracker shield.
- `cosmetic-blocker.js` / `yt-main-blocker.js` – content scripts for cosmetic cleanup and YouTube player ad handling.

## Privacy notes

The current implementation stores the main extension state in `chrome.storage.local`. The New Tab dashboard also uses `localStorage` and `chrome.storage.local`. The background worker checks the active tab URL to identify monitored domains. This is necessary for time tracking and enforcement.

The reviewed JavaScript files contain no obvious analytics or telemetry upload calls. That observation is not a complete security audit and should not be treated as a guarantee for every build or dependency. The extension requests broad host access for its cross-site tracking and blocking functionality; this must be clearly explained in Chrome Web Store disclosures.

The Settings page now includes a **Delete all TOVI data** action. It removes TOVI's known local state/configuration keys and custom dynamic rules, and reloads open TOVI pages. This has been implemented in source but must still be tested in Chrome before public release.

See the [TOVI Chrome Extension Privacy Policy](../docs/privacy-policy.md) for the current pre-release disclosure and its limitations.
