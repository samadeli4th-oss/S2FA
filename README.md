<p align="center">
  <img src="./shield-totp-icon.svg" alt="S2FA Logo" width="120" />
</p>

<h1 align="center">S2FA</h1>

<p align="center">
  <a href="https://github.com/samadeli4th-oss/S2FA/releases/latest/download/s2fa-mobile.apk"><img src="https://img.shields.io/badge/Download-Android_APK-ED1C24?style=for-the-badge&logo=android&logoColor=white" alt="Download Android APK" /></a>
  <a href="https://github.com/samadeli4th-oss/S2FA/releases/latest/download/s2fa-wear.apk"><img src="https://img.shields.io/badge/Download-Wear_OS_APK-111827?style=for-the-badge&logo=wearos&logoColor=white" alt="Download Wear OS APK" /></a>
  <a href="https://github.com/samadeli4th-oss/S2FA/releases"><img src="https://img.shields.io/badge/Releases-All_Versions-22C55E?style=for-the-badge&logo=github&logoColor=white" alt="All Releases" /></a>
</p>

A clean, offline-first RFC 6238 TOTP authenticator for **Android** and **Wear OS**, built with Kotlin and Jetpack Compose using the **Ubuntu Condensed** font family.

## Features

### Mobile (`:mobile`)
- **Direct TOTP Card List:** Opens straight to live 30-second TOTP cards with circular countdown rings, tap-to-copy, hold-and-drag reordering, and subtle icon-color card tinting.
- **Add Accounts (`+`):** Defaults to **Scan QR** (CameraX + ZXing) with **Manual Entry** and `otpauth://` URI clipboard paste.
- **Edit Account:** Edit service name, account/email, pick from 12 card colors with a live preview, or delete the account.
- **Settings:**
  - Select multiple accounts and configure their display order for Wear OS (hold-and-drag or arrow controls).
  - **Show Account Name First** toggle to swap primary/secondary card titles.
  - **System / Light / Dark** appearance selector.
- **Encrypted Local Storage:** Secrets and preferences are stored using `EncryptedSharedPreferences` backed by Android Keystore.
- **Zero Internet & Notification Access:** Neither APK requests `INTERNET`, `ACCESS_NETWORK_STATE`, `ACCESS_WIFI_STATE`, or `POST_NOTIFICATIONS` (explicitly stripped via `tools:node="remove"` and verified with `aapt2` on every release).

### Wear OS (`:wear`)
- **Offline Multi-Account Storage:** Selected accounts and their display order sync via Google's Wearable Data Layer API and persist locally so the watch generates codes without a live phone connection.
- **Full-Screen Vertical Pager:** Each account fills the round OLED display with a full-perimeter 30-second countdown ring and vertical swipe (`Swipe Up` / `Swipe Down` via `VerticalPager`).

## Modules

- `:shared` — RFC 6238 TOTP generator (`SHA-1`, `SHA-256`, `SHA-512`), Base32 codec, `otpauth://` URI parser, JSON sync codec, encrypted preferences helper, and shared UI tokens.
- `:mobile` — Android handheld app (`applicationId = "com.s2fa.authenticator"`).
- `:wear` — Wear OS companion app (`applicationId = "com.s2fa.authenticator"`).

## Build, Test & Install

```powershell
# Run shared TOTP/URI/sync unit tests
.\gradlew.bat :shared:testDebugUnitTest

# Build debug APKs
.\gradlew.bat :mobile:assembleDebug :wear:assembleDebug

# Install on connected phone and watch
adb -s <phone-serial> install -r mobile\build\outputs\apk\debug\mobile-debug.apk
adb -s <watch-serial> install -r wear\build\outputs\apk\debug\wear-debug.apk
```

## Publishing Updates

Every update creates a new versioned GitHub Release (`s2fa-mobile.apk` + `s2fa-wear.apk`) while keeping all previous versions in [Releases](https://github.com/samadeli4th-oss/S2FA/releases):

```powershell
# Bump patch version (e.g. 1.0.0 -> 1.0.1), test, build both APKs, push main, and create a new release
powershell -ExecutionPolicy Bypass -File .\scripts\publish-release.ps1 -Bump patch -Notes "Summary of changes"
```
