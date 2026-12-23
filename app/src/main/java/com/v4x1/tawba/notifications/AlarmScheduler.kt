package com.v4x1.tawba.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import com.v4x1.tawba.data.EventRepository
import com.v4x1.tawba.data.PlaceRepository
import com.v4x1.tawba.data.SettingsRepository
import com.v4x1.tawba.domain.AlarmPlanner
import com.v4x1.tawba.domain.PlannedAlarm
import com.v4x1.tawba.domain.ReminderKind
import com.v4x1.tawba.widget.WidgetUpdater
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Clock
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private const val SCHEME = "tawba-alarm"
private const val REFRESH = "refresh"

const val EXTRA_KIND = "kind"
const val EXTRA_PRAYER = "prayer"
const val EXTRA_EVENT = "event"
const val EXTRA_AT = "at"

/**
 * Keeps the next four days of reminders registered with Android. Call [reschedule] whenever anything
 * that affects them changes; it first removes what it scheduled before.
 */
@Singleton
class AlarmScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val places: PlaceRepository,
    private val settings: SettingsRepository,
    private val events: EventRepository,
    private val clock: Clock,
    private val widget: WidgetUpdater,
) {
    private val lock = Mutex()
    private val manager = context.getSystemService(AlarmManager::class.java)
    private val store = context.getSharedPreferences("alarms", Context.MODE_PRIVATE)

    fun canBeExact(): Boolean = manager != null &&
        (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || manager.canScheduleExactAlarms())

    suspend fun reschedule() = lock.withLock {
        val alarmManager = manager ?: return@withLock
        store.getStringSet("keys", emptySet()).orEmpty().forEach { key ->
            pending(key, null, PendingIntent.FLAG_NO_CREATE)?.let {
                alarmManager.cancel(it)
                it.cancel()
            }
        }

        val place = places.active.first()
        val current = settings.settings.first()
        val now = clock.instant()
        val planned = if (place == null) {
            emptyList()
        } else {
            val zone = runCatching { ZoneId.of(place.zoneId) }.getOrDefault(ZoneId.systemDefault())
            AlarmPlanner.plan(
                now, place, zone, current.calculation, current.reminders, events.events, current.hijriAdjustment,
            )
        }
        planned.forEach(::schedule)

        // Queue more days shortly after every midnight, even if the app is never opened.
        val zone = ZoneId.systemDefault()
        val midnight = now.atZone(zone).toLocalDate().plusDays(1).atTime(0, 5).atZone(zone).toInstant()
        pending(REFRESH, Intent(), PendingIntent.FLAG_UPDATE_CURRENT)?.let {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, midnight.toEpochMilli(), it)
        }

        store.edit().putStringSet("keys", planned.map { it.key }.toSet()).apply()
        // Everything that changes the reminders also changes what the widget shows.
        runCatching { widget.update() }
    }

    private fun schedule(alarm: PlannedAlarm) {
        val extras = Intent()
            .putExtra(EXTRA_KIND, alarm.kind.name)
            .putExtra(EXTRA_PRAYER, alarm.prayer?.name)
            .putExtra(EXTRA_EVENT, alarm.eventId)
            .putExtra(EXTRA_AT, alarm.at.toEpochMilli())
        val operation = pending(alarm.key, extras, PendingIntent.FLAG_UPDATE_CURRENT) ?: return
        val at = alarm.at.toEpochMilli()
        val alarmManager = manager ?: return
        try {
            when {
                !canBeExact() -> alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, operation)
                alarm.kind == ReminderKind.PRAYER ->
                    alarmManager.setAlarmClock(AlarmManager.AlarmClockInfo(at, context.openAppIntent()), operation)
                else -> alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, operation)
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, operation)
        }
    }

    private fun pending(key: String, extras: Intent?, flag: Int): PendingIntent? {
        val intent = Intent(context, AlarmReceiver::class.java)
            // The address makes every reminder a distinct alarm.
            .setData(Uri.fromParts(SCHEME, key, null))
        extras?.let { intent.putExtras(it) }
        return PendingIntent.getBroadcast(context, 0, intent, flag or PendingIntent.FLAG_IMMUTABLE)
    }
}
