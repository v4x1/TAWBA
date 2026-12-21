# Build “Tawba” (توبة): an ad-free Muslim daily companion for Android

You are a senior Android engineer and UI developer. Build the app described here, using the images in this folder as the visual reference. Ask before changing a design decision or adding a feature.

## 1. Ground rules
- Kotlin, Jetpack Compose, Material 3, MVVM, DataStore for settings, Room for user data. minSdk 26.
- No ads, accounts, analytics or INTERNET permission. Everything works offline; fonts and data are bundled.
- Programming language: Kotlin only (XML only for Android resources).
- App languages: Arabic, English and French, all complete from the first release (section 9).
- Always use the digits 0–9, including in Arabic text.
- All times, dates, counts and angles in the images are SAMPLES. Calculate real values.
- Never write, complete or “correct” Qur’an, hadith or dhikr text. Load it only from files I provide.

## 2. Design system (see style/, screens/, themes/, logo/, icons/)
- Colours: Night #17122E, Plum #4A2246, Rose #C25558, Ember #F09A5C, Gold #FFD9A0, Cream #F4EAD5, Surface #221638.
- Background: dark at the top, getting slightly lighter towards #35214F at the bottom.
- Fonts: Aref Ruqaa (Arabic titles), Reem Kufi (interface), Amiri (adhkar reading text). The images were exported with stand-in fonts, so follow these names, not the letter shapes in the pictures.
- Each main screen has a sunset header with dunes and a faint mihrab arch.
- Bottom bar: solid Surface, rounded top corners, thin gold line, gold pill on the current tab. Tabs: Prayer, Qibla, Tasbih, Adhkar, Calendar. Settings opens from the gear on Prayer.
- Rebuild the art with Compose Canvas or vector drawables, not screenshots. Use logo/logo-1024.png for the launcher icon, with safe padding for adaptive icons, and make a white one-colour notification icon.
- Support small phones, large font sizes (scroll, never clip), 48dp touch targets and screen readers.

## 3. Screens and features
**First run:** choose language; allow location or search a city; confirm the calculation method; allow notifications and exact alarms; explain battery settings. Every step can be skipped and changed later.

**Prayer (home):** next prayer and live countdown; Gregorian and Hijri date; Fajr, Sunrise, Dhuhr, Asr, Maghrib, Isha with the current one highlighted. On Friday, Dhuhr shows as Jumu’ah. Sunrise has no adhan.

**Qibla:** bearing from the user to the Kaaba (21.4225 N, 39.8262 E). Use the rotation vector sensor, correct magnetic declination with GeomagneticField, smooth the needle, vibrate once when aligned. Ask for calibration at low accuracy. With no compass sensor, show the bearing in degrees and say so.

**Tasbih:** beads on a curved string. A tap or swipe slides one bead across with a short vibration; a stronger one at the target. Targets 33, 99, 100 or custom; reset with undo; choose the dhikr; the count survives restarts.

**Adhkar:** a suggested card by time of day (morning after Fajr, evening after Asr, sleep after Isha), then categories: morning, evening, after prayer, sleep, waking, mosque, home, food, travel. The reader shows one dhikr at a time: large Arabic with harakat, source, repeat counter, next/previous, text size, favourites. Search ignores harakat. I can add, edit and delete my own adhkar, kept separate from the built-in ones.
Data file adhkar.json: {id, category, arabic, translation, repeat, source}. Until I provide it, use obvious placeholders.

**Calendar:** a normal month grid, Monday first, with Gregorian and Hijri dates, month navigation and a Today button. Events are pinned on their days; tapping one shows its details.

**Settings:** location; calculation method and custom angles; Asr method; per-prayer minute adjustments; Hijri adjustment (−2 to +2); per-prayer alert and sound; master notification switch; event, Jumu’ah and adhkar reminders; language; Arabic text size; 12/24 hour; vibration; dark theme; seasonal themes; test notification; reset.

## 4. Location, region and time
- GPS (coarse is enough) or manual city search from a bundled GeoNames cities15000 dataset (credit it, CC BY 4.0). Search by Latin or Arabic name; save several places and pick one.
- Each city carries country and time zone. Use java.time with that zone so daylight saving is correct. With GPS, use the nearest city and the device zone.
- Calculate with the Adhan library by Batoul Apps. Suggest a method by country, always editable (Fajr°/Isha°): Tunisia 18/18, Algeria 18/17, Morocco 19/17, Egypt 19.5/17.5, Saudi Arabia Umm al-Qura, elsewhere Muslim World League 18/17.
- Asr defaults to the standard shadow length (Maliki). Offer a high-latitude rule.
- If the country changes, ask before switching method.

## 5. Notifications
- Prayer alerts with exact alarms (setAlarmClock). Sound per prayer: adhan, beep, silent or off. I will supply the adhan audio. Play a full adhan in a foreground service with a Stop button.
- Event reminders: the day before (default 20:00) and the morning of the day, e.g. “Tomorrow is Eid al-Fitr”.
- Optional: Jumu’ah reminder, morning and evening adhkar.
- Reschedule after reboot, app update, time or time zone change, settings change and each midnight, always keeping several days queued. No duplicates.
- Separate notification channels; handle denied permissions with a clear banner and a shortcut to fix it.

## 6. Islamic events (events.json, by Hijri date)
1 Muharram New Year; 9–10 Muharram Tasu’a and Ashura; 12 Rabi al-Awwal Mawlid; 27 Rajab Isra and Mi’raj; 15 Sha’ban mid-Sha’ban; 1 Ramadan; 27 Ramadan Laylat al-Qadr (commonly observed, sought in the last ten nights); 1 Shawwal Eid al-Fitr; 1 Dhul Hijjah first ten days; 9 Arafah; 10 Eid al-Adha; 11–13 Tashriq. Weekly: Jumu’ah. Optional reminders, off by default: Monday and Thursday fasts, six of Shawwal (never shown as obligatory).
Use HijrahDate plus my adjustment, and label future dates “expected”: Tunisia’s Mufti announces months by crescent sighting. Never suggest fasting on either Eid.

## 7. Seasonal themes (automatic, can be turned off)
- Ramadan (whole month): night blue #071A33 → #2A7A8C, crescent and lanterns, iftar countdown, suhoor cut-off at Fajr.
- Eid al-Fitr (1–3 Shawwal): emerald #0E3B3A to gold #C8953C, stars, “عيد فطر مبارك”, Zakat al-Fitr reminder before the prayer (also notify on the last days of Ramadan).
- Eid al-Adha (10–13 Dhul Hijjah): olive #1F2A1C to sand #D8A760, mosque skyline, “عيد أضحى مبارك”, takbir reminder from Dhuhr of the 10th to Fajr of the 13th.
Implement themes as one colour-and-art object, so screens don’t change.

## 8. How to work
Start by listing your questions and the project structure. Then build one phase at a time and stop after each with test steps for a real phone:
1. Theme, navigation, logo. 2. Location and prayer times. 3. Notifications. 4. Qibla. 5. Tasbih. 6. Adhkar. 7. Calendar and events. 8. Settings, seasonal themes, first run. 9. Languages, sounds, polish and a signed APK. Put strings in resources from phase 1.
Write unit tests for prayer times, Hijri events, alarm scheduling and Qibla bearing. Compare prayer times with the official Tunisian timetable.

## 9. Languages
The app has three languages for now: English, French and Arabic, all complete.
- On first launch and by default, use the phone’s language (Arabic, French or English, any regional variant). If the phone uses any other language, use English.
- The user can override it in Settings; offer “Phone language” as the default choice (Android per-app language preferences).
- Prayer list (home, themes, notifications):
  - English and French: Latin name on the left, Arabic name in the middle, time on the right (see languages/HomeFr.png).
  - Arabic: Arabic name only, never repeated, on the LEFT, time on the right (see languages/HomeAr.png). This list is a deliberate exception to mirroring.
  - French names: Fajr, Chourouk, Dhohr, Asr, Maghreb, Icha. Friday: Jumu’ah / Joumoua / الجمعة.
- Everything else in Arabic is right-to-left (header, tab bar, settings, calendar). The compass dial and clock digits are not mirrored.
- Every string, notification, event name, plural and accessibility label lives in resources. No hard-coded text. Digits are 0–9 in all three.
- Adhkar and religious text stay in Arabic; translations come only from my data files.

## 10. Sound effects
- sounds/bead.wav on each tasbih bead, sounds/target.wav at the target, sounds/aligned.wav when the Qibla is found. These are simple placeholders that I can replace.
- Play them with SoundPool, with no delay, at media volume. Never play them in silent or vibrate mode, or over a call or the adhan.
- Settings has separate “Sound effects” and “Vibration” switches. No background music and no button sounds elsewhere.

## 11. Engineering standards
- Single activity, Compose Navigation, layers: ui / domain / data. ViewModels expose StateFlow; coroutines for async work; Hilt for dependency injection; Room for user data; DataStore for settings.
- compileSdk and targetSdk: latest stable. Use current stable libraries, pinned in a version catalog. Check official Android docs instead of relying on memory.
- Exact alarms: declare USE_EXACT_ALARM (this is a prayer alarm and calendar app) on Android 13+, SCHEDULE_EXACT_ALARM for Android 12, and check canScheduleExactAlarms().
- The adhan service declares foregroundServiceType="mediaPlayback". Never start it from BOOT_COMPLETED; after boot only reschedule alarms.
- A notification channel's sound cannot be changed once created, so use one channel per sound choice.
- Request permissions only when needed, and explain why.
- No crashes on denied permission, missing sensor, no location or bad data file. Save state across rotation and process death.
- Git commit after each working step. README with build instructions. Unit tests plus basic UI tests, including right-to-left.
- Release build with R8 shrinking and a signing key that I keep and back up.
