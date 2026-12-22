package com.v4x1.tawba.data

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import android.os.VibrationEffect
import android.os.Vibrator
import com.v4x1.tawba.R
import com.v4x1.tawba.notifications.AdhanService
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

enum class Cue(val sound: Int, val milliseconds: Long) {
    BEAD(R.raw.bead, 25),
    TARGET(R.raw.target, 180),
    ALIGNED(R.raw.aligned, 80),
}

/** Short sounds and vibrations for the tasbih and the compass. */
@Singleton
class Feedback @Inject constructor(@ApplicationContext private val context: Context) {
    private val audio = context.getSystemService(AudioManager::class.java)

    @Suppress("DEPRECATION") // VibratorManager only adds multi-motor control, which is not needed.
    private val vibrator = context.getSystemService(Vibrator::class.java)

    private val pool: SoundPool = SoundPool.Builder()
        .setMaxStreams(4)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .build()

    // Loaded once, so that playing has no delay.
    private val sounds = Cue.entries.associateWith { pool.load(context, it.sound, 1) }

    fun play(cue: Cue, sound: Boolean, vibration: Boolean) {
        if (vibration && vibrator?.hasVibrator() == true) {
            vibrator.vibrate(VibrationEffect.createOneShot(cue.milliseconds, VibrationEffect.DEFAULT_AMPLITUDE))
        }
        // Silent and vibrate modes, calls and the adhan come first.
        val quiet = audio == null ||
            audio.ringerMode != AudioManager.RINGER_MODE_NORMAL ||
            audio.mode != AudioManager.MODE_NORMAL ||
            AdhanService.playing
        if (sound && !quiet) sounds[cue]?.let { pool.play(it, 1f, 1f, 1, 0, 1f) }
    }
}
