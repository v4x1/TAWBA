package com.v4x1.tawba.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * The tabs, floating, with a drop of glass over the one in use. The drop follows a swipe between
 * pages, flows over to a tapped tab, stretching on the way, and can be dragged along the bar.
 */
@Composable
fun BottomBar(pager: PagerState, onSelect: (Tab) -> Unit, modifier: Modifier = Modifier) {
    val palette = LocalSeason.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val tabs = Tab.entries.size

    // Where a finger dragging along the bar holds the drop, counted in tabs from the first.
    var held by remember { mutableStateOf<Float?>(null) }
    // The front of the drop is quicker than its back, so it draws out as it moves.
    val head = remember { Animatable(pager.currentPage.toFloat()) }
    val tail = remember { Animatable(pager.currentPage.toFloat()) }
    LaunchedEffect(pager) {
        snapshotFlow { held ?: (pager.currentPage + pager.currentPageOffsetFraction) }.collectLatest { target ->
            coroutineScope {
                launch { head.animateTo(target, spring(0.72f, 520f, 0.001f)) }
                launch { tail.animateTo(target, spring(0.85f, 210f, 0.001f)) }
            }
        }
    }
    // Once the chosen page is there, or a finger takes the pages, the drop follows them again.
    LaunchedEffect(pager.currentPage) { held = null }
    val swiping by pager.interactionSource.collectIsDraggedAsState()
    LaunchedEffect(swiping) { if (swiping) held = null }

    val touch = remember { MutableInteractionSource() }
    val pressed by touch.collectIsPressedAsState()
    val moving by remember { derivedStateOf { abs(head.value - tail.value) > 0.03f } }
    val under by remember {
        derivedStateOf { ((head.value + tail.value) / 2).roundToInt().coerceIn(0, tabs - 1) }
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
                        onDragStart = { held = at(it.x) },
                        onDragCancel = { held = null },
                        onDragEnd = {
                            val chosen = held?.roundToInt() ?: return@detectHorizontalDragGestures
                            if (chosen == pager.currentPage) {
                                held = null
                            } else {
                                held = chosen.toFloat()
                                onSelect(Tab.entries[chosen])
                            }
                        },
                    ) { change, _ ->
                        change.consume()
                        held = at(change.position.x)
                    }
                }
                .drawBehind {
                    val width = size.width / tabs
                    val from = min(head.value, tail.value)
                    val to = max(head.value, tail.value)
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
                val colour by animateColorAsState(if (under == index) Gold else Cream, label = "tab")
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
                        ) {
                            // The drop sets off at once, ahead of the page.
                            held = if (index == pager.currentPage) null else index.toFloat()
                            onSelect(tab)
                        }
                        .padding(vertical = 5.dp)
                        // Seen larger through the glass while it passes over.
                        .graphicsLayer {
                            val near = (1f - abs((head.value + tail.value) / 2 - index)).coerceIn(0f, 1f)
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
