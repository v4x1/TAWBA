# Tawba (توبة)

An ad-free Muslim daily companion for Android. No accounts, no ads, no tracking, no internet permission.

## Get the app on your phone

1. Open this repository on GitHub and tap **Actions**.
2. Open the newest **Build** run that has a green check mark.
3. Under **Artifacts**, download one of these (you must be signed in to GitHub):
   - **tawba-release-apk** – signed with your own key (appears once the key is set up, see below).
   - **tawba-release-test-signed** – the same small, fast app, signed with the public test key.
   - **tawba-test-apk** – the larger developer build.
4. Unzip it, open the `.apk` on your phone and allow installing from that source.

Android only updates an app with an APK signed by the same key. If you move from a test-signed APK to
your own key, uninstall the old app first.

## Your files

The app never writes Qur’an, hadith or dhikr text itself. It shows obvious placeholders until you
replace these files in `app/src/main/assets/`:

| File | Content |
|---|---|
| `adhkar.json` | A list of `{"id", "category", "arabic", "translation", "repeat", "source"}`. `category` is one of `morning`, `evening`, `after_prayer`, `sleep`, `waking`, `mosque`, `home`, `food`, `travel`. `translation` is a text, or `{"en": "…", "fr": "…"}`. |
| `tasbih.json` | A list of `{"id", "arabic"}` for the tasbih counter. |
| `adhan.mp3` | The adhan sound (not included; `.ogg`, `.m4a` and `.wav` also work). Without it, prayers use the phone’s notification sound. |
| `events.json` | The Islamic dates, by Hijri month and day. |

## Sign with your own key

Keep the key file and its password in two safe places. If they are lost, you cannot publish updates.

1. Create the key once (needs Java): `keytool -genkeypair -keystore tawba-release.p12 -storetype PKCS12 -alias tawba -keyalg RSA -keysize 4096 -validity 10000 -dname CN=Tawba`
2. Turn it into text: `base64 -w0 tawba-release.p12` (on macOS: `base64 -i tawba-release.p12`).
3. On GitHub open **Settings → Secrets and variables → Actions → New repository secret** and add
   `TAWBA_KEYSTORE_BASE64` (that text) and `TAWBA_KEYSTORE_PASSWORD` (the password).
4. Run **Actions → Build** again. The signed app is the **tawba-release-apk** artifact.

Never upload the key file itself to the repository: it is public.

## Build on your own computer

You need Android Studio (or the Android SDK with JDK 17 or newer).

```bash
./gradlew assembleDebug   # app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest
```

`app/debug.keystore` is a throwaway key for test builds only.

## Folders

| Folder | What is inside |
|---|---|
| `tawba-kit/` | The brief and the designs |
| `app/src/main/java/com/v4x1/tawba/ui` | Screens, theme and navigation |
| `.github/` | The automatic build and screenshots |
| `licenses/` | Licences of the bundled fonts (Aref Ruqaa, Reem Kufi, Amiri, Tajawal) |
