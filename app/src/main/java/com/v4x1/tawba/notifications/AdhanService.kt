package com.v4x1.tawba.notifications

import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.v4x1.tawba.R
import com.v4x1.tawba.ui.AppLanguage

private const val ACTION_STOP = "com.v4x1.tawba.STOP_ADHAN"
private const val EXTRA_TITLE = "title"
private const val EXTRA_TEXT = "text"
private const val NOTIFICATION_ID = 1

/** Plays the full adhan with a Stop button. */
class AdhanService : Service() {
    private var player: MediaPlayer? = null
    private var focus: AudioFocusRequest? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent == null || intent.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        val localized = AppLanguage.context(this)
        Channels.create(localized)
        val stop = PendingIntent.getService(
            this,
            1,
            Intent(this, AdhanService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = localized
            .baseNotification(
                Channels.ADHAN,
                intent.getStringExtra(EXTRA_TITLE).orEmpty(),
                intent.getStringExtra(EXTRA_TEXT).orEmpty(),
            )
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setDeleteIntent(stop)
            .addAction(0, localized.getString(R.string.action_stop), stop)
            .build()
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
        } else {
            0
        }
        try {
            ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, type)
        } catch (_: RuntimeException) {
            stopSelf()
            return START_NOT_STICKY
        }
        play()
        return START_NOT_STICKY
    }

    private fun play() {
        release()
        val audio = getSystemService(AudioManager::class.java) ?: return stopSelf()
        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()
        val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
            .setAudioAttributes(attributes)
            .setOnAudioFocusChangeListener { change ->
                if (change == AudioManager.AUDIOFOCUS_LOSS || change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) {
                    stopSelf()
                }
            }
            .build()
        focus = request
        audio.requestAudioFocus(request)

        val media = MediaPlayer()
        player = media
        playing = true
        try {
            val file = adhanAsset(this) ?: return stopSelf()
            assets.openFd(file).use { media.setDataSource(it.fileDescriptor, it.startOffset, it.length) }
            media.setAudioAttributes(attributes)
            media.setWakeMode(this, PowerManager.PARTIAL_WAKE_LOCK)
            // The notification stays after the adhan has finished.
            media.setOnCompletionListener { finish() }
            media.setOnErrorListener { _, _, _ -> finish(); true }
            media.prepare()
            media.start()
        } catch (_: Exception) {
            finish()
        }
    }

    private fun finish() {
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_DETACH)
        stopSelf()
    }

    private fun release() {
        playing = false
        player?.release()
        player = null
        focus?.let { getSystemService(AudioManager::class.java)?.abandonAudioFocusRequest(it) }
        focus = null
    }

    override fun onDestroy() {
        release()
        super.onDestroy()
    }

    companion object {
        /** True while the adhan is audible, so that no sound effect plays over it. */
        @Volatile
        var playing = false
            private set

        /** The adhan recording, if one has been added to the app's assets. */
        fun adhanAsset(context: Context): String? =
            listOf("adhan.mp3", "adhan.ogg", "adhan.m4a", "adhan.wav")
                .firstOrNull { name -> context.assets.list("")?.contains(name) == true }

        /**
         * Starts the adhan. Returns false when it should not or cannot play: no recording, the phone
         * is silent or vibrating, a call is going on, or Android refuses the service.
         */
        fun start(context: Context, title: String, text: String): Boolean {
            if (adhanAsset(context) == null) return false
            val audio = context.getSystemService(AudioManager::class.java) ?: return false
            if (audio.ringerMode != AudioManager.RINGER_MODE_NORMAL || audio.mode != AudioManager.MODE_NORMAL) {
                return false
            }
            return runCatching {
                ContextCompat.startForegroundService(
                    context,
                    Intent(context, AdhanService::class.java)
                        .putExtra(EXTRA_TITLE, title)
                        .putExtra(EXTRA_TEXT, text),
                )
            }.isSuccess
        }
    }
}
