<p align="center"><img src="assets/ozonclean.svg" width="96" alt="OzonClean logo"></p>
<h1 align="center">OzonClean</h1>
<p align="center"><b>Remove the seller thank-you prompt from Ozon.</b><br>No empty card, no extra clicks.</p>
<p align="center">
  <a href="https://github.com/manycms/OzonClean/releases"><img alt="Version" src="https://img.shields.io/badge/version-1.0.1-blue"></a>
  <a href="https://github.com/manycms/OzonClean/stargazers"><img alt="Stars" src="https://img.shields.io/github/stars/manycms/OzonClean"></a>
  <img alt="Manifest V3" src="https://img.shields.io/badge/Manifest-V3-blue">
  <img alt="Chrome and Edge" src="https://img.shields.io/badge/browser-Chrome%20%7C%20Edge-4285F4">
  <a href="LICENSE"><img alt="MIT" src="https://img.shields.io/badge/license-MIT-green"></a>
</p>
<p align="center"><a href="https://github.com/manycms/OzonClean/archive/refs/heads/main.zip"><b>Download source ZIP</b></a> · <a href="#install">Install</a> · <a href="README.ru.md">Русский</a></p>

## Why OzonClean?

Ozon can repeatedly display the “Поблагодарите продавца” (Thank the seller) card. Install OzonClean once instead of closing it manually. It hides the recognized prompt without submitting a review or changing your order.

## Features

- Exact Russian heading and structural detection, with a fallback for changed CSS classes.
- Dynamic monitoring as you navigate Ozon.
- Collapse exclusive outer wrappers to avoid empty framed cards.
- Restore wrappers when reused or when a neighboring widget appears.
- Restricted to HTTPS pages at ozon.ru and its subdomains.

## Install

1. Download the [source ZIP](https://github.com/manycms/OzonClean/archive/refs/heads/main.zip) or a packaged ZIP from [Releases](https://github.com/manycms/OzonClean/releases) if available.
2. Extract into a permanent folder. For the source ZIP, locate the browser/ subfolder.
3. Open `chrome://extensions/` or `edge://extensions/`, enable Developer mode and select Load unpacked.
4. Choose the folder containing manifest.json and reload Ozon.

No build, account, API token or configuration is required. To update a manually installed copy, replace its files, reload the extension and refresh Ozon. Disable or remove OzonClean and refresh the page to restore the normal interface.

**Requirements:** Chromium-based desktop browser with Manifest V3 and unpacked extension support. Not an Android/iOS native-app modification. Not published in Chrome Web Store.

## Privacy and safety

The extension runs locally and changes only DOM visibility. It does not send requests, collect analytics, store personal data, submit ratings, click buttons or modify orders. Independent project, not affiliated with Ozon. See [SECURITY.md](SECURITY.md).

## Tests and build

Tests use synthetic markup in Chromium. The real authenticated Ozon interface has not been verified by the maintainer; Ozon may change its markup and require an update.

```sh
python -m pip install -r requirements-dev.txt
python -m playwright install chromium
python tests/test-browser.py
python tests/test-shell.py
python tools/build.py
```

Set CHROMIUM_PATH to an existing Chromium executable to use a system browser. The release ZIP and SHA-256 checksum are written to dist/.

[Changelog](CHANGELOG.md) · [Contributing](CONTRIBUTING.md) · [Security](SECURITY.md) · [MIT License](LICENSE)

If OzonClean is useful to you, a star helps others find it.
