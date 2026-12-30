# ReelSeries for Android (Personal Edition)

A small personal Android companion app that adds **Previous / Next** buttons, a **Series / All Reels** playlist, thumbnail browsing, and **Continue Watching** progress to Instagram Reels — right from the normal Instagram app's **Share** menu.

## How to Install on Your Android Phone
1. Copy `app/build/outputs/apk/debug/app-debug.apk` to your phone (or download it directly).
2. Tap the `.apk` file on your phone.
3. If Android asks, allow **Install unknown apps** for your file manager or browser.
4. Tap **Install**.

## First-Time Setup & Daily Use
1. Open **ReelSeries** → tap **Sign in IG** → sign in to Instagram once inside the app (stays only on your phone — no outside server).
2. Open the normal **Instagram** app and watch any Reel.
3. Tap **Share → Share to… → ReelSeries**.
   - Alternatively, copy the Reel link and paste it inside ReelSeries.
4. Use **Prev** and **Next** at the bottom:
   - **Series mode** turns on automatically when captions show a series (e.g., *Part 4*, *Day 12/30*, *Ep 3*, matching hashtags/audio).
   - **All Reels mode** turns on automatically when there's no caption, no text, or it's just a regular Reel — so Prev / Next always works in posting order.
5. Tap the **Grid** icon to browse thumbnails side-by-side (great when part numbers are only drawn on the video cover).
6. Tap the **Bookmark** icon to save a series to **Continue Watching** on the home screen.
7. Tap **Open in IG** anytime to jump straight back to that exact Reel in the official Instagram app.

## Troubleshooting
- Tap the **bug icon** in the top-right corner of the Series screen to open **Debug Info**. It shows which fetch method ran (`cache`, `api`, or `dom`) and HTTP status codes — never cookies or passwords.
- If Instagram asks you to sign in again, tap the **IG Connected / Sign in IG** badge on the home screen.
- If automatic lookup fails for a creator, tap **Open Profile** to view their Reels tab directly inside the app.

## Building From Source
```bash
gradle testDebugUnitTest assembleDebug
```
Output APK: `app/build/outputs/apk/debug/app-debug.apk`
