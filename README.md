# TOVI

[![License: GPL-3.0](https://img.shields.io/badge/License-GPL--3.0-green.svg)](./LICENSE)

**Time, on your terms.**

TOVI is a digital-wellbeing product in development. We're exploring a more thoughtful relationship with everyday technology — with less noise, more intention, and more room for life beyond the screen.

The Android experience is being developed first. Product details, release timing and availability will be shared when they are ready.

## License

TOVI is licensed under the **GNU General Public License v3.0 (GPL-3.0)**. You may use, study, modify and redistribute the project under the terms of that licence. Distributed modified versions must comply with GPL-3.0, including applicable source-code requirements. See [`LICENSE`](./LICENSE) for the complete terms.

## Privacy by design

TOVI is being developed with a local-first approach. The Chrome extension's reviewed source stores its core usage state and settings in the browser, rather than sending that state to a TOVI analytics server. We do not intend to sell browsing activity or build advertising profiles from it.

The extension needs website access to identify monitored domains, enforce limits and apply its ad-blocking features. Local browser storage is not the same as encrypted storage, and searches or visits you initiate still connect to the search provider or destination website you choose.

We are auditing permissions, dependencies, storage and network behaviour before making stronger privacy or security claims. The extension Settings page now includes a control to delete TOVI's local data; its behaviour still needs to be verified in Chrome before release.

- **[Read the TOVI Chrome Extension Privacy Policy](docs/privacy-policy.md)** — pre-release draft; applies only to the Chrome extension.
- **[Browse the extension source](extension/)**

## Follow TOVI

- **Website:** https://iy367-ux.github.io/TOVI/
- **Official releases:** https://github.com/iy367-ux/TOVI/releases

There are no official stable downloads yet. Only builds published through the Releases page should be treated as official releases.

## Keep Android open

We stand against Google's proposed Android developer verification requirements. Android's openness is one of its defining strengths: users should be able to install software they choose, and independent developers should be able to build and distribute apps without unnecessary gatekeeping. Requiring developers to register with and be approved by a central authority risks undermining that freedom, restricting independent distribution and making it harder for small developers to reach users.

We support [Keep Android Open](https://keepandroidopen.org/) and urge Android developers, users and the wider community to read the campaign, speak out and defend the open Android ecosystem. **Android should remain open.**

## Development

TOVI is actively being developed. This repository contains project materials and development source; interfaces, capabilities and availability may change before release.

For product updates, use the official website. To see current work, report a bug or propose a feature, use the [GitHub Issues page](https://github.com/iy367-ux/TOVI/issues). Features described on the website are labelled by their current development status.

---

*Made for a more intentional everyday.*
