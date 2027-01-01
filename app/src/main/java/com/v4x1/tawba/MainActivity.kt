package com.v4x1.tawba

import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.v4x1.tawba.data.CityRepository
import com.v4x1.tawba.data.PlaceRepository
import com.v4x1.tawba.domain.Season
import com.v4x1.tawba.ui.AppLanguage
import com.v4x1.tawba.ui.AppViewModel
import com.v4x1.tawba.ui.navigation.Tab
import com.v4x1.tawba.ui.navigation.TawbaNavHost
import com.v4x1.tawba.ui.theme.TawbaTheme
import com.v4x1.tawba.ui.theme.paletteFor
import com.v4x1.tawba.widget.WidgetUpdater
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {
    @Inject lateinit var cities: CityRepository
    @Inject lateinit var places: PlaceRepository
    @Inject lateinit var widget: WidgetUpdater

    private val app: AppViewModel by viewModels()

    override fun onStart() {
        super.onStart()
        // The activity restarts after a change of app language, which the widget must follow.
        lifecycleScope.launch { runCatching { widget.update() } }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        AppLanguage.applyDefault()
        // The splash stays until the saved settings are read, so no wrong screen flashes by.
        splash.setKeepOnScreenCondition { app.state.value == null }
        // Lets the screenshot tests of debug builds skip the welcome steps or show a season.
        val skipWelcome = BuildConfig.DEBUG && intent.getBooleanExtra("skip_welcome", false)
        val forcedSeason = if (BuildConfig.DEBUG) {
            Season.entries.firstOrNull { it.name == intent.getStringExtra("season") }
        } else {
            null
        }
        // Set by the shortcuts that appear when the app icon is held.
        val shortcut = intent.getStringExtra("open_tab")?.takeIf { tab -> Tab.entries.any { it.route == tab } }
        // The app is always dark, so the system bar icons are always light.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        // Lets the screenshot tests of debug builds open a given tab.
        val startTab = if (BuildConfig.DEBUG) intent.getStringExtra("tab") else null
        // Lets the screenshot tests of debug builds show the sky of an hour, given as "18:30".
        val skyMinute = if (BuildConfig.DEBUG) {
            intent.getStringExtra("sky")?.split(":")?.mapNotNull(String::toIntOrNull)
                ?.takeIf { it.size == 2 }?.let { (hour, minute) -> hour * 60 + minute }
        } else {
            null
        }
        // Lets the screenshot tests of debug builds start with a city already chosen.
        val demoCity = if (BuildConfig.DEBUG) intent.getStringExtra("city") else null
        if (demoCity != null) {
            lifecycleScope.launch { cities.search(demoCity).firstOrNull()?.let { places.select(it) } }
        }
        setContent {
            val state by app.state.collectAsStateWithLifecycle()
            val ready = state ?: return@setContent
            TawbaTheme(paletteFor(forcedSeason ?: ready.season)) {
                TawbaNavHost(
                    startTab = startTab,
                    needsWelcome = !ready.onboarded && !skipWelcome,
                    shortcut = shortcut,
                    skyMinute = skyMinute,
                )
            }
        }
    }
}
