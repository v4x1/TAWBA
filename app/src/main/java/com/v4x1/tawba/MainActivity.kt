package com.v4x1.tawba

import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.v4x1.tawba.ui.navigation.TawbaNavHost
import com.v4x1.tawba.ui.theme.TawbaTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {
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
        setContent {
            TawbaTheme {
                TawbaNavHost(startTab)
            }
        }
    }
}
