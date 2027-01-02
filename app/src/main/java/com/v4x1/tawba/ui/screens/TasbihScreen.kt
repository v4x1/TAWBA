package com.v4x1.tawba.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.v4x1.tawba.R
import com.v4x1.tawba.data.TasbihDhikr
import com.v4x1.tawba.domain.Tasbih
import com.v4x1.tawba.ui.appLanguage
import com.v4x1.tawba.ui.components.ScreenScaffold
import com.v4x1.tawba.ui.components.SunsetHeader
import com.v4x1.tawba.ui.theme.Amiri
import com.v4x1.tawba.ui.theme.Cream
import com.v4x1.tawba.ui.theme.Ember
import com.v4x1.tawba.ui.theme.Gold
import kotlin.math.abs
import kotlinx.coroutines.launch

@Composable
fun TasbihScreen(viewModel: TasbihViewModel = hiltViewModel()) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val count = settings.tasbih.count
    val ids = viewModel.dhikr.map { it.id }
    val place = Tasbih.index(ids, settings.tasbih.dhikrId)
    val chosen = viewModel.dhikr.getOrNull(place)

    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val resetText = stringResource(R.string.counter_reset)
    val undo = stringResource(R.string.action_undo)
    var choosing by rememberSaveable { mutableStateOf(false) }

    Box(Modifier.fillMaxSize()) {
        ScreenScaffold(
            edgeToEdge = true,
            header = {
                DhikrHeader(
                    dhikr = viewModel.dhikr,
                    place = place,
                    onChoose = viewModel::choose,
                    onMove = viewModel::move,
                    onPick = { choosing = true },
                )
            },
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    // A tap anywhere in this part of the screen counts one.
                    .pointerInput(Unit) { detectTapGestures { viewModel.count() } },
            ) {
                Counter(count, onCount = viewModel::count)
                Beads(count, onCount = viewModel::count)
                Text(
                    stringResource(R.string.tap_beads),
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 24.dp),
                )
                TextButton(
                    modifier = Modifier.heightIn(min = 48.dp),
                    onClick = {
                        val before = count
                        if (before == 0) return@TextButton
                        viewModel.reset()
                        scope.launch {
                            val result = snackbar.showSnackbar(resetText, undo, duration = SnackbarDuration.Long)
                            if (result == SnackbarResult.ActionPerformed) viewModel.restore(before)
                        }
                    },
                ) { Text(stringResource(R.string.action_reset)) }
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
    }

    if (choosing) {
        AlertDialog(
            onDismissRequest = { choosing = false },
            title = { Text(stringResource(R.string.choose_dhikr)) },
            confirmButton = {
                TextButton(onClick = { choosing = false }) { Text(stringResource(R.string.action_cancel)) }
            },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    viewModel.dhikr.forEach { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(role = Role.RadioButton) {
                                    if (item.id != chosen?.id) viewModel.choose(item.id)
                                    choosing = false
                                }
                                .heightIn(min = 52.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = item.id == chosen?.id, onClick = null)
                            Text(
                                item.arabic,
                                fontFamily = Amiri,
                                fontSize = 20.sp,
                                style = TextStyle(textDirection = TextDirection.Rtl),
                                modifier = Modifier.padding(start = 12.dp),
                            )
                        }
                    }
                }
            },
        )
    }
}

/**
 * The phrase to say. A finger moves to the one before or after it, and so do the arrows; the phrases
 * go round at both ends, so a swipe here never leaves the tab.
 */
@Composable
private fun DhikrHeader(
    dhikr: List<TasbihDhikr>,
    place: Int,
    onChoose: (String) -> Unit,
    onMove: (Int) -> Unit,
    onPick: () -> Unit,
) {
    val total = dhikr.size.coerceAtLeast(1)
    // So many rounds of the list on both sides that no end is ever reached.
    val pager = rememberPagerState(initialPage = total * 500 + place) { total * 1000 }
    val choose by rememberUpdatedState(onChoose)
    val chosen by rememberUpdatedState(place)
    var swiped by remember { mutableStateOf(false) }

    LaunchedEffect(pager) {
        pager.interactionSource.interactions.collect { if (it is DragInteraction.Start) swiped = true }
    }
    // Only a finger chooses; following a choice made elsewhere must not choose again.
    LaunchedEffect(pager) {
        snapshotFlow { pager.settledPage }.collect { page ->
            if (swiped) {
                swiped = false
                if (page % total != chosen) dhikr.getOrNull(page % total)?.let { choose(it.id) }
            }
        }
    }
    LaunchedEffect(place) {
        // The shorter way round to the chosen phrase.
        var step = Math.floorMod(place - pager.currentPage % total, total)
        if (step > total / 2) step -= total
        if (step == 1 || step == -1) {
            pager.animateScrollToPage(pager.currentPage + step)
        } else if (step != 0) {
            pager.scrollToPage(pager.currentPage + step)
        }
    }

    SunsetHeader(minHeight = 180.dp) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
        ) {
            val arrow = Modifier.padding(bottom = 40.dp)
            IconButton(onClick = { onMove(-1) }, modifier = arrow) {
                Icon(
                    painterResource(R.drawable.ic_chevron_left),
                    contentDescription = stringResource(R.string.action_previous),
                    tint = Gold,
                )
            }
            Box(Modifier.weight(1f).testTag("tasbih-phrases")) {
                // Unseen, every phrase holds the room of the longest one, so nothing jumps.
                dhikr.forEachIndexed { index, item ->
                    Phrase(item, index + 1, total, Modifier.alpha(0f).clearAndSetSemantics {})
                }
                HorizontalPager(state = pager, modifier = Modifier.matchParentSize()) { page ->
                    val index = page % total
                    Phrase(
                        dhikr.getOrNull(index),
                        index + 1,
                        total,
                        Modifier.fillMaxSize().clickable(
                            interactionSource = null,
                            indication = null,
                            onClickLabel = stringResource(R.string.choose_dhikr),
                            onClick = onPick,
                        ),
                    )
                }
            }
            IconButton(onClick = { onMove(1) }, modifier = arrow) {
                Icon(
                    painterResource(R.drawable.ic_chevron_right),
                    contentDescription = stringResource(R.string.action_next),
                    tint = Gold,
                )
            }
        }
    }
}

@Composable
private fun Phrase(dhikr: TasbihDhikr?, number: Int, total: Int, modifier: Modifier) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.padding(top = 12.dp, bottom = 52.dp),
    ) {
        Text(
            text = dhikr?.arabic ?: stringResource(R.string.tasbih_title),
            fontFamily = Amiri,
            fontSize = 32.sp,
            lineHeight = 52.sp,
            textAlign = TextAlign.Center,
            style = TextStyle(textDirection = TextDirection.Rtl),
        )
        if (dhikr != null && dhikr.latin.isNotEmpty() && appLanguage() != "ar") {
            Text(dhikr.latin, color = Gold, fontSize = 14.sp, textAlign = TextAlign.Center)
        }
        if (total > 1) {
            // Kept left to right, so that Arabic does not turn "1 / 9" around.
            Text(
                "$number / $total",
                style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Ltr),
                modifier = Modifier.padding(top = 2.dp),
            )
        }
    }
}

/** The big number, "of 33", and a ring that fills as the round goes on. */
@Composable
private fun Counter(count: Int, onCount: () -> Unit) {
    val round = Tasbih.ROUND.toString()
    val description = stringResource(R.string.tasbih_count_description, count.toString(), round)
    val progress by animateFloatAsState(count / Tasbih.ROUND.toFloat(), tween(300), label = "round")
    val bounce = remember { Animatable(1f) }
    LaunchedEffect(count) {
        if (count > 0) {
            bounce.snapTo(1.14f)
            bounce.animateTo(1f, tween(220))
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(184.dp)
            .clip(CircleShape)
            .clickable(
                interactionSource = null,
                indication = null,
                role = Role.Button,
                onClickLabel = stringResource(R.string.action_count),
                onClick = onCount,
            )
            .semantics { contentDescription = description },
    ) {
        Canvas(Modifier.size(172.dp)) {
            val width = 9.dp.toPx()
            val topLeft = Offset(width / 2, width / 2)
            val box = Size(size.width - width, size.height - width)
            drawArc(Cream.copy(alpha = 0.14f), 0f, 360f, false, topLeft, box, style = Stroke(width))
            if (progress > 0f) {
                drawArc(
                    Brush.verticalGradient(listOf(Gold, Ember)),
                    -90f,
                    360f * progress,
                    false,
                    topLeft,
                    box,
                    style = Stroke(width, cap = StrokeCap.Round),
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                count.toString(),
                fontSize = 72.sp,
                lineHeight = 80.sp,
                color = Cream,
                modifier = Modifier.graphicsLayer {
                    scaleX = bounce.value
                    scaleY = bounce.value
                },
            )
            Text(stringResource(R.string.of_target, round), color = Gold, fontSize = 17.sp)
        }
    }
}

private val BeadRadius = 30.dp

/** How far the string goes on past each side of the screen, so its ends are never seen. */
private val Overhang = 90.dp
private val MiddleGap = 64.dp

/**
 * Large beads on a string that runs from one edge of the screen to the other.
 * A tap or a swipe slides one bead across the gap in the middle.
 */
@Composable
private fun Beads(count: Int, onCount: () -> Unit) {
    val slide = remember { Animatable(1f) }
    var last by remember { mutableIntStateOf(count) }
    LaunchedEffect(count) {
        val counted = count > last
        last = count
        if (counted) {
            slide.snapTo(0f)
            slide.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow))
        } else {
            slide.snapTo(1f)
        }
    }
    val countNow by rememberUpdatedState(onCount)
    val label = stringResource(R.string.action_count)

    Canvas(
        Modifier
            .fillMaxWidth()
            .height(172.dp)
            // The string runs on past the sides of the screen: none of it may show on the next tab.
            .drawWithContent {
                clipRect(left = 0f, top = -size.height, right = size.width, bottom = size.height * 2) {
                    this@drawWithContent.drawContent()
                }
            }
            .clickable(interactionSource = null, indication = null, onClickLabel = label, role = Role.Button) {
                countNow()
            }
            .pointerInput(Unit) {
                var moved = 0f
                detectHorizontalDragGestures(
                    onDragStart = { moved = 0f },
                    onDragEnd = { if (abs(moved) > 24.dp.toPx()) countNow() },
                ) { change, amount ->
                    change.consume()
                    moved += amount
                }
            },
    ) {
        val overhang = Overhang.toPx()
        val string = Path().apply {
            moveTo(-overhang, size.height * 0.08f)
            quadraticTo(size.width / 2, size.height * 1.3f, size.width + overhang, size.height * 0.08f)
        }
        drawPath(string, Color.Black.copy(alpha = 0.25f), style = Stroke(5.dp.toPx(), cap = StrokeCap.Round))
        drawPath(string, Gold.copy(alpha = 0.85f), style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round))

        val measure = PathMeasure().apply { setPath(string, false) }
        val length = measure.length
        val radius = BeadRadius.toPx()
        val spacing = radius * 2 + 2.dp.toPx()
        // The two beads on each side of the gap; the others follow outwards from them.
        val firstCounted = length / 2 - MiddleGap.toPx() / 2 - radius
        val firstWaiting = length / 2 + MiddleGap.toPx() / 2 + radius
        val p = slide.value

        fun beadAt(distance: Float, counted: Float) {
            if (distance < 0f || distance > length) return
            bead(measure.getPosition(distance), radius, counted)
        }

        var k = 0
        while (firstWaiting + k * spacing <= length) {
            beadAt(firstWaiting + k * spacing + (1 - p) * spacing, 0f)
            k++
        }
        k = 1
        while (firstCounted - (k - 1) * spacing >= 0f) {
            beadAt(firstCounted - (k - 1) * spacing - p * spacing, 1f)
            k++
        }
        // The bead that is crossing the gap, taking on the counted colour on the way.
        beadAt(firstWaiting + (firstCounted - firstWaiting) * p, p)
    }
}

/** One polished bead; [counted] goes from 0 (still to say) to 1 (said). */
private fun DrawScope.bead(center: Offset, radius: Float, counted: Float) {
    // The spring carries the bead a little past its place; the colour stays in range.
    val shade = counted.coerceIn(0f, 1f)
    // Deep plum while still to say, bright amber once said.
    val light = lerp(Color(0xFFD9788C), Color(0xFFFFE9A8), shade)
    val body = lerp(Color(0xFF86285A), Color(0xFFF59B2C), shade)
    val edge = lerp(Color(0xFF340D2E), Color(0xFFAD4A14), shade)

    val shadow = center + Offset(0f, radius * 0.28f)
    drawCircle(
        Brush.radialGradient(
            0.6f to Color.Black.copy(alpha = 0.40f),
            1f to Color.Transparent,
            center = shadow,
            radius = radius * 1.2f,
        ),
        radius * 1.2f,
        shadow,
    )
    drawCircle(
        Brush.radialGradient(
            0f to light,
            0.5f to body,
            1f to edge,
            center = center - Offset(radius * 0.32f, radius * 0.38f),
            radius = radius * 1.6f,
        ),
        radius,
        center,
    )
    // A small gleam and a thin rim of reflected light make the bead look glossy.
    val gleam = center - Offset(radius * 0.36f, radius * 0.44f)
    drawCircle(
        Brush.radialGradient(
            listOf(Color.White.copy(alpha = 0.75f), Color.Transparent),
            center = gleam,
            radius = radius * 0.34f,
        ),
        radius * 0.34f,
        gleam,
    )
    drawCircle(light.copy(alpha = 0.28f), radius - 0.5.dp.toPx(), center, style = Stroke(1.dp.toPx()))
}
