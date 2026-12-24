package com.v4x1.tawba

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.GridLayout
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.v4x1.tawba.data.PlaceRepository
import com.v4x1.tawba.data.SettingsRepository
import com.v4x1.tawba.domain.Prayer
import com.v4x1.tawba.domain.PrayerCalculator
import com.v4x1.tawba.widget.NowWidget
import com.v4x1.tawba.widget.nowState
import com.v4x1.tawba.widget.nowViews
import dagger.hilt.android.AndroidEntryPoint
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * For screenshots. It shows the square widget at ten moments of today, or, started with the
 * extra "pin", asks the home screen to add it.
 */
@AndroidEntryPoint
class WidgetPreviewActivity : AppCompatActivity() {
    @Inject lateinit var places: PlaceRepository
    @Inject lateinit var settings: SettingsRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (intent.getBooleanExtra("pin", false)) {
            getSystemService(AppWidgetManager::class.java)
                .requestPinAppWidget(ComponentName(this, NowWidget::class.java), null, null)
            return
        }
        val grid = GridLayout(this).apply { columnCount = 2 }
        val frame = FrameLayout(this).apply {
            setBackgroundColor(Color.rgb(96, 96, 104))
            addView(grid, FrameLayout.LayoutParams(-2, -2, Gravity.CENTER))
        }
        setContentView(frame)
        lifecycleScope.launch {
            val place = places.active.first() ?: return@launch
            val current = settings.settings.first()
            val zone = ZoneId.of(place.zoneId)
            val today = PrayerCalculator.calculate(place, Instant.now().atZone(zone).toLocalDate(), current.calculation)
                ?: return@launch
            fun after(prayer: Prayer, minutes: Long) = today.at(prayer).plus(Duration.ofMinutes(minutes))
            val own = ContextCompat.getContextForLanguage(this@WidgetPreviewActivity)
            val moments = listOf(
                own to after(Prayer.FAJR, 12),
                own to after(Prayer.SUNRISE, 95),
                own to after(Prayer.DHUHR, 20),
                own to after(Prayer.ASR, 72),
                own to after(Prayer.MAGHRIB, 9),
                own to after(Prayer.ISHA, 30),
                // Half-way from the afternoon colour to the sunset colour, and the violet of dawn.
                own to after(Prayer.MAGHRIB, -14),
                own to after(Prayer.FAJR, -14),
                localized("ar") to after(Prayer.ASR, 72),
                localized("fr") to after(Prayer.ASR, 72),
            )
            val size = 168
            val pixels = (size * resources.displayMetrics.density).toInt()
            moments.forEach { (context: Context, now: Instant) ->
                val state = nowState(context, place, current, now)
                // A home screen uses plain views; the activity would swap in its AppCompat ones.
                val view = nowViews(context, state, size.toFloat(), size.toFloat()).apply(applicationContext, grid)
                grid.addView(
                    view,
                    GridLayout.LayoutParams().apply {
                        width = pixels
                        height = pixels
                        val gap = (5 * resources.displayMetrics.density).toInt()
                        setMargins(gap, gap, gap, gap)
                    },
                )
            }
        }
    }

    private fun localized(language: String): Context {
        val configuration = Configuration(resources.configuration)
        configuration.setLocale(Locale(language))
        return createConfigurationContext(configuration)
    }
}
