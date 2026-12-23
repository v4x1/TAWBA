package com.v4x1.tawba

import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.widget.FrameLayout
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.v4x1.tawba.data.PlaceRepository
import com.v4x1.tawba.data.SettingsRepository
import com.v4x1.tawba.widget.buildNowWidget
import com.v4x1.tawba.widget.buildWidget
import dagger.hilt.android.AndroidEntryPoint
import java.time.Instant
import javax.inject.Inject
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Draws the home screen widget inside the app, at the size of 4 × 2 cells. */
@AndroidEntryPoint
class WidgetPreviewActivity : AppCompatActivity() {
    @Inject lateinit var places: PlaceRepository
    @Inject lateinit var settings: SettingsRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val frame = FrameLayout(this).apply { setBackgroundColor(Color.GRAY) }
        setContentView(frame)
        lifecycleScope.launch {
            val localized = ContextCompat.getContextForLanguage(this@WidgetPreviewActivity)
            val preview = intent.getStringExtra("preview") ?: "all"
            val widget = if (preview == "now") {
                buildNowWidget(localized, places.active.first(), settings.settings.first(), Instant.now())
            } else {
                buildWidget(localized, places.active.first(), settings.settings.first(), Instant.now())
            }
            val view = widget.views.apply(localized, frame)
            val density = resources.displayMetrics.density
            val (wDp, hDp) = if (preview == "now") 160 to 160 else 320 to 120
            frame.addView(
                view,
                FrameLayout.LayoutParams((wDp * density).toInt(), (hDp * density).toInt(), Gravity.CENTER),
            )
        }
    }
}
