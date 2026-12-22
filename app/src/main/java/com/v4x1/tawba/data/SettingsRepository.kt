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
import androidx.datastore.preferences.preferencesDataStore
import com.v4x1.tawba.domain.Alert
import com.v4x1.tawba.domain.CalculationSettings
import com.v4x1.tawba.domain.HighLatitude
import com.v4x1.tawba.domain.Method
import com.v4x1.tawba.domain.Prayer
import com.v4x1.tawba.domain.ReminderSettings
import dagger.hilt.android.qualifiers.ApplicationContext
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

data class AppSettings(
    val calculation: CalculationSettings = CalculationSettings(),
    val activePlaceId: Long = 0,
    /** Country of the place for which the calculation method was last chosen. */
    val methodCountry: String? = null,
    val hijriAdjustment: Int = 0,
    val clockFormat: ClockFormat = ClockFormat.SYSTEM,
    val reminders: ReminderSettings = ReminderSettings(),
)

private object Keys {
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
}
