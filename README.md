# ReelSeries

**Jump to the previous or next Reel from any creator — right from the Android Share menu.**

Ever landed on a random *Part 4* Reel and had to open the creator's entire profile just to hunt for *Part 5*? ReelSeries fixes that in two taps — whether the creator writes episode numbers in the caption, posts unrelated videos in between, or leaves the caption completely blank.

🌐 **Website:** https://ash-negee.github.io/reelseries-android/  
🔒 **Privacy Policy:** https://ash-negee.github.io/reelseries-android/privacy.html  
📦 **Latest Release:** https://github.com/ash-negee/reelseries-android/releases/latest

| Home & resume | Series & chronological modes | Cover grid |
| :---: | :---: | :---: |
| <img src="docs/assets/shot-home.webp" width="230" alt="Home screen"> | <img src="docs/assets/shot-series.webp" width="230" alt="Series list screen"> | <img src="docs/assets/shot-grid.webp" width="230" alt="Cover grid screen"> |

---

## Features

- **Share-sheet native:** On any Reel in Instagram, tap **Share → ReelSeries** (or copy & paste a link).
- **Series mode (automatic):** Detects numbered episodes (`Part 4`, `Pt. 3`, `Day 12/30`, `Ep 5`, `#7`), recurring caption stems, creator-specific hashtags, and reused original audio — skipping unrelated posts in between.
- **All Reels mode (zero-caption fallback):** When there's no caption, no text, or it's just a standalone Reel, steps cleanly in chronological posting order (`Older ‹ › Newer`).
- **List & 3-column thumbnail grid:** Spot part numbers printed directly on video covers at a glance.
- **Collapsible inline player + Open in Instagram:** Binge right inside ReelSeries or jump back to the exact episode in the official app.
- **Saved series & progress tracking:** Bookmarks and watched checkmarks stored 100% locally.
- **On-device only:** No developer backend, no analytics, no ads, no trackers.

## Install on Android (8.0+)

### Option 1 — Direct APK
1. Download **`ReelSeries.apk`** from the [latest GitHub Release](https://github.com/ash-negee/reelseries-android/releases/latest/download/ReelSeries.apk) (~1.3 MB).
2. Tap the APK on your phone, allow **Install unknown apps** if prompted, and tap **Install**.

### Option 2 — Auto-updates with [Obtainium](https://obtainium.imranr.dev/)
1. Open Obtainium → **Add App**.
2. Paste `https://github.com/ash-negee/reelseries-android` (or import [`obtainium.json`](obtainium.json)).

## First-Time Setup
1. Open **ReelSeries** → tap **Sign in** → log in to Instagram once inside the built-in browser.
   - *(Tip: if the mobile login screen ever glitches on your device, tap **Use Desktop**.)*
2. Open Instagram, pick any Reel, and tap **Share → ReelSeries**.
3. Use **Prev** and **Next** at the bottom — or switch between **Series** and **All** anytime.

## Privacy & Security
- Zero developer servers, telemetry, or analytics.
- Signing in happens strictly inside Android's Chromium `WebView` directly with `instagram.com`. Cookies never leave your device.
- Read the full [Privacy Policy](PRIVACY.md).

## Troubleshooting
- Tap **`⋮` → Diagnostics** on the Series screen to inspect which fetch tier ran (`cache`, `api`, or `dom`) and HTTP status codes — cookies and tokens are never shown.
- If a creator's list shows stale thumbnails after updating, tap **`⋮` → Refresh list**.
- If automatic lookup fails for an account, tap **`⋮` → Open profile in browser**.

## Build From Source

Requires JDK 21, Gradle 8.8, and Android SDK API 36.

```bash
gradle testDebugUnitTest assembleRelease
```

Optional production signing via environment variables (used automatically by [`.github/workflows/release.yml`](.github/workflows/release.yml)):
- `RELEASE_KEYSTORE_PATH` (or `RELEASE_KEYSTORE_BASE64` in GitHub Secrets)
- `KEYSTORE_PASSWORD`
- `KEY_ALIAS`
- `KEY_PASSWORD`

## Disclaimer & License

ReelSeries is an independent open-source utility and is **not** affiliated with, endorsed by, or sponsored by Instagram or Meta Platforms, Inc.

Licensed under the [MIT License](LICENSE).
