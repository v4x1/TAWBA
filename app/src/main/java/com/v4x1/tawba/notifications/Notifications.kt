package com.v4x1.tawba.notifications

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.v4x1.tawba.MainActivity
import com.v4x1.tawba.R

/** A channel's sound cannot change once created, so there is one channel per sound choice. */
object Channels {
    /** Silent: the adhan itself is played by [AdhanService]. */
    const val ADHAN = "prayer_adhan"
    const val BEEP = "prayer_beep"
    const val SILENT = "prayer_silent"
    const val EVENTS = "events"

    fun create(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        fun channel(id: String, name: Int, importance: Int, sound: Boolean) =
            NotificationChannel(id, context.getString(name), importance).apply {
                if (!sound) setSound(null, null)
            }
        manager.createNotificationChannels(
            listOf(
                channel(ADHAN, R.string.channel_adhan, NotificationManager.IMPORTANCE_HIGH, sound = false),
                channel(BEEP, R.string.channel_beep, NotificationManager.IMPORTANCE_HIGH, sound = true),
                channel(SILENT, R.string.channel_silent, NotificationManager.IMPORTANCE_LOW, sound = false),
                channel(EVENTS, R.string.channel_events, NotificationManager.IMPORTANCE_DEFAULT, sound = true),
            ),
        )
    }
}

fun Context.canPostNotifications(): Boolean {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
        PackageManager.PERMISSION_GRANTED
    ) {
        return false
    }
    return NotificationManagerCompat.from(this).areNotificationsEnabled()
}

fun Context.openAppIntent(): PendingIntent = PendingIntent.getActivity(
    this,
    0,
    Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
)

fun Context.baseNotification(channel: String, title: String, text: String): NotificationCompat.Builder =
    NotificationCompat.Builder(this, channel)
        .setSmallIcon(R.drawable.ic_notification)
        .setColor(0xFFF09A5C.toInt())
        .setContentTitle(title)
        .setContentText(text)
        .setStyle(NotificationCompat.BigTextStyle().bigText(text))
        .setContentIntent(openAppIntent())
        .setAutoCancel(true)
        .setVisibility(Notification.VISIBILITY_PUBLIC)

/** Does nothing, instead of failing, when the permission is missing. */
fun Context.post(id: Int, notification: Notification) {
    if (!canPostNotifications()) return
    try {
        NotificationManagerCompat.from(this).notify(id, notification)
    } catch (_: SecurityException) {
        // The permission was withdrawn between the check and the call.
    }
}
