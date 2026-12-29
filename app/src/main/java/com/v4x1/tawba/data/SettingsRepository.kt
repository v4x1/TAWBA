package com.v4x1.tawba.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.IOException
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.v4x1.tawba.domain.Alert
import com.v4x1.tawba.domain.CalculationSettings
import com.v4x1.tawba.domain.HighLatitude
import com.v4x1.tawba.domain.Method
import com.v4x1.tawba.domain.Prayer
import com.v4x1.tawba.domain.ReminderSettings
import com.v4x1.tawba.domain.Tasbih
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import java.time.LocalTime
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

private val Context.settingsStore: DataStore<Preferences> by preferencesDataStore(
    name = "settings",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

enum class ClockFormat { SYSTEM, H12, H24 }

enum class ArabicTextSize(val sp: Int) { SMALL(22), MEDIUM(26), LARGE(30), EXTRA_LARGE(36) }

/** [count] is how often the chosen phrase was said in this round, from 0 to 33. */
data class TasbihState(val count: Int = 0, val dhikrId: String = "")

data class AppSettings(
    val calculation: CalculationSettings = CalculationSettings(),
    val activePlaceId: Long = 0,
    /** Country of the place for which the calculation method was last chosen. */
    val methodCountry: String? = null,
    val hijriAdjustment: Int = 0,
    val clockFormat: ClockFormat = ClockFormat.SYSTEM,
    val reminders: ReminderSettings = ReminderSettings(),
    val vibration: Boolean = true,
    val soundEffects: Boolean = true,
    val arabicTextSize: ArabicTextSize = ArabicTextSize.LARGE,
    val seasonalThemes: Boolean = true,
    /** The widgets' countdown in the app's font, which a small service has to keep redrawing. */
    val widgetAppFont: Boolean = true,
    val tasbih: TasbihState = TasbihState(),
)

private object Keys {
    val vibration = booleanPreferencesKey("vibration")
    val sounds = booleanPreferencesKey("sound_effects")
    val arabicSize = stringPreferencesKey("arabic_text_size")
    val seasonal = booleanPreferencesKey("seasonal_themes")
    val widgetAppFont = booleanPreferencesKey("widget_app_font")
    val onboarded = booleanPreferencesKey("onboarded")
    val adhkarDone = stringSetPreferencesKey("adhkar_done")
    val tasbihCount = intPreferencesKey("tasbih_count")
    val tasbihDhikr = stringPreferencesKey("tasbih_dhikr")
    val method = stringPreferencesKey("method")
    val methodCountry = stringPreferencesKey("method_country")
    val customFajr = doublePreferencesKey("custom_fajr")
    val customIsha = doublePreferencesKey("custom_isha")
    val hanafi = booleanPreferencesKey("hanafi_asr")
    val highLatitude = stringPreferencesKey("high_latitude")
    val activePlace = longPreferencesKey("active_place")
    val hijri = intPreferencesKey("hijri_adjustment")
    val clock = stringPreferencesKey("clock_format")
    val notifications = booleanPreferencesKey("notifications")
    val eventsBefore = booleanPreferencesKey("events_day_before")
    val eventsToday = booleanPreferencesKey("events_on_day")
    val eventMinute = intPreferencesKey("event_minute_of_day")
    val jumuah = booleanPreferencesKey("jumuah_reminder")
    val morningAdhkar = booleanPreferencesKey("morning_adhkar")
    val eveningAdhkar = booleanPreferencesKey("evening_adhkar")
    val mondayThursday = booleanPreferencesKey("monday_thursday")
    val shawwal = booleanPreferencesKey("shawwal_six")
    fun alert(prayer: Prayer) = stringPreferencesKey("alert_${prayer.name.lowercase()}")
    fun adjustment(prayer: Prayer) = intPreferencesKey("adjust_${prayer.name.lowercase()}")
}

private inline fun <reified T : Enum<T>> String?.toEnum(default: T): T =
    enumValues<T>().firstOrNull { it.name == this } ?: default

@Singleton
class SettingsRepository @Inject constructor(@ApplicationContext private val context: Context) {

    val settings: Flow<AppSettings> = context.settingsStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map(::read)
        .distinctUntilChanged()

    private fun read(p: Preferences) = AppSettings(
        calculation = CalculationSettings(
            method = p[Keys.method].toEnum(Method.TUNISIA),
            customFajr = p[Keys.customFajr] ?: 18.0,
            customIsha = p[Keys.customIsha] ?: 18.0,
            hanafiAsr = p[Keys.hanafi] ?: false,
            highLatitude = p[Keys.highLatitude].toEnum(HighLatitude.AUTOMATIC),
            adjustments = Prayer.entries.associateWith { p[Keys.adjustment(it)] ?: 0 },
        ),
        activePlaceId = p[Keys.activePlace] ?: 0,
        methodCountry = p[Keys.methodCountry],
        hijriAdjustment = p[Keys.hijri] ?: 0,
        clockFormat = p[Keys.clock].toEnum(ClockFormat.SYSTEM),
        vibration = p[Keys.vibration] ?: true,
        soundEffects = p[Keys.sounds] ?: true,
        arabicTextSize = p[Keys.arabicSize].toEnum(ArabicTextSize.LARGE),
        seasonalThemes = p[Keys.seasonal] ?: true,
        widgetAppFont = p[Keys.widgetAppFont] ?: true,
        tasbih = TasbihState(
            count = (p[Keys.tasbihCount] ?: 0).coerceIn(0, Tasbih.ROUND),
            dhikrId = p[Keys.tasbihDhikr].orEmpty(),
        ),
        reminders = ReminderSettings(
            enabled = p[Keys.notifications] ?: true,
            alerts = Prayer.entries.associateWith {
                p[Keys.alert(it)].toEnum(ReminderSettings.defaultAlert(it))
            },
            eventsDayBefore = p[Keys.eventsBefore] ?: true,
            eventsOnTheDay = p[Keys.eventsToday] ?: true,
            eventTime = LocalTime.ofSecondOfDay((p[Keys.eventMinute] ?: (20 * 60)).coerceIn(0, 1439) * 60L),
            jumuah = p[Keys.jumuah] ?: true,
            morningAdhkar = p[Keys.morningAdhkar] ?: false,
            eveningAdhkar = p[Keys.eveningAdhkar] ?: false,
            mondayThursday = p[Keys.mondayThursday] ?: false,
            shawwalSix = p[Keys.shawwal] ?: false,
        ),
    )

    private suspend fun edit(block: (MutablePreferences) -> Unit) {
        context.settingsStore.edit(block)
    }

    suspend fun setActivePlace(id: Long) = edit { it[Keys.activePlace] = id }

    suspend fun setMethod(method: Method, country: String? = null) = edit {
        it[Keys.method] = method.name
        if (country != null) it[Keys.methodCountry] = country
    }

    suspend fun setMethodCountry(country: String) = edit { it[Keys.methodCountry] = country }

    suspend fun setCustomAngles(fajr: Double, isha: Double) = edit {
        it[Keys.customFajr] = fajr.coerceIn(9.0, 24.0)
        it[Keys.customIsha] = isha.coerceIn(9.0, 24.0)
    }

    suspend fun setHanafiAsr(hanafi: Boolean) = edit { it[Keys.hanafi] = hanafi }

    suspend fun setHighLatitude(rule: HighLatitude) = edit { it[Keys.highLatitude] = rule.name }

    suspend fun setAdjustment(prayer: Prayer, minutes: Int) = edit {
        it[Keys.adjustment(prayer)] = minutes.coerceIn(-60, 60)
    }

    suspend fun setHijriAdjustment(days: Int) = edit { it[Keys.hijri] = days.coerceIn(-2, 2) }

    suspend fun setClockFormat(format: ClockFormat) = edit { it[Keys.clock] = format.name }

    suspend fun setNotifications(on: Boolean) = edit { it[Keys.notifications] = on }

    suspend fun setAlert(prayer: Prayer, alert: Alert) = edit { it[Keys.alert(prayer)] = alert.name }

    suspend fun setEventsDayBefore(on: Boolean) = edit { it[Keys.eventsBefore] = on }

    suspend fun setEventsOnTheDay(on: Boolean) = edit { it[Keys.eventsToday] = on }

    suspend fun setEventTime(minuteOfDay: Int) = edit { it[Keys.eventMinute] = minuteOfDay.coerceIn(0, 1439) }

    suspend fun setJumuahReminder(on: Boolean) = edit { it[Keys.jumuah] = on }

    suspend fun setMorningAdhkar(on: Boolean) = edit { it[Keys.morningAdhkar] = on }

    suspend fun setEveningAdhkar(on: Boolean) = edit { it[Keys.eveningAdhkar] = on }

    suspend fun setMondayThursday(on: Boolean) = edit { it[Keys.mondayThursday] = on }

    suspend fun setShawwalSix(on: Boolean) = edit { it[Keys.shawwal] = on }

    suspend fun setVibration(on: Boolean) = edit { it[Keys.vibration] = on }

    suspend fun setSoundEffects(on: Boolean) = edit { it[Keys.sounds] = on }

    suspend fun setArabicTextSize(size: ArabicTextSize) = edit { it[Keys.arabicSize] = size.name }

    suspend fun setSeasonalThemes(on: Boolean) = edit { it[Keys.seasonal] = on }

    suspend fun setWidgetAppFont(on: Boolean) = edit { it[Keys.widgetAppFont] = on }

    /** Each finished group of adhkar with the day it was last finished, as "category@epochDay". */
    val adhkarDone: Flow<Set<String>> get() = context.settingsStore.data.map { it[Keys.adhkarDone].orEmpty() }

    suspend fun markAdhkarDone(category: String, day: LocalDate) = edit { preferences ->
        val others = preferences[Keys.adhkarDone].orEmpty().filterNot { it.startsWith("$category@") }
        preferences[Keys.adhkarDone] = (others + "$category@${day.toEpochDay()}").toSet()
    }

    val onboarded: Flow<Boolean> get() = context.settingsStore.data.map { it[Keys.onboarded] ?: false }

    suspend fun setOnboarded() = edit { it[Keys.onboarded] = true }

    /** Counts one bead. After a full round the next phrase of [ids] starts. */
    suspend fun countBead(ids: List<String>) = edit {
        nextPhraseWhenFull(it, ids)
        it[Keys.tasbihCount] = (it[Keys.tasbihCount] ?: 0) + 1
    }

    /** Moves on to the next phrase if the round is full. */
    suspend fun finishRound(ids: List<String>) = edit { nextPhraseWhenFull(it, ids) }

    private fun nextPhraseWhenFull(p: MutablePreferences, ids: List<String>) {
        if ((p[Keys.tasbihCount] ?: 0) < Tasbih.ROUND) return
        p[Keys.tasbihDhikr] = Tasbih.step(ids, p[Keys.tasbihDhikr].orEmpty(), 1)
        p[Keys.tasbihCount] = 0
    }

    suspend fun setTasbihCount(count: Int) = edit { it[Keys.tasbihCount] = count.coerceIn(0, Tasbih.ROUND) }

    suspend fun setTasbihDhikr(id: String) = edit {
        it[Keys.tasbihDhikr] = id
        it[Keys.tasbihCount] = 0
    }

    /** Back to the defaults. Saved places and your own adhkar are kept. */
    suspend fun reset() = edit { preferences ->
        val keep = preferences[Keys.activePlace]
        preferences.clear()
        keep?.let { preferences[Keys.activePlace] = it }
        preferences[Keys.onboarded] = true
    }
}
