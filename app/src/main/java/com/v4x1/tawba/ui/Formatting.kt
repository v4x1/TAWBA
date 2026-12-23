package com.v4x1.tawba.ui

import android.content.Context
import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import com.v4x1.tawba.R
import com.v4x1.tawba.data.ClockFormat
import com.v4x1.tawba.domain.HijriDay
import com.v4x1.tawba.domain.Method
import com.v4x1.tawba.domain.Place
import com.v4x1.tawba.domain.Prayer
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** The language the app is currently shown in: "en", "fr" or "ar". */
@Composable
fun appLanguage(): String = LocalConfiguration.current.locales[0].language

// DateTimeFormatter writes the digits 0-9 in every language unless told otherwise.

fun use24Hour(context: Context, format: ClockFormat): Boolean = when (format) {
    ClockFormat.SYSTEM -> DateFormat.is24HourFormat(context)
    ClockFormat.H12 -> false
    ClockFormat.H24 -> true
}

@Composable
fun rememberTimeFormatter(format: ClockFormat): DateTimeFormatter {
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    val use24 = use24Hour(context, format)
    return DateTimeFormatter.ofPattern(if (use24) "HH:mm" else "h:mm a", locale)
}

fun DateTimeFormatter.time(instant: Instant, zone: ZoneId): String = format(instant.atZone(zone))

/** Remaining time as hours and minutes ("1:12") and seconds (":05"), always left to right. */
fun countdown(from: Instant, to: Instant): Pair<String, String> {
    val seconds = Duration.between(from, to).seconds.coerceAtLeast(0)
    val main = String.format(Locale.ROOT, "%d:%02d", seconds / 3600, seconds / 60 % 60)
    val small = String.format(Locale.ROOT, ":%02d", seconds % 60)
    return main to small
}

@Composable
fun hijriText(day: HijriDay): String {
    val months = stringArrayResource(R.array.hijri_months)
    return stringResource(
        R.string.hijri_date,
        day.day.toString(),
        months[(day.month - 1).coerceIn(0, 11)],
        day.year.toString(),
    )
}

fun prayerName(prayer: Prayer, friday: Boolean): Int = when (prayer) {
    Prayer.FAJR -> R.string.prayer_fajr
    Prayer.SUNRISE -> R.string.prayer_sunrise
    Prayer.DHUHR -> if (friday) R.string.prayer_jumuah else R.string.prayer_dhuhr
    Prayer.ASR -> R.string.prayer_asr
    Prayer.MAGHRIB -> R.string.prayer_maghrib
    Prayer.ISHA -> R.string.prayer_isha
}

fun arabicPrayerName(prayer: Prayer, friday: Boolean): Int = when (prayer) {
    Prayer.FAJR -> R.string.arabic_fajr
    Prayer.SUNRISE -> R.string.arabic_sunrise
    Prayer.DHUHR -> if (friday) R.string.arabic_jumuah else R.string.arabic_dhuhr
    Prayer.ASR -> R.string.arabic_asr
    Prayer.MAGHRIB -> R.string.arabic_maghrib
    Prayer.ISHA -> R.string.arabic_isha
}

fun methodName(method: Method): Int = when (method) {
    Method.TUNISIA -> R.string.method_tunisia
    Method.ALGERIA -> R.string.method_algeria
    Method.MOROCCO -> R.string.method_morocco
    Method.EGYPT -> R.string.method_egypt
    Method.UMM_AL_QURA -> R.string.method_umm_al_qura
    Method.MUSLIM_WORLD_LEAGUE -> R.string.method_mwl
    Method.CUSTOM -> R.string.method_custom
}

fun Place.displayName(language: String): String = if (language == "ar" && nameAr.isNotEmpty()) nameAr else name

/** Country name in the app language. Jerusalem is shown without one. */
fun Place.countryName(language: String): String =
    if (name.endsWith("Jerusalem")) "" else Locale(language, country).getDisplayCountry(Locale(language))

/** The translated name of an event from events.json, or null for an unknown id. */
fun eventName(id: String): Int? = when (id) {
    "new_year" -> R.string.event_new_year
    "tasua" -> R.string.event_tasua
    "ashura" -> R.string.event_ashura
    "mawlid" -> R.string.event_mawlid
    "isra" -> R.string.event_isra
    "mid_shaban" -> R.string.event_mid_shaban
    "ramadan" -> R.string.event_ramadan
    "qadr" -> R.string.event_qadr
    "eid_fitr" -> R.string.event_eid_fitr
    "dhul_hijjah" -> R.string.event_dhul_hijjah
    "arafah" -> R.string.event_arafah
    "eid_adha" -> R.string.event_eid_adha
    "tashriq" -> R.string.event_tashriq
    else -> null
}

/** The Arabic name of an event, shown beside the translated one. */
fun arabicEventName(id: String): Int? = when (id) {
    "new_year" -> R.string.arabic_event_new_year
    "tasua" -> R.string.arabic_event_tasua
    "ashura" -> R.string.arabic_event_ashura
    "mawlid" -> R.string.arabic_event_mawlid
    "isra" -> R.string.arabic_event_isra
    "mid_shaban" -> R.string.arabic_event_mid_shaban
    "ramadan" -> R.string.arabic_event_ramadan
    "qadr" -> R.string.arabic_event_qadr
    "eid_fitr" -> R.string.arabic_event_eid_fitr
    "dhul_hijjah" -> R.string.arabic_event_dhul_hijjah
    "arafah" -> R.string.arabic_event_arafah
    "eid_adha" -> R.string.arabic_event_eid_adha
    "tashriq" -> R.string.arabic_event_tashriq
    else -> null
}
