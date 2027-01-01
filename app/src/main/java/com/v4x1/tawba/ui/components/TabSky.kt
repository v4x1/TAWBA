package com.v4x1.tawba.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import kotlin.math.roundToInt
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/** Which of the five pages a screen is, and the sky it shares with the others. */
class TabSlot(val sky: TabSky, val page: Int)

val LocalTabSlot = compositionLocalOf<TabSlot?> { null }

/**
 * The one sky behind the five tabs. It takes the height of the page in front and follows that page's
 * scrolling. A swipe carries it from one height to the next; a tap on the bar lets it spring to the
 * new height, after which the page's own things rise into place.
 */
@Stable
class TabSky(
    /** The page with nothing written in the top middle of its header. */
    private val openPage: Int,
) {
    private val heights = mutableStateMapOf<Int, Int>()
    private val scrolls = mutableStateMapOf<Int, ScrollState>()
    private val progress = Animatable(1f)
    private val reveal = Animatable(1f)
    private var fromHeight by mutableFloatStateOf(0f)
    private var fromShift by mutableFloatStateOf(0f)
    private var fromOpen by mutableFloatStateOf(0f)
    private var arriving by mutableIntStateOf(-1)

    fun measured(page: Int, height: Int) {
        heights[page] = height
    }

    fun follows(page: Int, scroll: ScrollState) {
        if (scrolls[page] !== scroll) scrolls[page] = scroll
    }

    /** How high the sky is now, in pixels. */
    fun height(pager: PagerState): Float = between(fromHeight, live(pager) { heights[it]?.toFloat() })

    /** How far it has been scrolled up out of sight. */
    fun shift(pager: PagerState): Float = between(
        fromShift,
        live(pager) { page -> minOf(scrolls[page]?.value ?: 0, heights[page] ?: 0).toFloat() },
    )

    /** 1 when the page in front is [openPage], the one with nothing written in its top middle. */
    fun openTop(pager: PagerState): Float = between(fromOpen, live(pager) { if (it == openPage) 1f else 0f })

    private fun between(from: Float, to: Float?): Float =
        if (to == null) from else from + (to - from) * progress.value

    /** A value of the page in front, or on the way between the two pages a finger is moving between. */
    private inline fun live(pager: PagerState, of: (Int) -> Float?): Float? {
        val last = pager.pageCount - 1
        val at = (pager.currentPage + pager.currentPageOffsetFraction).coerceIn(0f, last.toFloat())
        val first = at.toInt()
        val second = minOf(first + 1, last)
        val a = of(first)
        val b = of(second)
        if (a == null) return b
        if (b == null) return a
        return a + (b - a) * (at - first)
    }

    /** Goes to [page] at once: the sky springs to its size, then its things appear. */
    suspend fun turnTo(pager: PagerState, page: Int) {
        // Start from what is on the screen, even if the last turn had not finished.
        val height = height(pager)
        val shift = shift(pager)
        val open = openTop(pager)
        fromHeight = height
        fromShift = shift
        fromOpen = open
        progress.snapTo(0f)
        arriving = page
        reveal.snapTo(0f)
        pager.scrollToPage(page)
        // The frame that builds the page is not part of the movement.
        withFrameNanos {}
        settle()
    }

    /** Brings a turn that was cut short, or has only just begun, to its end. */
    suspend fun settle() = coroutineScope {
        launch { progress.animateTo(1f, spring(dampingRatio = 0.74f, stiffness = 320f, visibilityThreshold = 0.001f)) }
        launch { reveal.animateTo(1f, tween(480, delayMillis = 30, easing = LinearEasing)) }
    }

    /** How much of a page's header has appeared. */
    fun header(page: Int): Float = shown(page, after = 0f)

    /** How much of what is under the header has appeared. */
    fun body(page: Int): Float = shown(page, after = 0.22f)

    private fun shown(page: Int, after: Float): Float {
        if (page != arriving) return 1f
        val part = ((reveal.value - after) / 0.74f).coerceIn(0f, 1f)
        val left = 1f - part
        return 1f - left * left * left
    }
}

/** Draws [sky] behind the pages of [pager]. */
@Composable
fun TabSkyBackdrop(sky: TabSky, pager: PagerState) {
    Box(
        Modifier.layout { measurable, constraints ->
            val width = constraints.maxWidth
            val height = sky.height(pager).roundToInt().coerceAtLeast(0)
            val placeable = measurable.measure(Constraints.fixed(width, height))
            layout(width, height) {
                placeable.placeWithLayer(0, 0) { translationY = -sky.shift(pager) }
            }
        },
    ) {
        LivingSky(Modifier.matchParentSize(), openTop = { sky.openTop(pager) })
    }
}
