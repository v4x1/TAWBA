package com.v4x1.tawba

import android.content.Context
import android.content.Intent
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.core.os.LocaleListCompat
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppTest {
    @get:Rule val compose = createEmptyComposeRule()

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
    fun bottomBarOpensEachTab() {
        launch().use {
            compose.onNodeWithText("Tasbih").performClick()
            compose.onNodeWithText("Tap or swipe the beads to count").assertIsDisplayed()
            compose.onNodeWithText("Adhkar").performClick()
            compose.onNodeWithText("Search adhkar").assertIsDisplayed()
            compose.onNodeWithText("Calendar").performClick()
            compose.onNodeWithText("Today").assertIsDisplayed()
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
