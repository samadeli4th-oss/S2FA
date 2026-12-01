# S2FA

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
