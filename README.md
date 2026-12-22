<p align="center">
  <img src="docs/banner.webp" width="100%" alt="Tawba — توبة: prayer times, Qibla, Tasbih and Adhkar">
</p>

<p align="center">
  <a href="https://github.com/v4x1/TAWBA/releases/download/beta-latest/app-debug.apk">
    <img src="docs/download.webp" width="320" alt="Download the beta — Android APK, free">
  </a>
</p>

<p align="center">
  <strong>Android 8.0+</strong> · Version <strong>0.1.0 beta</strong> · Free
</p>

<p align="center">
  <a href="#screens">Screens</a> ·
  <a href="#features">Features</a> ·
  <a href="#versions">Versions</a> ·
  <a href="#install">Install</a> ·
  <a href="https://github.com/v4x1/TAWBA/issues">Report a problem</a>
</p>

<p align="center"><img src="docs/divider.webp" width="100%" alt=""></p>

An ad-free Muslim daily companion for Android. No accounts, no ads, no tracking, and no internet permission. Tawba is designed to work offline.

## Screens

The screenshots below are captured from the Android app in the project's automated emulator tests.

<table>
  <tr>
    <td width="50%" align="center">
      <strong>Prayer times</strong><br>
      <img src="https://raw.githubusercontent.com/v4x1/TAWBA/ci-results/en-prayer.png" width="100%" alt="Tawba prayer times screen">
    </td>
    <td width="50%" align="center">
      <strong>Qibla compass</strong><br>
      <img src="https://raw.githubusercontent.com/v4x1/TAWBA/ci-results/en-qibla.png" width="100%" alt="Tawba Qibla compass screen">
    </td>
  </tr>
  <tr>
    <td width="50%" align="center">
      <strong>Tasbih counter</strong><br>
      <img src="https://raw.githubusercontent.com/v4x1/TAWBA/ci-results/en-tasbih.png" width="100%" alt="Tawba Tasbih counter screen">
    </td>
    <td width="50%" align="center">
      <strong>Settings</strong><br>
      <img src="https://raw.githubusercontent.com/v4x1/TAWBA/ci-results/en-settings.png" width="100%" alt="Tawba settings screen">
    </td>
  </tr>
</table>

<p align="center"><img src="docs/divider.webp" width="100%" alt=""></p>

## Features

| Feature | What is available in this beta |
|---|---|
| 🕌 **Prayer times** | Daily prayer schedule and a countdown to the next prayer for the selected city |
| 🧭 **Qibla** | A live compass that points toward the Kaaba |
| 📿 **Tasbih** | Tap or swipe the beads; choose 33, 99, 100 or a custom target |
| 📍 **Location** | Search for a city or choose to use the device's location |
| 🔔 **Prayer notifications** | Notification and Adhan options in Settings |
| 🌍 **Languages** | العربية · English · Français |
| 🔒 **Private by design** | No accounts, no ads, no tracking, no internet permission; works offline |

**Coming soon:** The Adhkar and Calendar tabs are present in the navigation, but currently show a “Coming soon” placeholder. They are not included as working features in this beta.

## Versions

| Version | Version code | Release date | Android | Download |
|---|---:|---|---|---|
| **0.1.0 beta** | 1 | 2026-12-22 | 8.0+ (API 26) | [⬇️ APK](https://github.com/v4x1/TAWBA/releases/download/beta-latest/app-debug.apk) · [Release page](https://github.com/v4x1/TAWBA/releases/tag/beta-latest) |

The beta download link above stays the same. It is updated when a newer successful beta build is published.

## Install

1. On an Android phone, tap the **Download the beta** image at the top of this page, or use the APK link in the Versions table.
2. Open the downloaded `app-debug.apk`.
3. If Android asks, allow your browser or file manager to **install unknown apps**.
4. Tap **Install**, then open Tawba.
5. Allow notifications if you want to test prayer alerts. Grant location access only if you want Tawba to use your device's location; you can also search for a city manually.

Tawba requires Android 8.0 (API 26) or newer.

## This is a beta

Some parts of the app are still being developed. Please compare prayer times with a trusted local source while testing and report bugs or suggestions through [GitHub Issues](https://github.com/v4x1/TAWBA/issues).

## Build on your own computer

You need Android Studio (or the Android SDK) and JDK 17 or newer.

```bash
./gradlew :app:testDebugUnitTest :app:assembleDebug
```

The debug APK is created at `app/build/outputs/apk/debug/app-debug.apk`.

## Keys

`app/debug.keystore` is a throwaway key for test builds only. The key that signs a real release must be created by the owner, backed up, and **never** committed: this repository is public.

## Project folders

| Folder | What is inside |
|---|---|
| `tawba-kit/` | The brief, designs and original visual assets |
| `app/src/main/java/com/v4x1/tawba/ui` | Screens, theme and navigation |
| `.github/` | Automated builds and emulator screenshots |
| `docs/` | README artwork |
| `licenses/` | Licences for the bundled fonts (Aref Ruqaa, Reem Kufi and Amiri) |

<p align="center"><img src="docs/divider.webp" width="100%" alt=""></p>

<p align="center"><strong>توبة · Tawba</strong></p>
