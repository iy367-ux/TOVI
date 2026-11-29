# TOVI Chrome Extension (v17.2)

- `brand.css` – shared TOVI tokens (colour, type, buttons, inputs). Change the look here first.
- `newtab.html/js` – calm homescreen; wallet, mode and cue are live from the background worker.
- `background.js` – usage tracking (focus + idle aware), limit enforcement (redirects to `pause.html`), session expiry, settings API.
- `rules.json` – static declarativeNetRequest ad/tracker rules. `settings.html` edits tracked sites + limits, blocked sites and ad-cleanup exceptions.
- `cosmetic-blocker.js` / `yt-main-blocker.js` – content scripts; both honour the Shield / Cleanup toggles and exceptions.
