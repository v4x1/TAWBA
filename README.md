# Tawba (توبة)

An ad-free Muslim daily companion for Android. No accounts, no ads, no tracking, no internet permission.

## 📱 Try the beta

**[⬇️ Download Tawba Beta (Android APK)](https://github.com/v4x1/TAWBA/releases/download/beta-latest/app-debug.apk)**

Install it on an Android phone running Android 8.0 or newer:

1. Download the APK using the link above.
2. Open `app-debug.apk` on your phone.
3. If Android asks, allow your browser or file manager to install unknown apps.
4. Tap **Install**, then open Tawba.

This is a beta testing build and may contain bugs. You can share the download link with friends who want to help test it. The link stays the same; it is updated automatically after a successful build.

## Build on your own computer

You need Android Studio (or the Android SDK with JDK 17 or newer).

```bash
./gradlew assembleDebug   # app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest
```

## Keys

`app/debug.keystore` is a throwaway key for test builds only. The key that signs the real release must be
created by the owner, backed up, and **never** committed: this repository is public.

## Folders

| Folder | What is inside |
|---|---|
| `tawba-kit/` | The brief and the designs |
| `app/src/main/java/com/v4x1/tawba/ui` | Screens, theme and navigation |
| `.github/` | The automatic build and screenshots |
| `licenses/` | Licences of the bundled fonts (Aref Ruqaa, Reem Kufi, Amiri) |
