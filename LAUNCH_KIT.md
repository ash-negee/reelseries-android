# ReelSeries — Launch Kit (Human-Only Steps)

Everything that could be automated is already live:
- Public open-source repo: https://github.com/ash-negee/reelseries-android
- Landing page & Privacy Policy (GitHub Pages): https://ash-negee.github.io/reelseries-android/
- Automated GitHub Releases CI workflow: `.github/workflows/release.yml`
- Obtainium auto-update config: `obtainium.json`
- F-Droid / IzzyOnDroid / Play Store metadata: `fastlane/metadata/android/en-US/`
- Android 16 (`targetSdk = 36`) compiled & unit tested

Below are the external steps that require your personal accounts/decisions.

---

## 1. Set Up Your Permanent Release Signing Key (Recommended Once)
Right now releases fall back to the default debug key unless you add a production keystore in GitHub Secrets:

```bash
keytool -genkey -v -keystore reelseries-release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias reelseries
base64 -w 0 reelseries-release.jks
```

Add these **4 repository secrets** in **GitHub → Settings → Secrets and variables → Actions**:
- `RELEASE_KEYSTORE_BASE64`
- `KEYSTORE_PASSWORD`
- `KEY_ALIAS` (`reelseries`)
- `KEY_PASSWORD`

Back up `reelseries-release.jks` somewhere safe (never commit it to git!).

---

## 2. 15-Second Demo Video Script (Record on Your Phone)
- **0–3s:** Open a random *Part 3* Reel in Instagram. Caption overlay: *"Ever hate scrolling a creator's whole profile just to find Part 4?"*
- **3–6s:** Tap **Share → ReelSeries**.
- **6–11s:** Show the Series list loading, tap **Next**, switch to **Grid** view.
- **11–15s:** Text: *"Works even with no captions. Free, open source, zero tracking."* + link `ash-negee.github.io/reelseries-android`.

---

## 3. Ready-to-Post Copy

### Reddit (`r/androidapps`, `r/fossdroid`, `r/sideprojects`)
**Title:** I built an open-source Android app to jump Prev/Next in any Instagram Reel series (works even with no captions)

**Body:**
> Instagram removed Linked Reels in October, and their new Series feature is still a limited test — so when you land on a random Part 4 Reel you still have to open the creator's profile and scroll until you find where you were.
>
> I got annoyed enough to build **ReelSeries** (MIT open source, ~1.3 MB, Android 8+):
> - Share any Reel → **ReelSeries** from Instagram's normal Share sheet
> - Instant **Prev / Next** buttons within the same creator's Reels
> - Auto-detects numbered series (*Part 4*, *Day 12/30*, *Ep 3*, matching hashtags/audio) and skips unrelated posts in between
> - If there's **no caption or no series**, it automatically drops into chronological **All reels** mode
> - 3-column thumbnail grid + local bookmarks to resume where you left off
>
> **Privacy:** Zero backend, zero analytics, zero ads. Sign-in stays strictly inside Android's Chromium WebView directly with instagram.com — you can inspect every line before installing.
>
> Download / source: https://ash-negee.github.io/reelseries-android/  
> GitHub: https://github.com/ash-negee/reelseries-android
>
> *(Independent tool — not affiliated with Instagram or Meta. Use sparingly since Instagram discourages automated browsing.)*

### Hacker News (`Show HN`)
**Title:** `Show HN: ReelSeries – Open-source Android Share target for Prev/Next Reel navigation`
**URL:** `https://github.com/ash-negee/reelseries-android`

---

## 4. Submit to IzzyOnDroid (Free Organic Users)
Once you've added your permanent signing key and published a signed release tag:
1. Open a submission issue at https://gitlab.com/IzzyOnDroid/repo/-/issues/new
2. Link `https://github.com/ash-negee/reelseries-android`
3. Metadata is already in place under `fastlane/metadata/android/en-US/`!

---

## 5. Google Play Console (Optional Later)
- Cost: **$25 one-time (~₹2,100–2,350)** + government ID verification
- Already ready: `targetSdk = 36`, Privacy Policy URL (`https://ash-negee.github.io/reelseries-android/privacy.html`), store copy (`fastlane/metadata/android/en-US/`), trademark-safe branding
- Still needed on Play Console: switch output to `.aab` (`gradle bundleRelease`), run **12 opted-in active testers for 14 consecutive days**, complete Data Safety form ("No data collected").
- Note the risk: Google Play can scrutinize WebView wrappers for third-party sites. Validate demand on GitHub/Obtainium/IzzyOnDroid first!
