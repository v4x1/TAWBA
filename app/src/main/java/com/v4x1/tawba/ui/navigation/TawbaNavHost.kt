package com.v4x1.tawba.ui.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.navigation.NavBackStackEntry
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
private const val PAGE = 220

private fun AnimatedContentTransitionScope<NavBackStackEntry>.betweenTabs(): Boolean =
    listOf(initialState, targetState).all { entry -> Tab.entries.any { it.route == entry.destination.route } }

/** From the side the text ends on, so that it is mirrored in Arabic. */
private fun AnimatedContentTransitionScope<NavBackStackEntry>.pageIn(): EnterTransition =
    slideIntoContainer(SlideDirection.Start, tween(PAGE)) { it / 8 } + fadeIn(tween(PAGE))

private fun AnimatedContentTransitionScope<NavBackStackEntry>.pageOut(): ExitTransition =
    slideOutOfContainer(SlideDirection.End, tween(PAGE)) { it / 8 } + fadeOut(tween(PAGE))

/** A tab's screen ends above the bottom bar, which is [bar] high. */
@Composable
private fun TabScreen(bar: Dp, content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().padding(bottom = bar)) { content() }
}

/** A page without the bar still has to stay above the phone's own buttons. */
@Composable
private fun Page(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().navigationBarsPadding()) { content() }
}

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

    val hasBottomBar = Tab.entries.any { it.route == (route ?: start) }
    // The bar lies over the screens, so that opening or closing a page moves nothing on the one behind.
    var barHeight by remember { mutableIntStateOf(0) }
    val bar = with(LocalDensity.current) { barHeight.toDp() }

    var shortcutOpened by rememberSaveable { mutableStateOf(false) }

    val openLocation = { navController.navigate(LOCATION) { launchSingleTop = true } }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box {
            NavHost(
                navController = navController,
                startDestination = start,
                modifier = Modifier.fillMaxSize(),
                // Tabs change at once. A page slides a short way in over the other, and back out.
                enterTransition = { if (betweenTabs()) EnterTransition.None else pageIn() },
                exitTransition = { if (betweenTabs()) ExitTransition.None else fadeOut(tween(PAGE)) },
                popEnterTransition = { if (betweenTabs()) EnterTransition.None else fadeIn(tween(PAGE)) },
                popExitTransition = { if (betweenTabs()) ExitTransition.None else pageOut() },
                // The same for the back swipe; left unset, the page would shrink under the finger.
                predictivePopEnterTransition = {
                    if (betweenTabs()) EnterTransition.None else fadeIn(tween(PAGE))
                },
                predictivePopExitTransition = { if (betweenTabs()) ExitTransition.None else pageOut() },
            ) {
            composable(WELCOME) {
                Page {
                    WelcomeScreen(
                        onOpenLocation = openLocation,
                        onDone = {
                            navController.navigate(Tab.Prayer.route) { popUpTo(WELCOME) { inclusive = true } }
                        },
                    )
                }
            }
            composable(Tab.Prayer.route) {
                TabScreen(bar) {
                    PrayerScreen(
                        onOpenSettings = { navController.navigate(SETTINGS) { launchSingleTop = true } },
                        onOpenLocation = openLocation,
                        onOpenTimetable = { navController.navigate(TIMETABLE) { launchSingleTop = true } },
                    )
                }
            }
            composable(Tab.Qibla.route) { TabScreen(bar) { QiblaScreen(onOpenLocation = openLocation) } }
            composable(Tab.Tasbih.route) { TabScreen(bar) { TasbihScreen() } }
            composable(Tab.Adhkar.route) {
                TabScreen(bar) {
                    AdhkarScreen(
                        onOpen = { category, id ->
                            navController.navigate("$READER/$category?id=${id.orEmpty()}") { launchSingleTop = true }
                        },
                    )
                }
            }
            composable(
                route = "$READER/{category}?id={id}",
                arguments = listOf(
                    navArgument("category") { type = NavType.StringType },
                    navArgument("id") { defaultValue = "" },
                ),
            ) { backStack ->
                Page {
                    ReaderScreen(
                        category = backStack.arguments?.getString("category").orEmpty(),
                        startId = backStack.arguments?.getString("id"),
                        onBack = { navController.popBackStack() },
                    )
                }
            }
            composable(Tab.Calendar.route) { TabScreen(bar) { CalendarScreen() } }
            composable(SETTINGS) {
                Page { SettingsScreen(onBack = { navController.popBackStack() }, onOpenLocation = openLocation) }
            }
            composable(TIMETABLE) { Page { TimetableScreen(onBack = { navController.popBackStack() }) } }
            composable(LOCATION) { Page { LocationScreen(onDone = { navController.popBackStack() }) } }
            }
            // The bar fades with the page, so that it does not jump in over a page that is leaving.
            AnimatedVisibility(
                visible = hasBottomBar,
                modifier = Modifier.align(Alignment.BottomCenter),
                enter = fadeIn(tween(PAGE)),
                exit = fadeOut(tween(PAGE)),
            ) {
                BottomBar(
                    current = Tab.entries.find { it.route == (route ?: start) },
                    onSelect = { tab ->
                        navController.navigate(tab.route) {
                            popUpTo(Tab.Prayer.route) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    modifier = Modifier.onSizeChanged { barHeight = it.height },
                )
            }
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
