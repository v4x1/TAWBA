package com.v4x1.tawba.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.v4x1.tawba.ui.navigation.Tab
import com.v4x1.tawba.ui.theme.Cream
import com.v4x1.tawba.ui.theme.Gold
import com.v4x1.tawba.ui.theme.LocalSeason
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** A tab asked for by a tap or by Back, for the drop to glide to. Each asking is a new one. */
class Jump(val to: Int) {
    var taken = false
}

/**
 * The tabs, floating, with a drop of glass over the one in use. The drop moves with a swipe between
 * pages, glides to a tab asked for by [jump], stretching on the way, and can be dragged along the bar.
 */
@Composable
fun BottomBar(pager: PagerState, jump: Jump?, onSelect: (Tab) -> Unit, modifier: Modifier = Modifier) {
    val palette = LocalSeason.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val tabs = Tab.entries.size
    val scope = rememberCoroutineScope()

    // Where a finger dragging along the bar holds the drop, counted in tabs from the first.
    var held by remember { mutableStateOf<Float?>(null) }
    // Makes up for the finger having started beside the drop.
    val slack = remember { Animatable(0f) }
    // True while the drop glides on its own rather than going with the pages.
    var gliding by remember { mutableStateOf(false) }
    // The front of a gliding drop is quicker than its back, so it draws out as it moves.
    val head = remember { Animatable(pager.currentPage.toFloat()) }
    val tail = remember { Animatable(pager.currentPage.toFloat()) }

    // The two ends of the drop, in tabs. During a swipe they are read straight from the pages, so
    // that the drop moves in the very same frame as they do.
    val ends: () -> Pair<Float, Float> = remember(pager) {
        {
            val finger = held
            when {
                finger != null -> (finger + slack.value).let { it to it }
                gliding -> head.value to tail.value
                else -> {
                    val position = pager.currentPage + pager.currentPageOffsetFraction
                    val within = position - floor(position)
                    // Drawn out while between two tabs.
                    val pull = 0.8f * within * (1f - within)
                    position - pull to position + pull
                }
            }
        }
    }

    LaunchedEffect(jump) {
        if (jump == null || jump.taken) return@LaunchedEffect
        jump.taken = true
        val to = jump.to.toFloat()
        val (a, b) = ends()
        val onwards = to > (a + b) / 2
        head.snapTo(if (onwards) max(a, b) else min(a, b))
        tail.snapTo(if (onwards) min(a, b) else max(a, b))
        gliding = true
        held = null
        coroutineScope {
            launch { head.animateTo(to, spring(0.72f, 520f, 0.001f)) }
            launch { tail.animateTo(to, spring(0.85f, 210f, 0.001f)) }
        }
        // The page may still be on its way.
        snapshotFlow { pager.currentPage }.first { it == jump.to }
        gliding = false
    }
    // A finger on the pages takes the drop with it at once.
    val swiping by pager.interactionSource.collectIsDraggedAsState()
    LaunchedEffect(swiping) {
        if (swiping) {
            gliding = false
            held = null
        }
    }

    val touch = remember { MutableInteractionSource() }
    val pressed by touch.collectIsPressedAsState()
    val moving by remember { derivedStateOf { ends().let { abs(it.first - it.second) > 0.03f } } }
    val under by remember {
        derivedStateOf { ends().let { ((it.first + it.second) / 2).roundToInt().coerceIn(0, tabs - 1) } }
    }
    // The drop swells while it is touched or on its way.
    val swell by animateFloatAsState(
        if (pressed || held != null || moving) 1f else 0f,
        spring(0.6f, 400f),
        label = "swell",
    )

    Box(
        modifier
            .fillMaxWidth()
            .background(palette.backgroundBottom)
            .navigationBarsPadding()
            .padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(CircleShape)
                .background(palette.surface)
                .border(1.dp, Gold.copy(alpha = 0.25f), CircleShape)
                .padding(5.dp)
                .pointerInput(rtl) {
                    fun at(x: Float): Float {
                        val fromStart = if (rtl) size.width - x else x
                        return (fromStart / (size.width / tabs.toFloat()) - 0.5f).coerceIn(0f, tabs - 1f)
                    }
                    detectHorizontalDragGestures(
                        onDragStart = {
                            val finger = at(it.x)
                            val (a, b) = ends()
                            // The drop slides under the finger rather than appearing there.
                            scope.launch(start = CoroutineStart.UNDISPATCHED) {
                                slack.snapTo((a + b) / 2 - finger)
                                slack.animateTo(0f, spring(stiffness = 600f))
                            }
                            held = finger
                        },
                        onDragCancel = { held = null },
                        onDragEnd = {
                            val chosen = held?.roundToInt() ?: return@detectHorizontalDragGestures
                            onSelect(Tab.entries[chosen])
                        },
                    ) { change, _ ->
                        change.consume()
                        held = at(change.position.x)
                    }
                }
                .drawBehind {
                    val width = size.width / tabs
                    val (a, b) = ends()
                    val from = min(a, b)
                    val to = max(a, b)
                    val stretch = (to - from).coerceAtMost(1f)
                    val grow = 3.dp.toPx() * swell
                    // A drawn-out drop is thinner.
                    val thin = 6.dp.toPx() * stretch
                    val start = from * width
                    val length = (to - from + 1f) * width
                    val left = if (rtl) size.width - start - length else start
                    val corner = Offset(left - grow, thin - grow)
                    val area = Size(length + grow * 2, size.height - thin * 2 + grow * 2)
                    val round = CornerRadius(area.height / 2)
                    drawRoundRect(
                        Brush.verticalGradient(
                            listOf(Gold.copy(alpha = 0.34f), Gold.copy(alpha = 0.14f)),
                            startY = corner.y,
                            endY = corner.y + area.height,
                        ),
                        corner,
                        area,
                        round,
                    )
                    // Light caught on the upper rim, as on glass.
                    drawRoundRect(
                        Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.55f), Color.White.copy(alpha = 0.06f)),
                            startY = corner.y,
                            endY = corner.y + area.height,
                        ),
                        corner,
                        area,
                        round,
                        style = Stroke(1.2.dp.toPx()),
                    )
                }
                .selectableGroup(),
        ) {
            Tab.entries.forEachIndexed { index, tab ->
                val colour by animateColorAsState(if (under == index) Gold else Cream, tween(120), label = "tab")
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp)
                        .clip(CircleShape)
                        // The drop answers the finger, so there is no other flash.
                        .selectable(
                            selected = pager.currentPage == index,
                            interactionSource = touch,
                            indication = null,
                            role = Role.Tab,
                        ) { onSelect(tab) }
                        .padding(vertical = 5.dp)
                        // Seen larger through the glass while it passes over.
                        .graphicsLayer {
                            val (a, b) = ends()
                            val near = (1f - abs((a + b) / 2 - index)).coerceIn(0f, 1f)
                            val grown = 1f + 0.14f * near * swell
                            scaleX = grown
                            scaleY = grown
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        painter = painterResource(tab.icon),
                        contentDescription = null,
                        tint = colour,
                        modifier = Modifier.size(24.dp),
                    )
                    Text(
                        text = stringResource(tab.label),
                        color = colour,
                        maxLines = 1,
                        autoSize = TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = 12.sp),
                        modifier = Modifier.padding(top = 3.dp, start = 2.dp, end = 2.dp),
                    )
                }
            }
        }
    }
}
