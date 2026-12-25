package com.v4x1.tawba

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.RemoteViews
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.v4x1.tawba.data.Dua
import com.v4x1.tawba.data.DuaRepository
import com.v4x1.tawba.data.EventRepository
import com.v4x1.tawba.data.PlaceRepository
import com.v4x1.tawba.data.SettingsRepository
import com.v4x1.tawba.domain.Place
import com.v4x1.tawba.domain.Prayer
import com.v4x1.tawba.domain.PrayerCalculator
import com.v4x1.tawba.widget.WidgetData
import com.v4x1.tawba.widget.WidgetKind
import com.v4x1.tawba.widget.dua
import com.v4x1.tawba.widget.hijri
import com.v4x1.tawba.widget.now
import com.v4x1.tawba.widget.prayers
import com.v4x1.tawba.widget.sunPath
import dagger.hilt.android.AndroidEntryPoint
import java.io.File
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * For screenshots and for the pictures of the widget list. Without extras it shows the square
 * widget at ten moments of today. Extras: "gallery" (a language) shows the other four widgets,
 * "stretched" the square ones made wider, "scaled" the countdown on home screens that do not
 * draw at the app's scale,
 * "previews" writes the widget-list pictures to files, "pin" (a WidgetKind) asks the home screen
 * to add that widget.
 */
@AndroidEntryPoint
class WidgetPreviewActivity : AppCompatActivity() {
    @Inject lateinit var places: PlaceRepository
    @Inject lateinit var settings: SettingsRepository
    @Inject lateinit var events: EventRepository
    @Inject lateinit var duas: DuaRepository

    private val density get() = resources.displayMetrics.density

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        intent.getStringExtra("pin")?.let { kind ->
            getSystemService(AppWidgetManager::class.java)
                .requestPinAppWidget(ComponentName(this, WidgetKind.valueOf(kind).provider), null, null)
            return
        }
        lifecycleScope.launch {
            val gallery = intent.getStringExtra("gallery")
            when {
                intent.getBooleanExtra("previews", false) -> writePreviews()
                intent.getBooleanExtra("stretched", false) -> showStretched()
                intent.getBooleanExtra("scaled", false) -> showScaled()
                gallery != null -> showGallery(gallery)
                else -> showStates()
            }
        }
    }

    private fun grid(columns: Int): GridLayout {
        val grid = GridLayout(this).apply { columnCount = columns }
        val frame = FrameLayout(this).apply {
            setBackgroundColor(Color.rgb(96, 96, 104))
            addView(grid, FrameLayout.LayoutParams(-2, -2, Gravity.CENTER))
        }
        setContentView(frame)
        return grid
    }

    private fun GridLayout.put(views: RemoteViews, width: Int, height: Int) {
        // A home screen uses plain views; the activity would swap in its AppCompat ones.
        addView(
            views.apply(applicationContext, this),
            GridLayout.LayoutParams().apply {
                this.width = (width * density).toInt()
                this.height = (height * density).toInt()
                val gap = (5 * density).toInt()
                setMargins(gap, gap, gap, gap)
            },
        )
    }

    private suspend fun showStates() {
        val grid = grid(2)
        val place = places.active.first() ?: return
        val current = settings.settings.first()
        val after = after(place)
        val own = ContextCompat.getContextForLanguage(this)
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
        moments.forEach { (context, now) ->
            val data = WidgetData(context, place, current, now, events.events)
            grid.put(data.now(150f, 150f), 150, 150)
        }
    }

    private suspend fun showGallery(language: String) {
        val grid = grid(1)
        val place = places.active.first() ?: return
        val now = after(place)(Prayer.ASR, 40)
        val data = WidgetData(localized(language), place, settings.settings.first(), now, events.events)
        grid.put(data.prayers(360f, 176f), 360, 176)
        grid.put(data.sunPath(360f, 176f), 360, 176)
        grid.put(data.dua(0, duas.duas.firstOrNull(), duas.duas.isNotEmpty(), 360f, 176f), 360, 176)
        grid.put(data.hijri(170f, 170f), 170, 170)
    }

    /** The square widgets as they are when stretched sideways. */
    private suspend fun showStretched() {
        val grid = grid(1)
        val place = places.active.first() ?: return
        val current = settings.settings.first()
        val now = after(place)(Prayer.ASR, 72)
        listOf("en", "ar").forEach { language ->
            val data = WidgetData(localized(language), place, current, now, events.events)
            // Given more height than it takes, as two tall rows of a home screen would.
            grid.put(data.now(360f, 215f), 360, 190)
            grid.put(data.hijri(360f, 215f), 360, 190)
        }
    }

    /**
     * The app works out a widget of 170 dp at its own scale; some phones then show it at another.
     * The seconds have to stay seconds on all of these.
     */
    private suspend fun showScaled() {
        val grid = grid(2)
        val place = places.active.first() ?: return
        val now = after(place)(Prayer.ASR, 72)
        val data = WidgetData(localized("en"), place, settings.settings.first(), now, events.events)
        // Screen density, text size and room, each as a factor of what the app expects.
        listOf(
            Triple(1f, 1f, 1f),
            Triple(1.25f, 1f, 1f),
            Triple(0.8f, 1f, 1f),
            Triple(1f, 1.3f, 1f),
            Triple(1f, 1f, 0.85f),
            Triple(1f, 1f, 1.2f),
        ).forEach { (zoom, text, room) ->
            val configuration = Configuration(resources.configuration)
            configuration.densityDpi = (configuration.densityDpi * zoom).toInt()
            configuration.fontScale = text
            val screen = createConfigurationContext(configuration)
            val side = (170 * room * screen.resources.displayMetrics.density).toInt()
            grid.addView(
                data.now(170f, 170f).apply(screen, grid),
                GridLayout.LayoutParams().apply {
                    width = side
                    height = side
                    val gap = (4 * density).toInt()
                    setMargins(gap, gap, gap, gap)
                },
            )
        }
    }

    /** One picture for each widget and language, with an example on it. */
    private suspend fun writePreviews() {
        val current = settings.settings.first()
        val place = Place(
            name = "Tunis", nameAr = "تونس", country = "TN",
            latitude = 36.8190, longitude = 10.1658, zoneId = "Africa/Tunis",
        )
        val after = after(place)
        val folder = File(filesDir, "previews").apply { mkdirs() }
        listOf("en", "ar", "fr").forEach { language ->
            val context = localized(language)
            // Each widget at another time of day, so that they are easy to tell apart.
            fun data(prayer: Prayer, minutes: Long) =
                WidgetData(context, place, current, after(prayer, minutes), events.events)
            // Never a made-up dua: the picture only says where the dua will be.
            val sample = Dua(
                "preview",
                context.getString(R.string.widget_dua_sample),
                context.getString(R.string.widget_dua_sample_source),
            )
            val pictures = mapOf(
                "now" to (data(Prayer.ASR, 72).now(170f, 170f) to 170),
                "prayers" to (data(Prayer.DHUHR, 20).prayers(340f, 170f) to 340),
                "sun" to (data(Prayer.ASR, 40).sunPath(340f, 170f) to 340),
                "dua" to (data(Prayer.ISHA, 30).dua(0, sample, true, 340f, 170f) to 340),
                "hijri" to (data(Prayer.MAGHRIB, 9).hijri(170f, 170f) to 170),
            )
            pictures.forEach { (name, picture) ->
                save(picture.first, picture.second, 170, File(folder, "widget-preview-$language-$name.png"))
            }
        }
        File(folder, "done").createNewFile()
    }

    private fun save(views: RemoteViews, width: Int, height: Int, file: File) {
        val view = views.apply(applicationContext, FrameLayout(applicationContext))
        val wide = (width * density).toInt()
        val tall = (height * density).toInt()
        view.measure(
            View.MeasureSpec.makeMeasureSpec(wide, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(tall, View.MeasureSpec.EXACTLY),
        )
        view.layout(0, 0, wide, tall)
        val bitmap = Bitmap.createBitmap(wide, tall, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    /** Moments of today at [place], counted from a prayer. */
    private fun after(place: Place): (Prayer, Long) -> Instant {
        val date = Instant.now().atZone(ZoneId.of(place.zoneId)).toLocalDate()
        val today = requireNotNull(PrayerCalculator.calculate(place, date, com.v4x1.tawba.data.AppSettings().calculation))
        return { prayer, minutes -> today.at(prayer).plus(Duration.ofMinutes(minutes)) }
    }

    private fun localized(language: String): Context {
        val configuration = Configuration(resources.configuration)
        configuration.setLocale(Locale(language))
        return createConfigurationContext(configuration)
    }
}
