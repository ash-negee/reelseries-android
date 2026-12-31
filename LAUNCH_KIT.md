# ReelSeries — Launch, Open Store & Analytics Kit

Everything already live in this repository:
- Public MIT repo: https://github.com/ash-negee/reelseries-android
- Landing page & Privacy Policy (GitHub Pages): https://ash-negee.github.io/reelseries-android/
- Automated GitHub Releases CI workflow: `.github/workflows/release.yml`
- Obtainium auto-update config: `obtainium.json`
- Complete Fastlane metadata + graphics (`icon.png` 512×512 + 3 phone screenshots + changelogs `4..10.txt`): `fastlane/metadata/android/en-US/`
- Keystore generator helper: `scripts/prepare-keystore.sh`
- Zero-tracking analytics script: `scripts/stats.sh`
- Android 16 (`targetSdk = 36`), `v1.2.6` (`versionCode = 10`), ~`1.4 MB`

Below are the steps that require your personal accounts or signing key.

---

## 1. Set Up Your Permanent Release Signing Key (Required Before Open Stores)
**IzzyOnDroid and F-Droid reject APKs signed with the default Android debug key.**

Run on your own computer (or Termux on Android with `pkg install openjdk-17 gh`):

```bash
git pull origin main
./scripts/prepare-keystore.sh
```

This creates a 4096-bit RSA PKCS12 keystore outside the repo (`~/.android-keys/reelseries-release.jks`), prints the SHA-256 fingerprint, and optionally uploads all 4 GitHub Secrets:
- `RELEASE_KEYSTORE_BASE64`
- `KEYSTORE_PASSWORD`
- `KEY_ALIAS` (`reelseries`)
- `KEY_PASSWORD`

Back up `reelseries-release.jks` and its password permanently — losing them blocks future in-place updates. After adding secrets, tag a fresh release (e.g. `v1.3.0`) so CI publishes a production-signed APK.

---

## 2. Open App Store Submissions (Free)

### A. IzzyOnDroid (Recommended first — no star/age minimum)
*Requires a production-signed release APK (Step 1 above). Fastlane metadata, 512×512 icon, and screenshots are already ready.*

1. Open a new issue at: https://gitlab.com/IzzyOnDroid/repo/-/issues/new
2. Use this ready-to-paste summary:
   - **Title:** `ReelSeries`
   - **Package name:** `com.personal.reelseries`
   - **Repo URL:** `https://github.com/ash-negee/reelseries-android`
   - **License:** `MIT`
   - **Fastlane metadata:** `fastlane/metadata/android/en-US/` (includes `title.txt`, `short_description.txt`, `full_description.txt`, `changelogs/`, `images/icon.png`, `images/phoneScreenshots/`)
   - **Update check note:** The app makes one read-only GET to `api.github.com/repos/ash-negee/reelseries-android/releases/latest` every 24h and displays a quiet dismissible banner; tapping **Download** opens the browser (it never downloads or installs APKs silently).
   - **Anti-features note:** Connects to `www.instagram.com` (proprietary third-party service) using the user's own session inside Android's Chromium `WebView`.

### B. F-Droid (`fdroiddata`)
*Builds from source on F-Droid's servers. Expect review questions about `AntiFeature: NonFreeNet` (Instagram).*

Draft `metadata/com.personal.reelseries.yml` for a Merge Request at https://gitlab.com/fdroid/fdroiddata/-/merge_requests/new:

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
  - versionName: 1.2.6
    versionCode: 10
    commit: v1.2.6
    subdir: app
    gradle:
      - yes
AutoUpdateMode: Version v%v
UpdateCheckMode: Tags
CurrentVersion: 1.2.6
CurrentVersionCode: 10
```

### C. Obtainium Directory (`apps.obtainium.imranr.dev`)
- **Works right now without listing:** Anyone with Obtainium can paste `https://github.com/ash-negee/reelseries-android` or import `obtainium.json` today.
- **Directory PR eligibility gate:** As of Dec 2026, `ImranR98/apps.obtainium.page` requires **>= 100 GitHub stars** and **>= 8 months repo age** (`CONTRIBUTING.md`). Submit a PR once those milestones are met.

### D. Other Free Directories (No GitLab/Star Gate)
- **AlternativeTo:** https://alternativeto.net/ (submit as an open-source Android companion for Instagram Reels)
- **OpenAPK:** https://www.openapk.net/ (links straight to GitHub Releases)

---

## 3. Analytics: Downloads & Active Users

### Available Today (Zero Tracking, Zero App Changes)
Run anytime from the repo root:

```bash
./scripts/stats.sh
```

Reports:
- Exact per-version and **total APK downloads** from GitHub Releases
- Repo stars, forks, and last push date
- **14-day unique visitors & clones** (from GitHub Insights → Traffic)

Live badges are also embedded at the top of `README.md` (Release version, Total Downloads, Android 8.0+, MIT License).

### Optional Website Analytics (Landing Page Only — Zero App Impact)
Add either free, cookie-free script to `docs/index.html` to track landing page visits, referrers, and countries without touching the APK or F-Droid compliance:
- **Cloudflare Web Analytics** (free, no cookies, privacy-first)
- **GoatCounter** (free open-source tier, public/private dashboard, no cookies)

### Why Exact "Active Users" Isn't Built Into the App
Tracking Daily/Monthly Active Users (DAU/MAU) requires sending periodic pings from every installed phone to a server. That breaks the strict "no tracking / F-Droid clean" promise. For a privacy-first FOSS app, **repeat APK downloads per release tag** (e.g., when users tap `Check for updates → Download` on `v1.2.6`, `v1.3.0`, etc.) is the standard privacy-respecting proxy for active users.

---

## 4. Ready-to-Post Launch Copy

### Reddit (`r/androidapps`, `r/fossdroid`, `r/sideprojects`)
**Title:** I built an open-source Android app to jump Prev/Next in any Instagram Reel series (works even with no captions)

**Body:**
> Instagram removed Linked Reels in October, and their new Series feature is still a limited test — so when you land on a random Part 4 Reel you still have to open the creator's profile and scroll until you find where you were.
>
> I got annoyed enough to build **ReelSeries** (MIT open source, ~1.4 MB, Android 8–16):
> - Share any Reel → **ReelSeries** from Instagram's normal Share sheet
> - Instant **Prev / Next** buttons within the same creator's Reels
> - Auto-detects numbered series (*Part 4*, *Day 12/30*, *Ep 3*, unique per-episode captions, matching hashtags/audio) and skips unrelated posts
> - If there's **no caption or no series**, it automatically drops into chronological **All reels** mode
> - Smooth **drag-to-resize** inline player (haptic detents, auto-pause when hidden, remembers height)
> - 3-column poster grid + **Load older Reels** above Reel #1 + local bookmarks + Recent cleanup
> - Quiet footer **Check for updates** pill + dismissible banner (no startup popups)
>
> **Privacy:** Zero backend, zero analytics, zero ads. Sign-in stays strictly inside Android's Chromium WebView directly with instagram.com (a spare account works too). One read-only check to `api.github.com` every 24h checks for new releases.
>
> Website / download: https://ash-negee.github.io/reelseries-android/  
> GitHub: https://github.com/ash-negee/reelseries-android
>
> *(Independent tool — not affiliated with Instagram or Meta.)*

### Hacker News (`Show HN`)
**Title:** `Show HN: ReelSeries – Open-source Android Share target for Prev/Next Reel navigation`
**URL:** `https://github.com/ash-negee/reelseries-android`

---

## 5. Google Play Console (Optional Later)
- Cost: **$25 one-time (~₹2,100–2,350)** + government ID verification
- Ready: `targetSdk = 36`, Privacy Policy URL, Fastlane metadata + icon + screenshots, trademark-safe branding
- Still needed on Play Console: `.aab` (`gradle bundleRelease`), **12 active testers for 14 consecutive days**, Data Safety form.
- Note: Google Play scrutinizes WebView wrappers for third-party sites — validate demand on GitHub / Obtainium / IzzyOnDroid first.
