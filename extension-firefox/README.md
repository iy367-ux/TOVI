# Firefox port notes

The Firefox build now uses the shared extension source in `../extension/`.

- **Source of truth:** `extension/` (manifest, interface, background logic, content scripts, and rules).
- **Build:** the `Firefox extension validation` workflow runs Mozilla's `web-ext lint`, builds the package, and uploads the `.xpi` artifact.
- **Minimum Firefox version:** 142.0, required for the manifest's data-collection declaration.

Do not copy files into this folder. For local temporary testing, open `about:debugging#/runtime/this-firefox`, choose **Load Temporary Add-on…**, and select `extension/manifest.json`.

The CI package is an unsigned development build. A normal public release still needs Mozilla Add-ons signing, and the extension needs real-browser testing before its focus tracking and blocking behaviour can be called verified.
