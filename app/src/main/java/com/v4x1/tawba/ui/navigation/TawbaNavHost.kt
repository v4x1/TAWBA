package com.v4x1.tawba.ui.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.v4x1.tawba.R
import com.v4x1.tawba.ui.components.BottomBar
import com.v4x1.tawba.ui.screens.AdhkarScreen
import com.v4x1.tawba.ui.screens.CalendarScreen
import com.v4x1.tawba.ui.screens.LocationScreen
import com.v4x1.tawba.ui.screens.PrayerScreen
import com.v4x1.tawba.ui.screens.QiblaScreen
import com.v4x1.tawba.ui.screens.ReaderScreen
import com.v4x1.tawba.ui.screens.SettingsScreen
import com.v4x1.tawba.ui.screens.TasbihScreen
import com.v4x1.tawba.ui.screens.TimetableScreen
import com.v4x1.tawba.ui.screens.WelcomeScreen

enum class Tab(val route: String, @StringRes val label: Int, @DrawableRes val icon: Int) {
    Prayer("prayer", R.string.tab_prayer, R.drawable.ic_prayer),
    Qibla("qibla", R.string.tab_qibla, R.drawable.ic_qibla),
    Tasbih("tasbih", R.string.tab_tasbih, R.drawable.ic_tasbih),
    Adhkar("adhkar", R.string.tab_adhkar, R.drawable.ic_adhkar),
    Calendar("calendar", R.string.tab_calendar, R.drawable.ic_calendar),
}

private const val SETTINGS = "settings"
private const val LOCATION = "location"
private const val READER = "reader"
private const val WELCOME = "welcome"
private const val TIMETABLE = "timetable"

@Composable
fun TawbaNavHost(startTab: String? = null, needsWelcome: Boolean = false, shortcut: String? = null) {
    val navController = rememberNavController()
    val entry by navController.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    // Decided once: finishing the welcome steps must not rebuild the screens.
    val start = remember {
        startTab?.takeIf { s -> s == SETTINGS || s == LOCATION || s == TIMETABLE || Tab.entries.any { it.route == s } }
            ?: if (needsWelcome) WELCOME else Tab.Prayer.route
    }

    val hasBottomBar = route == null || Tab.entries.any { it.route == route }

    var shortcutOpened by rememberSaveable { mutableStateOf(false) }

    val openLocation = { navController.navigate(LOCATION) { launchSingleTop = true } }

    Scaffold(
        // Each screen handles the status bar itself, so the header art can sit behind it.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (hasBottomBar) {
                BottomBar(
                    current = Tab.entries.find { it.route == route },
                    onSelect = { tab ->
                        navController.navigate(tab.route) {
                            popUpTo(Tab.Prayer.route) { saveState = true }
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
            // Without the bottom bar, content must still stay above the phone's own buttons.
            modifier = Modifier
                .padding(padding)
                .then(if (hasBottomBar) Modifier else Modifier.navigationBarsPadding()),
            enterTransition = { fadeIn() },
            exitTransition = { fadeOut() },
        ) {
            composable(WELCOME) {
                WelcomeScreen(
                    onOpenLocation = openLocation,
                    onDone = {
                        navController.navigate(Tab.Prayer.route) { popUpTo(WELCOME) { inclusive = true } }
                    },
                )
            }
            composable(Tab.Prayer.route) {
                PrayerScreen(
                    onOpenSettings = { navController.navigate(SETTINGS) { launchSingleTop = true } },
                    onOpenLocation = openLocation,
                    onOpenTimetable = { navController.navigate(TIMETABLE) { launchSingleTop = true } },
                )
            }
            composable(Tab.Qibla.route) { QiblaScreen(onOpenLocation = openLocation) }
            composable(Tab.Tasbih.route) { TasbihScreen() }
            composable(Tab.Adhkar.route) {
                AdhkarScreen(
                    onOpen = { category, id ->
                        navController.navigate("$READER/$category?id=${id.orEmpty()}") { launchSingleTop = true }
                    },
                )
            }
            composable(
                route = "$READER/{category}?id={id}",
                arguments = listOf(
                    navArgument("category") { type = NavType.StringType },
                    navArgument("id") { defaultValue = "" },
                ),
            ) { backStack ->
                ReaderScreen(
                    category = backStack.arguments?.getString("category").orEmpty(),
                    startId = backStack.arguments?.getString("id"),
                    onBack = { navController.popBackStack() },
                )
            }
            composable(Tab.Calendar.route) { CalendarScreen() }
            composable(SETTINGS) {
                SettingsScreen(onBack = { navController.popBackStack() }, onOpenLocation = openLocation)
            }
            composable(TIMETABLE) { TimetableScreen(onBack = { navController.popBackStack() }) }
            composable(LOCATION) { LocationScreen(onDone = { navController.popBackStack() }) }
        }
        // Screenshot tests of debug builds may ask to open the reader directly. This runs after
        // NavHost, which has to set up the routes first.
        LaunchedEffect(Unit) {
            if (startTab?.startsWith("$READER/") == true) navController.navigate(startTab)
            // A shortcut opens its tab above the prayer screen, so that Back leads there.
            if (shortcut != null && !needsWelcome && !shortcutOpened) {
                shortcutOpened = true
                navController.navigate(shortcut) { launchSingleTop = true }
            }
        }
    }
}
