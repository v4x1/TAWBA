package com.v4x1.tawba.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.v4x1.tawba.R
import com.v4x1.tawba.data.PlaceRepository
import com.v4x1.tawba.data.SettingsRepository
import com.v4x1.tawba.domain.Alert
import com.v4x1.tawba.data.ClockFormat
import com.v4x1.tawba.domain.JUMUAH_LEAD_SECONDS
import com.v4x1.tawba.domain.Prayer
import com.v4x1.tawba.domain.ReminderKind
import com.v4x1.tawba.ui.eventName
import com.v4x1.tawba.ui.prayerName
import com.v4x1.tawba.ui.use24Hour
import dagger.hilt.android.AndroidEntryPoint
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** A reminder older than this is dropped, for example after the phone was switched off. */
private const val STALE_AFTER_MS = 15 * 60 * 1000L

internal fun BroadcastReceiver.inBackground(block: suspend () -> Unit) {
    val result = goAsync()
    CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
        try {
            runCatching { block() }
        } finally {
            result.finish()
        }
    }
}

@AndroidEntryPoint
class AlarmReceiver : BroadcastReceiver() {
    @Inject lateinit var scheduler: AlarmScheduler
    @Inject lateinit var settings: SettingsRepository
    @Inject lateinit var places: PlaceRepository

    override fun onReceive(context: Context, intent: Intent) = inBackground {
        val kind = ReminderKind.entries.firstOrNull { it.name == intent.getStringExtra(EXTRA_KIND) }
        val at = intent.getLongExtra(EXTRA_AT, 0)
        if (kind != null && System.currentTimeMillis() - at < STALE_AFTER_MS) {
            show(context, kind, intent, Instant.ofEpochMilli(at))
        }
        // Every alarm, and the nightly refresh, tops the queue up again.
        scheduler.reschedule()
    }

    private suspend fun show(context: Context, kind: ReminderKind, intent: Intent, at: Instant) {
        // Before Android 13 the chosen app language must be applied by hand outside activities.
        val localized = ContextCompat.getContextForLanguage(context)
        Channels.create(localized)
        val current = settings.settings.first()
        val id = intent.data?.schemeSpecificPart.hashCode()

        if (kind == ReminderKind.PRAYER) {
            val prayer = Prayer.entries.firstOrNull { it.name == intent.getStringExtra(EXTRA_PRAYER) } ?: return
            val place = places.active.first() ?: return
            val zone = runCatching { ZoneId.of(place.zoneId) }.getOrDefault(ZoneId.systemDefault())
            val friday = at.atZone(zone).dayOfWeek == DayOfWeek.FRIDAY
            val time = clockTime(context, localized, current.clockFormat, at, zone)
            val name = localized.getString(prayerName(prayer, friday))
            val title = localized.getString(R.string.notify_prayer_title, name, time)
            val text = localized.getString(
                if (prayer == Prayer.SUNRISE) R.string.notify_sunrise_text else R.string.notify_prayer_text,
                name,
            )
            when (current.reminders.alert(prayer)) {
                Alert.OFF -> return
                Alert.SILENT -> context.post(id, localized.baseNotification(Channels.SILENT, title, text).build())
                Alert.BEEP -> context.post(id, localized.baseNotification(Channels.BEEP, title, text).build())
                Alert.ADHAN ->
                    if (!AdhanService.start(context, title, text)) {
                        context.post(id, localized.baseNotification(Channels.BEEP, title, text).build())
                    }
            }
            return
        }

        val event = intent.getStringExtra(EXTRA_EVENT)?.let(::eventName)?.let(localized::getString)
        if (kind == ReminderKind.JUMUAH) {
            val place = places.active.first() ?: return
            val zone = runCatching { ZoneId.of(place.zoneId) }.getOrDefault(ZoneId.systemDefault())
            val prayerAt = at.plusSeconds(JUMUAH_LEAD_SECONDS)
            // What is left now: the alarm may come a little late.
            val minutes = (Duration.between(Instant.now(), prayerAt).seconds + 30) / 60
            if (minutes <= 0) return
            val title = localized.getString(R.string.notify_jumuah_title, minutes.toString())
            val text = localized.getString(
                R.string.notify_jumuah,
                clockTime(context, localized, current.clockFormat, prayerAt, zone),
            )
            context.post(id, localized.baseNotification(Channels.EVENTS, title, text).build())
            return
        }

        val (title, text) = when (kind) {
            ReminderKind.EVENT_TOMORROW -> localized.getString(R.string.notify_tomorrow, event ?: return) to
                localized.getString(R.string.notify_expected)
            ReminderKind.EVENT_TODAY -> localized.getString(R.string.notify_today, event ?: return) to
                localized.getString(R.string.notify_expected)
            ReminderKind.MORNING_ADHKAR -> localized.getString(R.string.category_morning) to
                localized.getString(R.string.notify_adhkar)
            ReminderKind.EVENING_ADHKAR -> localized.getString(R.string.category_evening) to
                localized.getString(R.string.notify_adhkar)
            ReminderKind.FAST_TOMORROW -> localized.getString(R.string.reminder_monday_thursday) to
                localized.getString(R.string.notify_fast)
            ReminderKind.SHAWWAL_SIX -> localized.getString(R.string.reminder_shawwal) to
                localized.getString(R.string.notify_shawwal)
            ReminderKind.ZAKAT_AL_FITR -> localized.getString(R.string.zakat_title) to
                localized.getString(R.string.zakat_text)
            ReminderKind.TAKBIR -> localized.getString(R.string.takbir_title) to
                localized.getString(R.string.takbir_text)
            ReminderKind.PRAYER, ReminderKind.JUMUAH -> return
        }
        context.post(id, localized.baseNotification(Channels.EVENTS, title, text).build())
    }

    private fun clockTime(
        context: Context,
        localized: Context,
        format: ClockFormat,
        at: Instant,
        zone: ZoneId,
    ): String = DateTimeFormatter
        .ofPattern(if (use24Hour(context, format)) "HH:mm" else "h:mm a", localized.resources.configuration.locales[0])
        .format(at.atZone(zone))
}

/** Alarms are lost on reboot and must be recalculated after a time or app change. */
@AndroidEntryPoint
class SystemReceiver : BroadcastReceiver() {
    @Inject lateinit var scheduler: AlarmScheduler

    private val handled = setOf(
        Intent.ACTION_BOOT_COMPLETED,
        Intent.ACTION_MY_PACKAGE_REPLACED,
        Intent.ACTION_TIME_CHANGED,
        Intent.ACTION_TIMEZONE_CHANGED,
        Intent.ACTION_LOCALE_CHANGED,
        "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED",
    )

    override fun onReceive(context: Context, intent: Intent) {
        // Nothing is played here: after a reboot the alarms are only set again.
        if (intent.action in handled) inBackground { scheduler.reschedule() }
    }
}
