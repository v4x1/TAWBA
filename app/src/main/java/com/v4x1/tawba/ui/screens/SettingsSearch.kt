package com.v4x1.tawba.ui.screens

import android.content.Context
import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.v4x1.tawba.R
import com.v4x1.tawba.domain.containsWords
import com.v4x1.tawba.domain.searchKey
import com.v4x1.tawba.domain.searchWords
import java.util.Locale

/**
 * Everything the settings search can lead to. [words] are texts of the item besides its name, and
 * [also] what people may type that is written nowhere in the app.
 */
enum class SettingsItem(
    /** Null for what sits on the first page of the settings itself. */
    val page: SettingsPage?,
    val title: Int,
    val words: List<Int> = emptyList(),
    val also: String = "",
    /** Only shown while notifications are on. */
    val needsNotifications: Boolean = false,
) {
    LANGUAGE(
        null,
        R.string.setting_language,
        listOf(R.string.language_ar, R.string.language_en, R.string.language_fr),
        "language langue لغة arabic english french arabe anglais français العربية الانجليزية الفرنسية",
    ),
    ALL_NOTIFICATIONS(
        SettingsPage.Notifications,
        R.string.setting_all_notifications,
        listOf(R.string.settings_notifications),
        "alerts reminders alertes rappels اشعارات تنبيهات تذكير",
    ),
    PRAYER_ALERTS(
        SettingsPage.Notifications,
        R.string.section_alerts,
        listOf(
            R.string.alert_adhan, R.string.alert_beep, R.string.alert_silent, R.string.alert_off,
            R.string.prayer_fajr, R.string.prayer_sunrise, R.string.prayer_dhuhr, R.string.prayer_asr,
            R.string.prayer_maghrib, R.string.prayer_isha,
        ),
        "adhan azan athan اذان صلاة prayer prière sound صوت son",
    ),
    MORNING(SettingsPage.Notifications, R.string.reminder_morning, also = "adhkar dhikr اذكار", needsNotifications = true),
    EVENING(SettingsPage.Notifications, R.string.reminder_evening, also = "adhkar dhikr اذكار", needsNotifications = true),
    JUMUAH(
        SettingsPage.Notifications,
        R.string.reminder_jumuah,
        also = "friday jumuah vendredi الجمعة",
        needsNotifications = true,
    ),
    MONDAY_THURSDAY(
        SettingsPage.Notifications,
        R.string.reminder_monday_thursday,
        also = "fasting fast jeûne jeûner صيام صوم",
        needsNotifications = true,
    ),
    SHAWWAL(
        SettingsPage.Notifications,
        R.string.reminder_shawwal,
        also = "fasting fast jeûne jeûner صيام صوم",
        needsNotifications = true,
    ),
    DAY_BEFORE(
        SettingsPage.Notifications,
        R.string.reminder_day_before,
        listOf(R.string.section_events),
        needsNotifications = true,
    ),
    EVENT_TIME(
        SettingsPage.Notifications,
        R.string.reminder_time,
        listOf(R.string.section_events),
        "time hour heure وقت ساعة",
        needsNotifications = true,
    ),
    ON_DAY(
        SettingsPage.Notifications,
        R.string.reminder_on_day,
        listOf(R.string.section_events),
        needsNotifications = true,
    ),
    TEST(SettingsPage.Notifications, R.string.test_notification, needsNotifications = true),
    LOCATION(
        SettingsPage.PrayerTimes,
        R.string.setting_location,
        listOf(R.string.search_city, R.string.action_choose_location),
        "city town ville مدينة gps position موقع",
    ),
    METHOD(
        SettingsPage.PrayerTimes,
        R.string.setting_method,
        listOf(
            R.string.method_tunisia, R.string.method_algeria, R.string.method_morocco, R.string.method_egypt,
            R.string.method_umm_al_qura, R.string.method_mwl, R.string.method_custom,
            R.string.setting_fajr_angle, R.string.setting_isha_angle,
        ),
        "calculation calcul حساب الصلاة prayer times",
    ),
    ASR(
        SettingsPage.PrayerTimes,
        R.string.setting_asr,
        listOf(R.string.asr_standard, R.string.asr_hanafi),
        "asr madhhab حنفي مذهب العصر",
    ),
    HIJRI(
        SettingsPage.PrayerTimes,
        R.string.setting_hijri,
        listOf(R.string.section_calendar),
        "date hijri islamic تاريخ هجري",
    ),
    HIGH_LATITUDE(
        SettingsPage.PrayerTimes,
        R.string.setting_high_latitude,
        listOf(
            R.string.latitude_automatic, R.string.latitude_middle,
            R.string.latitude_seventh, R.string.latitude_angle,
        ),
    ),
    ADJUST(
        SettingsPage.PrayerTimes,
        R.string.setting_adjust,
        also = "minutes correction offset دقائق تعديل",
    ),
    CLOCK(
        SettingsPage.App,
        R.string.setting_clock,
        listOf(R.string.clock_system, R.string.clock_24, R.string.clock_12),
        "time format 12h 24h heure horloge ساعة وقت",
    ),
    TEXT_SIZE(
        SettingsPage.App,
        R.string.setting_text_size,
        listOf(R.string.size_small, R.string.size_medium, R.string.size_large, R.string.size_extra_large),
        "font size police taille حجم خط كتابة",
    ),
    SEASONAL(
        SettingsPage.App,
        R.string.setting_seasonal,
        also = "theme thème colors colours couleurs ramadan eid aïd رمضان العيد الوان مظهر",
    ),
    VIBRATION(
        SettingsPage.App,
        R.string.setting_vibration,
        listOf(R.string.section_sound),
        "vibration vibrate haptic vibreur اهتزاز رج",
    ),
    SOUNDS(SettingsPage.App, R.string.setting_sounds, listOf(R.string.section_sound), "sound audio son صوت"),
    WIDGET_FONT(
        SettingsPage.App,
        R.string.setting_widget_font,
        listOf(R.string.section_widgets),
        "widget ويدجت الشاشة الرئيسية home screen écran accueil",
    ),
    ABOUT(
        SettingsPage.About,
        R.string.section_about,
        also = "version privacy confidentialité اصدار خصوصية",
    ),
    RESET(
        SettingsPage.About,
        R.string.setting_reset,
        also = "reset erase delete effacer supprimer réinitialiser حذف مسح اعادة",
    ),
}

private val Languages = listOf("ar", "en", "fr")

/** For each item, everything it can be found by, in all three languages of the app. */
private class SearchIndex(context: Context) {
    private val names = HashMap<SettingsItem, String>()
    private val everything = HashMap<SettingsItem, String>()

    init {
        val languages = Languages.map { code ->
            val configuration = Configuration(context.resources.configuration)
            configuration.setLocale(Locale.forLanguageTag(code))
            context.createConfigurationContext(configuration)
        }
        SettingsItem.entries.forEach { item ->
            val name = languages.joinToString(" ") { it.getString(item.title) }
            val words = languages.joinToString(" ") { language -> item.words.joinToString(" ") { language.getString(it) } }
            names[item] = name.searchKey()
            everything[item] = "$name $words ${item.also}".searchKey()
        }
    }

    /** The items that [query] may mean, those with it in their name first. */
    fun find(query: String): List<SettingsItem> {
        val words = searchWords(query)
        return SettingsItem.entries
            .filter { containsWords(everything.getValue(it), words) }
            .sortedBy { if (containsWords(names.getValue(it), words)) 0 else 1 }
    }
}

/** What the words typed lead to, whatever the language they are typed in. */
@Composable
fun rememberSettingsSearch(): (String) -> List<SettingsItem> {
    val context = LocalContext.current
    val index = remember(context) { SearchIndex(context) }
    return index::find
}
