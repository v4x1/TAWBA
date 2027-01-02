package com.v4x1.tawba.ui.navigation

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.v4x1.tawba.R
import com.v4x1.tawba.domain.SkyTimes
import com.v4x1.tawba.ui.components.BottomBar
import com.v4x1.tawba.ui.components.Jump
import com.v4x1.tawba.ui.components.LocalHeavens
import com.v4x1.tawba.ui.components.LocalTabSlot
import com.v4x1.tawba.ui.components.TabSky
import com.v4x1.tawba.ui.components.TabSkyBackdrop
import com.v4x1.tawba.ui.components.TabSlot
import com.v4x1.tawba.ui.components.heavensAt
import com.v4x1.tawba.ui.screens.AdhkarScreen
import com.v4x1.tawba.ui.screens.CalendarScreen
import com.v4x1.tawba.ui.screens.LocationScreen
import com.v4x1.tawba.ui.screens.PrayerScreen
import com.v4x1.tawba.ui.screens.QiblaScreen
import com.v4x1.tawba.ui.screens.ReaderScreen
import com.v4x1.tawba.ui.screens.SettingsItem
import com.v4x1.tawba.ui.screens.SettingsPage
import com.v4x1.tawba.ui.screens.SettingsPageScreen
import com.v4x1.tawba.ui.screens.SettingsScreen
import com.v4x1.tawba.ui.screens.SkyViewModel
import com.v4x1.tawba.ui.screens.TasbihScreen
import com.v4x1.tawba.ui.screens.TimetableScreen
import com.v4x1.tawba.ui.screens.WelcomeScreen
import com.v4x1.tawba.ui.theme.LocalSeason
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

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

/** The five tabs lie side by side in one destination. */
private const val TABS = "tabs"

/** From the side the text ends on, so that it is mirrored in Arabic. */
private fun AnimatedContentTransitionScope<NavBackStackEntry>.pageIn(): EnterTransition =
    slideIntoContainer(SlideDirection.Start, tween(PAGE)) { it / 8 } + fadeIn(tween(PAGE))

private fun AnimatedContentTransitionScope<NavBackStackEntry>.pageOut(): ExitTransition =
    slideOutOfContainer(SlideDirection.End, tween(PAGE)) { it / 8 } + fadeOut(tween(PAGE))

/** The tabs, side by side: a finger moves from one to the next. Each ends above the bottom bar, which is [bar] high. */
@Composable
private fun Tabs(
    pager: PagerState,
    sky: TabSky,
    bar: Dp,
    onBack: () -> Unit,
    modifier: Modifier,
    onOpenSettings: () -> Unit,
    onOpenLocation: () -> Unit,
    onOpenTimetable: () -> Unit,
    onOpenReader: (String, String?) -> Unit,
) {
    // Back leads to the prayer screen before it leaves the app.
    BackHandler(enabled = pager.currentPage != Tab.Prayer.ordinal, onBack = onBack)
    val palette = LocalSeason.current
    Box(
        modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(palette.backgroundTop, palette.backgroundBottom))),
    ) {
        // The pages are see-through at the top: the sky stays while a finger moves them over it.
        TabSkyBackdrop(sky, pager)
        // Every page is built before a finger reaches for it: building one in the middle of a swipe held
        // the screen for a moment, with half of the old page still on it. They are built one at a time
        // once the first page is up, so that the app opens no slower.
        var ready by remember { mutableIntStateOf(0) }
        LaunchedEffect(Unit) {
            while (ready < Tab.entries.lastIndex) {
                delay(350)
                ready++
            }
        }
        HorizontalPager(state = pager, modifier = Modifier.fillMaxSize(), beyondViewportPageCount = ready) { page ->
            CompositionLocalProvider(LocalTabSlot provides remember(page) { TabSlot(sky, page) }) {
                Box(Modifier.fillMaxSize().padding(bottom = bar)) {
                    when (Tab.entries[page]) {
                        Tab.Prayer -> PrayerScreen(
                            onOpenSettings = onOpenSettings,
                            onOpenLocation = onOpenLocation,
                            onOpenTimetable = onOpenTimetable,
                        )
                        Tab.Qibla -> QiblaScreen(onOpenLocation = onOpenLocation, shown = pager.currentPage == page)
                        Tab.Tasbih -> TasbihScreen()
                        Tab.Adhkar -> AdhkarScreen(onOpen = onOpenReader)
                        Tab.Calendar -> CalendarScreen()
                    }
                }
            }
        }
    }
}

/** A page without the bar still has to stay above the phone's own buttons. */
@Composable
private fun Page(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().navigationBarsPadding()) { content() }
}

@Composable
fun TawbaNavHost(
    startTab: String? = null,
    needsWelcome: Boolean = false,
    shortcut: String? = null,
    /** Lets the screenshot tests of debug builds show the sky of another minute of the day. */
    skyMinute: Int? = null,
    skyViewModel: SkyViewModel = hiltViewModel(),
) {
    val navController = rememberNavController()
    val entry by navController.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    // Decided once: finishing the welcome steps must not rebuild the screens.
    val start = remember {
        startTab?.takeIf { s -> s == SETTINGS || s == LOCATION || s == TIMETABLE }
            ?: if (needsWelcome && Tab.entries.none { it.route == startTab }) WELCOME else TABS
    }
    // A shortcut opens on its own tab; Back leads from there to the prayer screen.
    val firstTab = remember {
        val wanted = startTab ?: shortcut?.takeIf { !needsWelcome }
        Tab.entries.find { it.route == wanted } ?: Tab.Prayer
    }
    val pager = rememberPagerState(initialPage = firstTab.ordinal) { Tab.entries.size }
    val scope = rememberCoroutineScope()
    val sky = remember { TabSky(openPage = Tab.Prayer.ordinal) }
    var turning by remember { mutableStateOf<Job?>(null) }
    var jump by remember { mutableStateOf<Jump?>(null) }
    // A tap does not slide past the tabs between: the sky changes its size to the new page's.
    val goTo: (Tab) -> Unit = { tab ->
        jump = Jump(tab.ordinal)
        turning?.cancel()
        turning = scope.launch {
            if (tab.ordinal == pager.currentPage) sky.settle() else sky.turnTo(pager, tab.ordinal)
        }
    }
    val now by skyViewModel.heavens.collectAsStateWithLifecycle()
    val heavens = remember(now, skyMinute) {
        if (skyMinute == null) {
            now
        } else {
            val zone = ZoneId.systemDefault()
            heavensAt(LocalDate.now(zone).atStartOfDay(zone).plusMinutes(skyMinute.toLong()).toInstant(), zone, SkyTimes())
        }
    }

    val hasBottomBar = (route ?: start) == TABS
    // The bar lies over the screens, so that opening or closing a page moves nothing on the one behind.
    var barHeight by remember { mutableIntStateOf(0) }
    val bar = with(LocalDensity.current) { barHeight.toDp() }

    val openLocation = { navController.navigate(LOCATION) { launchSingleTop = true } }

    CompositionLocalProvider(LocalHeavens provides heavens) {
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box {
            NavHost(
                navController = navController,
                startDestination = start,
                modifier = Modifier.fillMaxSize(),
                // A page slides a short way in over the other, and back out.
                enterTransition = { pageIn() },
                exitTransition = { fadeOut(tween(PAGE)) },
                popEnterTransition = { fadeIn(tween(PAGE)) },
                popExitTransition = { pageOut() },
                // The same for the back swipe; left unset, the page would shrink under the finger.
                predictivePopEnterTransition = { fadeIn(tween(PAGE)) },
                predictivePopExitTransition = { pageOut() },
            ) {
            composable(WELCOME) {
                Page {
                    WelcomeScreen(
                        onOpenLocation = openLocation,
                        onDone = {
                            navController.navigate(TABS) { popUpTo(WELCOME) { inclusive = true } }
                        },
                    )
                }
            }
            composable(TABS) {
                Tabs(
                    pager = pager,
                    sky = sky,
                    bar = bar,
                    onBack = { goTo(Tab.Prayer) },
                    modifier = Modifier,
                    onOpenSettings = { navController.navigate(SETTINGS) { launchSingleTop = true } },
                    onOpenLocation = openLocation,
                    onOpenTimetable = { navController.navigate(TIMETABLE) { launchSingleTop = true } },
                    onOpenReader = { category, id ->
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
                Page {
                    ReaderScreen(
                        category = backStack.arguments?.getString("category").orEmpty(),
                        startId = backStack.arguments?.getString("id"),
                        onBack = { navController.popBackStack() },
                    )
                }
            }
            composable(SETTINGS) {
                Page {
                    SettingsScreen(
                        onBack = { navController.popBackStack() },
                        onOpen = { page, item ->
                            val show = item?.name.orEmpty()
                            navController.navigate("$SETTINGS/${page.route}?show=$show") { launchSingleTop = true }
                        },
                    )
                }
            }
            composable(
                route = "$SETTINGS/{page}?show={show}",
                arguments = listOf(
                    navArgument("page") { type = NavType.StringType },
                    navArgument("show") { defaultValue = "" },
                ),
            ) { backStack ->
                Page {
                    SettingsPageScreen(
                        page = SettingsPage.of(backStack.arguments?.getString("page")),
                        item = SettingsItem.entries.find { it.name == backStack.arguments?.getString("show") },
                        onBack = { navController.popBackStack() },
                        onOpenLocation = openLocation,
                    )
                }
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
                    pager = pager,
                    jump = jump,
                    onSelect = goTo,
                    modifier = Modifier.onSizeChanged { barHeight = it.height },
                )
            }
        }
        // Screenshot tests of debug builds may ask to open a page directly. This runs after
        // NavHost, which has to set up the routes first.
        LaunchedEffect(Unit) {
            if (startTab?.startsWith("$READER/") == true || startTab?.startsWith("$SETTINGS/") == true) {
                navController.navigate(startTab)
            }
        }
    }
    }
}
