# TOVI Firefox port (work in progress)

This folder is the Firefox-targeted build of TOVI, adapted from the Chrome extension in `extension/`.

## Current porting status

- Uses a Firefox-compatible Manifest V3 background script (not a Chromium service worker).
- Includes Firefox's required Gecko extension ID and minimum version.
- Reuses the existing TOVI interface and functionality files while browser API compatibility is being audited.

## Important

This is an in-progress port, not yet a tested or signed Firefox release. In particular, the current ad/tracker shield rules and any Chromium-specific API assumptions need validation in Firefox before installation is recommended.

## Local testing

1. Copy the contents of `extension/` into this folder, then use the Firefox manifest in this folder.
2. Open `about:debugging#/runtime/this-firefox`.
3. Choose **Load Temporary Add-on…** and select this folder's `manifest.json`.

A temporary add-on is removed when Firefox restarts. For normal distribution, the package must be reviewed and signed by Mozilla Add-ons.
