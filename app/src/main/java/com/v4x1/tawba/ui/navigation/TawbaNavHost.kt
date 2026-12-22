package com.v4x1.tawba.ui.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.v4x1.tawba.R
import com.v4x1.tawba.ui.components.BottomBar
import com.v4x1.tawba.ui.screens.LocationScreen
import com.v4x1.tawba.ui.screens.PlaceholderScreen
import com.v4x1.tawba.ui.screens.PrayerScreen
import com.v4x1.tawba.ui.screens.SettingsScreen

enum class Tab(val route: String, @StringRes val label: Int, @DrawableRes val icon: Int) {
    Prayer("prayer", R.string.tab_prayer, R.drawable.ic_prayer),
    Qibla("qibla", R.string.tab_qibla, R.drawable.ic_qibla),
    Tasbih("tasbih", R.string.tab_tasbih, R.drawable.ic_tasbih),
    Adhkar("adhkar", R.string.tab_adhkar, R.drawable.ic_adhkar),
    Calendar("calendar", R.string.tab_calendar, R.drawable.ic_calendar),
}

private const val SETTINGS = "settings"
private const val LOCATION = "location"

@Composable
fun TawbaNavHost(startTab: String? = null) {
    val navController = rememberNavController()
    val entry by navController.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val start = startTab?.takeIf { s -> s == SETTINGS || s == LOCATION || Tab.entries.any { it.route == s } }
        ?: Tab.Prayer.route

    val openLocation = { navController.navigate(LOCATION) { launchSingleTop = true } }

    Scaffold(
        // Each screen handles the status bar itself, so the header art can sit behind it.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (route != SETTINGS && route != LOCATION) {
                BottomBar(
                    current = Tab.entries.find { it.route == route },
                    onSelect = { tab ->
                        navController.navigate(tab.route) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                )
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = start,
            modifier = Modifier.padding(padding),
            enterTransition = { fadeIn() },
            exitTransition = { fadeOut() },
        ) {
            composable(Tab.Prayer.route) {
                PrayerScreen(
                    onOpenSettings = { navController.navigate(SETTINGS) { launchSingleTop = true } },
                    onOpenLocation = openLocation,
                )
            }
            composable(Tab.Qibla.route) { PlaceholderScreen(R.string.qibla_title, R.string.qibla_subtitle) }
            composable(Tab.Tasbih.route) { PlaceholderScreen(R.string.tasbih_title, R.string.tasbih_subtitle) }
            composable(Tab.Adhkar.route) { PlaceholderScreen(R.string.adhkar_title, R.string.adhkar_subtitle) }
            composable(Tab.Calendar.route) {
                PlaceholderScreen(R.string.calendar_title, R.string.calendar_subtitle)
            }
            composable(SETTINGS) {
                SettingsScreen(onBack = { navController.popBackStack() }, onOpenLocation = openLocation)
            }
            composable(LOCATION) { LocationScreen(onDone = { navController.popBackStack() }) }
        }
    }
}
