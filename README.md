# Tawba (توبة)

An ad-free Muslim daily companion for Android. No accounts, no ads, no tracking, no internet permission.

## Get the test app on your phone

1. Open this repository on GitHub and tap **Actions**.
2. Open the newest **Build** run that has a green check mark.
3. Under **Artifacts**, download **tawba-test-apk** (you must be signed in to GitHub).
4. Unzip it, open `app-debug.apk` on your phone and allow installing from that source.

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
