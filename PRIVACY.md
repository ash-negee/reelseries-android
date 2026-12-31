# Privacy Policy — ReelSeries

_Last updated: December 31, 2026_

ReelSeries is an open-source, on-device Android utility that helps you navigate previous and next episodes of short-video series.

## 1. No Developer Servers & Zero Data Collection
- ReelSeries **does not** operate any backend server, database, cloud sync, analytics SDK, crash reporter, or advertising SDK.
- We **never** receive, collect, store, sell, or share any personal information, usage analytics, passwords, or session cookies.

## 2. How Instagram Sign-In Works
- Signing in takes place strictly inside Android's built-in Chromium `WebView` directly with `https://www.instagram.com`.
- Session cookies remain exclusively inside Android's sandboxed app storage on your device.
- ReelSeries only checks whether active session cookies exist (a boolean check) so it knows whether you are signed in. It never reads, logs, or transmits your password or cookie values.

## 3. Local Storage Only
The app stores the following strictly inside your phone's private app directory:
- A temporary cache of creator Reel metadata you explicitly open (capped at 30 creators, 24-hour TTL).
- Your bookmarked **Saved series** and **watched** checkmarks.
- Your **Recent** list of opened Reels (max 40).

You can delete all of this at any time by tapping **Sign out** inside the app or clearing app storage in Android Settings.

## 4. Network Connections
Your phone connects directly to:
- `www.instagram.com` and Instagram's media CDNs (`cdninstagram.com` / `fbcdn.net`) solely to play videos, show thumbnails, and load adjacent Reels when you open or refresh a link.
- `api.github.com` at most once every 24 hours for a read-only check of the latest public release tag so the app can notify you when an update is available (no user or account data is sent).

## 5. Independence Notice
ReelSeries is an independent open-source project and is **not** affiliated with, endorsed by, or sponsored by Instagram or Meta Platforms, Inc.

## 6. Contact
Questions or privacy concerns? Open an issue at https://github.com/ash-negee/reelseries-android/issues.
