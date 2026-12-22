package com.v4x1.tawba

import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import com.v4x1.tawba.data.CityRepository
import com.v4x1.tawba.data.PlaceRepository
import com.v4x1.tawba.ui.navigation.TawbaNavHost
import com.v4x1.tawba.ui.theme.TawbaTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {
    @Inject lateinit var cities: CityRepository
    @Inject lateinit var places: PlaceRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        // The app is always dark, so the system bar icons are always light.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        // Lets the screenshot tests of debug builds open a given tab.
        val startTab = if (BuildConfig.DEBUG) intent.getStringExtra("tab") else null
        // Lets the screenshot tests of debug builds start with a city already chosen.
        val demoCity = if (BuildConfig.DEBUG) intent.getStringExtra("city") else null
        if (demoCity != null) {
            lifecycleScope.launch { cities.search(demoCity).firstOrNull()?.let { places.select(it) } }
        }
        setContent {
            TawbaTheme {
                TawbaNavHost(startTab)
            }
        }
    }
}
