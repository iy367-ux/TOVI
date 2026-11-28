# TOVI Chrome Extension

**Time, on your terms.**

This folder contains the unpacked Chrome Extension source for TOVI.

## Install in Chrome

1. Download the **TOVI Chrome Extension ZIP** from the latest successful **Package TOVI Chrome Extension** run under the repository's **Actions** tab.
2. Extract the ZIP.
3. Open `chrome://extensions` in Chrome and enable **Developer mode**.
4. Select **Load unpacked**.
5. Choose the extracted `extension/` folder (the folder containing `manifest.json`).

You can also load the repository's `extension/` folder directly when working from a local clone.

## Features

- Local-first focus sessions, time boundaries and daily allowance tracking.
- Custom tracked sites and hard-blocked sites, with a pause page.
- Declarative network ad-blocking rules in `rules.json`.
- Best-effort YouTube ad handling and cosmetic cleanup. Ad handling can vary as websites change and is not guaranteed to remove every ad.
- A custom new-tab page.

## Source layout

- `manifest.json` — extension configuration and permissions.
- `background.js` — background service worker and focus/ad-block logic.
- `rules.json` — declarative network request rules.
- `popup.*`, `settings.*`, `newtab.*`, `pause.*` — extension interfaces.
- `assets/`, `icons/` — visual assets.

## Packaging

The GitHub Actions workflow **Package TOVI Chrome Extension** creates a ZIP from this folder, excluding Chrome-generated `_metadata/` files. It runs when extension source changes and can also be started manually from **Actions**. The generated ZIP is published as a workflow artifact.

