# TOVI Chrome Extension (0.2.2 — Brave Ad-Blocking Style)

Load unpacked in Chrome (`chrome://extensions` -> **Developer mode** -> **Load unpacked**):
1. Extract `tovi-chrome-extension/` from this ZIP.
2. Select the `tovi-chrome-extension` folder in Chrome.

Includes:
- Brave-style ad blocking: network ad-server & ad-path rules (`rules.json`), per-site ad-block allowlist (`adBlockExceptions` via higher-priority `allow` rules), and DOM cosmetic slot + empty-frame cleanup (`MutationObserver`).
- Custom distractive-site controls: add any domain for time tracking (`sites`) or hard blocking (`blockedSites` -> `pause.html`).
