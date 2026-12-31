<div align="center">
  <img src="assets/free-movies-logo.svg" alt="Free Movies" width="320" />

  <h1>Free Movies</h1>
  <p>Open-source <strong>Android</strong> app with animated aurora glass UI, logo matched to the 3-lines menu button, phone-synced volume & brightness, built-in Ad Shield, and one-tap in-app updates.</p>

  <p>
    <a href="https://github.com/debasishpatrag1/free-movies-apk/releases/latest/download/free-movies.apk">
      <img src="https://img.shields.io/badge/Download%20APK-Android%20(v1.0.2)-7C3AED?style=for-the-badge&logo=android&logoColor=white" alt="Download Android APK" />
    </a>
    <a href="https://github.com/debasishpatrag1/free-movies-apk/releases/latest">
      <img src="https://img.shields.io/badge/Latest%20Release-v1.0.2-EC4899?style=for-the-badge&logo=github&logoColor=white" alt="Latest Release" />
    </a>
    <a href="LICENSE">
      <img src="https://img.shields.io/badge/License-MIT-06B6D4?style=for-the-badge" alt="MIT License" />
    </a>
  </p>
</div>

---

## Direct Install (Android)

**[Download `free-movies.apk` (v1.0.2)](https://github.com/debasishpatrag1/free-movies-apk/releases/latest/download/free-movies.apk)**

1. Tap the **Download APK** button above on your Android phone or tablet.
2. Open `free-movies.apk` and allow **Install unknown apps** if prompted.
3. Tap **Install** and launch **Free Movies**.

> **Backup link:** [releases/free-movies.apk](https://github.com/debasishpatrag1/free-movies-apk/raw/main/releases/free-movies.apk)  
> **Extra Tip:** For system-wide ad blocking on Android, enable **Settings → Network & internet → Private DNS** with `dns.adguard-dns.com`.

---

## App Details

- **App Name:** `Free Movies`
- **Package Name:** `com.freemovies.app`
- **Version:** `1.0.2` (`versionCode 3`)
- **Min / Target SDK:** API `24` (Android 7.0) → API `35` (Android 15)
- **Permissions:** `INTERNET`, `ACCESS_NETWORK_STATE`, `REQUEST_INSTALL_PACKAGES`

## Features

- **Logo Matched & Locked to 3-Lines Menu Button (`FreeMoviesLogoView`):**
  - Exact `44dp` height, `12dp` corner radius, `1.5dp` white → violet → sky-cyan border, cosmic-indigo glass interior (`#17143B → #0F0E28`), and luminous shimmer matching `.menu-btn` & the Ad Shield button.
  - Dynamically synced beside `.menu-btn` (`2dp` seam) so it stays glued right next to the 3-lines button.
- **Clean Fullscreen Video:**
  - Zero floating top-right Exit (`×`) button obstructing the video.
  - Back gesture / hardware Back button / `Esc` exits fullscreen cleanly and restores phone orientation and system bars (landscape rotation on phones never gets stuck).
- **Phone-Synced Volume & Display Brightness:**
  - Hardware volume buttons always control Android's real `STREAM_MUSIC` media volume, and HTML5 video/audio players stay synced at full player gain (`volume = 1`).
  - Display brightness strictly follows the phone's system brightness & auto-brightness (`BRIGHTNESS_OVERRIDE_NONE`), and CSS dimming/brightness filters on `<video>` are blocked.
  - Keeps the screen awake (`FLAG_KEEP_SCREEN_ON`) only during fullscreen video playback.
- **One-Tap In-App Update Popup (`AppUpdater` + `ApkFileProvider`):**
  - Automatically checks GitHub Releases on launch and pops up an **Update Available** dialog when a newer version is live.
  - Tapping **Update Now** downloads `free-movies.apk` directly with live progress, verifies the APK signature header, and launches the Android package installer immediately (if Android asks once to allow **Install unknown apps**, returning to the app auto-starts the download & installer).
  - Long-press the **Ad Shield** button → **Update App & Ad Filters** to refresh ad filter lists and check for app updates together.
- **Non-Reloading Ad Shield (ON by default):**
  - Built-in offline blocklist (180+ ad, pop-under, redirect, push, and tracker domains).
  - Auto-updates open-source community filter lists daily and caches locally.
  - Dynamic DOM killer for sticky/fixed bottom popups, obfuscated overlays, `window.open` pop-unders, notification prompts, and tracker beacons.
- **Clean Branding & Security Hardening:**
  - Blocks upstream logo image assets at the network layer, scrubs upstream branding from titles/text/meta/favicons, enforces HTTPS-only with strict SSL rejection, disables file/content access, and turns off third-party cookies.

## Building From Source

Requires Java JDK, Android SDK `build-tools/35.0.0`, and `platforms/android-35` (`ANDROID_HOME` set).

```bash
python3 generate_icons.py
export KEY_PASS="your-keystore-password"
./build.sh
```

The signed APK is generated at `dist/free-movies.apk`.

## License

This project is open source under the [MIT License](LICENSE).

> **Note:** This repository provides a generic wrapper around the configured URL. Users are responsible for complying with applicable copyright laws and exercising caution with third-party websites.
