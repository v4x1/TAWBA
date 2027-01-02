package com.v4x1.tawba

import android.Manifest
import android.app.LocaleManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import android.widget.FrameLayout
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.core.os.LocaleListCompat
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.v4x1.tawba.data.AppSettings
import com.v4x1.tawba.data.Dua
import com.v4x1.tawba.data.EventRepository
import com.v4x1.tawba.data.TasbihRepository
import com.v4x1.tawba.domain.Place
import com.v4x1.tawba.widget.WidgetData
import com.v4x1.tawba.widget.dua
import com.v4x1.tawba.widget.hijri
import com.v4x1.tawba.widget.now
import com.v4x1.tawba.widget.prayers
import com.v4x1.tawba.widget.sunPath
import java.time.Instant
import java.util.Locale
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppTest {
    @get:Rule val compose = createEmptyComposeRule()

    /** The app starts in Arabic; these tests read English. */
    @Before
    fun chooseEnglish() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val context = ApplicationProvider.getApplicationContext<Context>()
            context.getSystemService(LocaleManager::class.java).applicationLocales = LocaleList.forLanguageTags("en")
        }
    }

    private fun launch(tab: String = "prayer") = ActivityScenario.launch<MainActivity>(
        Intent(ApplicationProvider.getApplicationContext<Context>(), MainActivity::class.java)
            .putExtra("skip_welcome", true)
            .putExtra("tab", tab)
            .putExtra("city", "Tunis"),
    )

    private fun waitForTag(tag: String) = compose.waitUntil(15_000) {
        compose.onAllNodesWithTag(tag, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
    }

    @Test
    fun firstSetupNeedsOneTap() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            instrumentation.uiAutomation.grantRuntimePermission(
                instrumentation.targetContext.packageName,
                Manifest.permission.POST_NOTIFICATIONS,
            )
        }
        ActivityScenario.launch<MainActivity>(
            Intent(ApplicationProvider.getApplicationContext<Context>(), MainActivity::class.java),
        ).use {
            compose.waitUntil(15_000) { compose.onAllNodesWithText("Start").fetchSemanticsNodes().isNotEmpty() }
            compose.onNodeWithText("Start").performScrollTo().performClick()
            waitForTag("time-FAJR")
        }
    }

    /** A tab of the bar: a page waiting beside the one shown may carry the same word as its title. */
    private fun tab(name: String) = compose.onNode(hasText(name) and hasClickAction())

    @Test
    fun bottomBarOpensEachTab() {
        launch().use {
            tab("Tasbih").performClick()
            compose.onNodeWithText("Tap anywhere or swipe the beads to count").assertIsDisplayed()
            tab("Adhkar").performClick()
            compose.onNodeWithText("Your day").assertIsDisplayed()
            tab("Calendar").performClick()
            compose.onNodeWithText("Today").assertIsDisplayed()
        }
    }

    @Test
    fun monthlyTimesOpenFromThePrayerScreen() {
        launch().use {
            waitForTag("time-FAJR")
            compose.onNodeWithText("Monthly times").performScrollTo().performClick()
            waitForTag("today-row")
        }
    }

    /** Applying the views fails if a widget uses something a home screen cannot show. */
    @Test
    fun widgetsDrawInEveryLanguage() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val tunis = Place(
            name = "Tunis", nameAr = "تونس", country = "TN",
            latitude = 36.8190, longitude = 10.1658, zoneId = "Africa/Tunis",
        )
        val events = EventRepository(context).events
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            listOf("en", "fr", "ar").forEach { language ->
                val configuration = Configuration(context.resources.configuration)
                configuration.setLocale(Locale(language))
                val localized = context.createConfigurationContext(configuration)
                listOf(tunis, null).forEach { place ->
                    val data = WidgetData(localized, place, AppSettings(), Instant.now(), events)
                    assertTrue((data.day == null) == (place == null))
                    val dua = Dua("test", "نص تجريبي", "مصدر تجريبي")
                    listOf(
                        data.now(180f, 180f),
                        data.prayers(360f, 180f),
                        data.sunPath(360f, 180f),
                        data.dua(1, dua, true, 360f, 180f),
                        data.dua(1, null, false, 360f, 180f),
                        data.hijri(180f, 180f),
                    ).forEach { it.apply(localized, FrameLayout(localized)) }
                }
            }
        }
    }

    @Test
    fun tasbihCountsOneBead() {
        launch("tasbih").use {
            compose.waitUntil(15_000) {
                compose.onAllNodesWithContentDescription("0 of 33").fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithContentDescription("0 of 33").performClick()
            compose.waitUntil(15_000) {
                compose.onAllNodesWithContentDescription("1 of 33").fetchSemanticsNodes().isNotEmpty()
            }
        }
    }

    @Test
    fun aFingerMovesBetweenPhrasesAndTabs() {
        val total = TasbihRepository(ApplicationProvider.getApplicationContext<Context>()).dhikr.size
        fun waitForText(text: String) = compose.waitUntil(15_000) {
            compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
        // The pages beside the one shown are there too: a tab has changed once its words are in view.
        fun waitToSee(text: String) = compose.waitUntil(15_000) { compose.onNodeWithText(text).isDisplayed() }
        launch("tasbih").use {
            waitForText("1 / $total")
            compose.onNodeWithTag("tasbih-phrases").performTouchInput { swipeLeft() }
            waitForText("2 / $total")
            compose.onNodeWithTag("tasbih-phrases").performTouchInput { swipeRight() }
            waitForText("1 / $total")
            // Past the first phrase comes the last one, on the same tab.
            compose.onNodeWithTag("tasbih-phrases").performTouchInput { swipeRight() }
            waitForText("$total / $total")
            compose.onNodeWithTag("tasbih-phrases").performTouchInput { swipeLeft() }
            waitForText("1 / $total")
            // Elsewhere on the screen the finger changes the tab.
            compose.onNodeWithText("Tap anywhere or swipe the beads to count").performTouchInput { swipeLeft() }
            waitToSee("Your day")
            compose.onNodeWithText("Your day").performTouchInput {
                down(centerLeft)
                moveBy(Offset(700f, 0f), delayMillis = 100)
                up()
            }
            waitToSee("Tap anywhere or swipe the beads to count")
        }
    }

    @Test
    fun settingsAreFoundInAnyLanguage() {
        launch("settings").use {
            compose.waitUntil(15_000) {
                compose.onAllNodesWithTag("settings-search").fetchSemanticsNodes().isNotEmpty()
            }
            // Arabic typed while the app is in English.
            compose.onNodeWithTag("settings-search").performTextInput("اهتزاز")
            compose.waitUntil(15_000) { compose.onAllNodesWithText("Vibration").fetchSemanticsNodes().isNotEmpty() }
            compose.onNodeWithText("Vibration").performClick()
            compose.waitUntil(15_000) { compose.onAllNodesWithText("Sound effects").fetchSemanticsNodes().isNotEmpty() }
        }
    }

    @Test
    fun arabicPrayerListKeepsNamesOnTheLeft() {
        launch().use { scenario ->
            scenario.onActivity {
                AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags("ar"))
            }
            compose.waitUntil(15_000) {
                compose.onAllNodesWithTag("time-FAJR", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() &&
                    compose.onAllNodesWithContentDescription("الإعدادات").fetchSemanticsNodes().isNotEmpty()
            }
            waitForTag("name-FAJR")
            val name = compose.onNodeWithTag("name-FAJR", useUnmergedTree = true).fetchSemanticsNode()
            val time = compose.onNodeWithTag("time-FAJR", useUnmergedTree = true).fetchSemanticsNode()
            assertTrue(name.boundsInRoot.left < time.boundsInRoot.left)
            scenario.onActivity {
                AppCompatDelegate.setApplicationLocales(LocaleListCompat.getEmptyLocaleList())
            }
        }
    }
}
