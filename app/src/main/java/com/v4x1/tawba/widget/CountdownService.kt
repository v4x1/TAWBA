package com.v4x1.tawba.widget

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.v4x1.tawba.R
import com.v4x1.tawba.notifications.openAppIntent
import com.v4x1.tawba.ui.AppLanguage
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

private const val CHANNEL = "widget_countdown"
private const val NOTIFICATION_ID = 7_001

/**
 * Redraws the widgets at every minute and the moment the screen comes on, so that a countdown drawn
 * in the app's font is never behind. Android only tells a running app about these, and only lets
 * one keep running that shows a notification. It runs while a countdown widget is on the home
 * screen and the setting is on.
 */
class CountdownService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val updater by lazy {
        EntryPointAccessors.fromApplication(applicationContext, WidgetEntryPoint::class.java).updater()
    }

    private val ticks = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = redraw()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        ContextCompat.registerReceiver(this, ticks, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // The notification has to be up within seconds of the start.
        val shown = runCatching {
            val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            } else {
                0
            }
            ServiceCompat.startForeground(this, NOTIFICATION_ID, notification(), type)
        }.isSuccess
        if (!shown) {
            stopSelf()
            return START_NOT_STICKY
        }
        running = true
        redraw()
        // Android starts it again if it had to be closed for lack of memory.
        return START_STICKY
    }

    override fun onDestroy() {
        running = false
        unregisterReceiver(ticks)
        super.onDestroy()
    }

    private fun redraw() {
        scope.launch { runCatching { updater.update() } }
    }

    private fun notification(): android.app.Notification {
        val text = AppLanguage.context(this)
        // Low: no sound and no icon in the status bar.
        val channel = NotificationChannel(
            CHANNEL,
            text.getString(R.string.channel_countdown),
            NotificationManager.IMPORTANCE_LOW,
        )
        channel.setShowBadge(false)
        getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        return NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(0xFFF09A5C.toInt())
            .setContentTitle(text.getString(R.string.countdown_notice_title))
            .setContentText(text.getString(R.string.countdown_notice_text))
            .setStyle(NotificationCompat.BigTextStyle().bigText(text.getString(R.string.countdown_notice_text)))
            .setContentIntent(openAppIntent())
            .setOngoing(true)
            .setShowWhen(false)
            .build()
    }

    companion object {
        /** Whether the countdowns are being redrawn, so that they may be drawn as pictures. */
        @Volatile
        @Volatile
        var running = false
            private set

        fun start(context: Context) {
            runCatching {
                ContextCompat.startForegroundService(context, Intent(context, CountdownService::class.java))
            }
        }

        fun stop(context: Context) {
            if (running) context.stopService(Intent(context, CountdownService::class.java))
        }
    }
}
