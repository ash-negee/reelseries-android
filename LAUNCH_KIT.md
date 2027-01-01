# ReelSeries — Open Store Submission & Analytics Kit

Everything prepared and live in this repository:
- **Public MIT repo:** https://github.com/ash-negee/reelseries-android
- **Landing page & Privacy Policy (GitHub Pages):** https://ash-negee.github.io/reelseries-android/
- **Social / Open Graph card:** `docs/og-image.png` (`1024×500`)
- **Automated release workflow:** `.github/workflows/release.yml`
- **Production release (`v1.3.0`, `versionCode = 11`, ~`1.4 MB`):**
  - APK: https://github.com/ash-negee/reelseries-android/releases/latest/download/ReelSeries.apk
  - SHA-256 checksum: https://github.com/ash-negee/reelseries-android/releases/latest/download/ReelSeries.apk.sha256
  - APK SHA-256: `a114b8e061fcf79b2d0637b788ea24259e7d8ea4f7444d15aaebe659ae4baefd`
  - Signer DN: `CN=ReelSeries, C=IN`
  - Certificate SHA-256: `d254b61fc1a4ca12600be131517fe6bd83ef635be0708d54d8d03511ecd7d28f`
- **Fastlane store listing (ready & verified):** `fastlane/metadata/android/en-US/`
  - `title.txt` (`10/30` chars)
  - `short_description.txt` (`73/80` chars)
  - `full_description.txt` (single-line basic HTML, `~2,200/4,000` chars — follows F-Droid/Play best practice)
  - `changelogs/4..11.txt`
  - `images/icon.png` (`512×512` RGB)
  - `images/featureGraphic.png` (`1024×500` RGB)
  - `images/phoneScreenshots/{1,2,3}.png` (`780×1688` RGB, unframed)
- **Obtainium direct config:** `obtainium.json`
- **Zero-tracking analytics script:** `scripts/stats.sh`

---

## 1. Open Store Eligibility Matrix (Verified Jan 2027)

| Store / Directory | Status | Notes |
|---|---|---|
| **OpenAPK** | **Ready — submit now** | Free web form, no login required, pulls directly from GitHub Releases. Needs your verification email. |
| **F-Droid (`fdroiddata`)** | **Eligible to submit** | Requires a GitLab account to open a Merge Request. Builds from source; expect `AntiFeatures: NonFreeNet` (Instagram). |
| **AlternativeTo** | **Ready — submit now** | Free discovery listing; requires your own account. Upload `featureGraphic.png` + `phoneScreenshots/{1,2,3}.png`. |
| **Obtainium (Direct)** | **Works today** | Anyone can paste the repo URL or import `obtainium.json` for automatic release updates. |
| **Obtainium Directory** | **Wait for milestones** | `ImranR98/apps.obtainium.page` requires `>= 100` GitHub stars and `>= 8` months repo age. |
| **IzzyOnDroid** | **Policy conflict — review first** | Moved issue tracker from GitLab to **Codeberg** (`codeberg.org/IzzyOnDroid/repo/issues`). Note two official policies in [App Inclusion Policy](https://izzyondroid.org/docs/general/AppInclusionPolicy/): (1) excludes apps for *"Facebook, WhatsApp & Co"*, and (2) rejects AI-generated / vibe-coded apps. Only submit with full disclosure if you decide to try. |

---

## 2. Ready-to-Paste Submission Packets

### A. OpenAPK (`https://www.openapk.net/submitapp`) — Fastest (1 minute)
Fill the exact form fields:
- **App Title:** `ReelSeries`
- **Code Repository:** `https://github.com/ash-negee/reelseries-android`
- **Category:** `Multimedia` (or `Social Network`)
- **Your Name:** `ash-negee`
- **E-mail:** *(enter your email for verification)*

OpenAPK automatically reads releases from GitHub (`ReelSeries.apk`).

---

### B. F-Droid (`https://gitlab.com/fdroid/fdroiddata/-/merge_requests/new`)
Create `metadata/com.personal.reelseries.yml` in a fork of `fdroid/fdroiddata` and open a Merge Request:

```yaml
Categories:
  - Multimedia
License: MIT
AuthorName: ash-negee
WebSite: https://ash-negee.github.io/reelseries-android/
SourceCode: https://github.com/ash-negee/reelseries-android
IssueTracker: https://github.com/ash-negee/reelseries-android/issues
Changelog: https://github.com/ash-negee/reelseries-android/releases
AntiFeatures:
  - NonFreeNet
AutoName: ReelSeries
RepoType: git
Repo: https://github.com/ash-negee/reelseries-android.git
Builds:
  - versionName: 1.3.0
    versionCode: 11
    commit: v1.3.0
    subdir: app
    gradle:
      - yes
AutoUpdateMode: Version v%v
UpdateCheckMode: Tags
CurrentVersion: 1.3.0
CurrentVersionCode: 11
```

F-Droid automatically imports `title.txt`, `short_description.txt`, `full_description.txt`, `changelogs/11.txt`, `icon.png`, `featureGraphic.png`, and `phoneScreenshots/{1,2,3}.png` from the `v1.3.0` tag.

---

### C. AlternativeTo (`https://alternativeto.net/`)
- **Name:** `ReelSeries`
- **Website:** `https://ash-negee.github.io/reelseries-android/`
- **Source / Download:** `https://github.com/ash-negee/reelseries-android`
- **Platform:** `Android`
- **License:** `Free` / `Open Source` (`MIT`)
- **Tagline (≤ 80 chars):**
  `Add Prev & Next controls to any Instagram Reel — series or posting order.`
- **Description:**
  > Ever landed on a random Part 4 Reel and had to dig through the creator's whole profile just to find Part 5? ReelSeries adds instant Prev / Next navigation to any Instagram Reel in two taps from the Android Share sheet. It auto-groups numbered/caption/audio series, falls back to chronological posting order even with blank captions, includes a smooth drag-to-resize inline player and 3-column poster grid, and stores everything locally with zero servers, zero ads, and zero tracking.
- **Upload assets:**
  - Icon: `fastlane/metadata/android/en-US/images/icon.png` (`512×512`)
  - Banner: `fastlane/metadata/android/en-US/images/featureGraphic.png` (`1024×500`)
  - Screenshots: `fastlane/metadata/android/en-US/images/phoneScreenshots/{1,2,3}.png`

---

### D. IzzyOnDroid (`https://codeberg.org/IzzyOnDroid/repo/issues`) — Reference Only
*Check the two policy caveats in Section 1 before filing. Never omit transparency.*
- **Title:** `ReelSeries`
- **Package name:** `com.personal.reelseries`
- **Repo URL:** `https://github.com/ash-negee/reelseries-android`
- **License:** `MIT`
- **Signing certificate SHA-256:** `d254b61fc1a4ca12600be131517fe6bd83ef635be0708d54d8d03511ecd7d28f`
- **Fastlane metadata:** `fastlane/metadata/android/en-US/`
- **Update check disclosure:** One read-only GET to `api.github.com/repos/ash-negee/reelseries-android/releases/latest` every 24h; tapping **Download** opens the browser (never downloads/installs silently).
- **Anti-features / scope note:** Connects to `www.instagram.com` using the user's own WebView session.

---

## 3. Analytics: Downloads & Active Users

Run anytime from the repo root (zero tracking, zero app changes):

```bash
./scripts/stats.sh
```

Reports total & per-release APK downloads, GitHub stars/forks, and 14-day repository views/clones (unique visitors).

> **Note on DAU/MAU:** True active-user pings require contacting a server from every phone, which breaks the strict "zero tracking / FOSS-clean" promise. Repeat APK downloads per release tag (e.g. `v1.3.0`, `v1.4.0`) remain the standard privacy-respecting proxy for active users.
