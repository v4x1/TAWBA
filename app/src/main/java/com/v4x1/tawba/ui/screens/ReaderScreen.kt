package com.v4x1.tawba.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.v4x1.tawba.R
import com.v4x1.tawba.data.AdhkarRepository
import com.v4x1.tawba.data.ArabicTextSize
import com.v4x1.tawba.domain.Dhikr
import com.v4x1.tawba.ui.appLanguage
import com.v4x1.tawba.ui.components.FadingText
import com.v4x1.tawba.ui.components.MOTION
import com.v4x1.tawba.ui.components.RollingText
import com.v4x1.tawba.ui.components.SunsetHeader
import com.v4x1.tawba.ui.theme.Amiri
import com.v4x1.tawba.ui.theme.Cream
import com.v4x1.tawba.ui.theme.Ember
import com.v4x1.tawba.ui.theme.Gold
import com.v4x1.tawba.ui.theme.LocalSeason
import com.v4x1.tawba.ui.theme.Night
import com.v4x1.tawba.ui.theme.headingFont
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Reads one category, one dhikr at a time, with a repeat counter. */
@Composable
fun ReaderScreen(
    category: String,
    startId: String?,
    onBack: () -> Unit,
    viewModel: AdhkarViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val palette = LocalSeason.current
    val items = state.category(category)
    val info = Categories.firstOrNull { it.id == category }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.backgroundTop),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        SunsetHeader(minHeight = 112.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(painterResource(R.drawable.ic_back), contentDescription = stringResource(R.string.action_back))
                }
                Text(
                    text = info?.let { stringResource(it.label) }.orEmpty(),
                    fontFamily = headingFont,
                    fontSize = 28.sp,
                    color = Cream,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .weight(1f)
                        .semantics { heading() },
                )
                // As wide as the back button, so that the title stays in the middle.
                Spacer(Modifier.width(48.dp))
            }
        }

        if (items.isEmpty()) {
            if (!state.loading) {
                Text(
                    stringResource(
                        if (category == AdhkarRepository.FAVOURITES) R.string.favourites_empty else R.string.search_none,
                    ),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                )
            }
            return@Column
        }

        Column(
            Modifier
                .widthIn(max = 560.dp)
                .fillMaxSize()
                .padding(horizontal = 16.dp),
        ) {
            Pages(category, items, startId, state.favourites, settings.arabicTextSize, viewModel)
        }
    }
}

@Composable
private fun Pages(
    category: String,
    items: List<Dhikr>,
    startId: String?,
    favourites: Set<String>,
    size: ArabicTextSize,
    viewModel: AdhkarViewModel,
) {
    val start = remember { items.indexOfFirst { it.id == startId }.coerceAtLeast(0) }
    val pager = rememberPagerState(initialPage = start) { items.size }
    val scope = rememberCoroutineScope()
    val done = remember { mutableStateMapOf<String, Int>() }
    val index = pager.currentPage.coerceIn(0, items.lastIndex)
    val dhikr = items[index]
    val said = (done[dhikr.id] ?: 0).coerceAtMost(dhikr.repeat)

    val count by rememberUpdatedState {
        val before = dhikr.repeat - (done[dhikr.id] ?: 0)
        if (before > 0) {
            done[dhikr.id] = (done[dhikr.id] ?: 0) + 1
            viewModel.count(before == 1)
            if (before == 1 && index < items.lastIndex) {
                scope.launch {
                    // Long enough to see that it is done.
                    delay(350)
                    pager.animateScrollToPage(index + 1)
                }
            }
        }
    }

    val allDone = items.all { (done[it.id] ?: 0) >= it.repeat }
    // Marked on the timeline of the day.
    LaunchedEffect(allDone) { if (allDone) viewModel.finished(category) }

    Row(verticalAlignment = Alignment.CenterVertically) {
        Progress(index, items.size, Modifier.weight(1f))
        TextSize(size, viewModel)
        val favourite = dhikr.id in favourites
        // The heart jumps when it is chosen.
        val beat = remember { Animatable(1f) }
        var chosenBefore by remember(dhikr.id) { mutableStateOf(favourite) }
        LaunchedEffect(dhikr.id, favourite) {
            if (favourite != chosenBefore) {
                chosenBefore = favourite
                beat.snapTo(0.5f)
                beat.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = 500f))
            }
        }
        IconButton(onClick = { viewModel.setFavourite(dhikr.id, !favourite) }) {
            Icon(
                painterResource(if (favourite) R.drawable.ic_heart_filled else R.drawable.ic_heart),
                contentDescription = stringResource(
                    if (favourite) R.string.favourite_remove else R.string.favourite_add,
                ),
                tint = Gold,
                modifier = Modifier
                    .size(24.dp)
                    .graphicsLayer {
                        scaleX = beat.value
                        scaleY = beat.value
                    },
            )
        }
    }

    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        HorizontalPager(state = pager, modifier = Modifier.weight(1f), pageSpacing = 16.dp) { page ->
            val item = items.getOrNull(page) ?: return@HorizontalPager
            Page(dhikr = item, size = size, onTap = { if (page == pager.currentPage) count() })
        }

        Counter(said, dhikr.repeat) { count() }
        val hint = stringResource(if (allDone) R.string.adhkar_all_done else R.string.reader_hint)
        FadingText(hint, Modifier.padding(bottom = 10.dp)) {
            Text(
                it,
                color = if (allDone) Gold else Cream.copy(alpha = 0.7f),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun TextSize(size: ArabicTextSize, viewModel: AdhkarViewModel) {
    TextButton(
        enabled = size.ordinal > 0,
        onClick = { viewModel.setTextSize(ArabicTextSize.entries[size.ordinal - 1]) },
    ) {
        val label = stringResource(R.string.text_smaller)
        Text("A−", style = LocalTextStyle.current.copy(textDirection = TextDirection.Ltr), modifier = Modifier.semantics { contentDescription = label })
    }
    TextButton(
        enabled = size.ordinal < ArabicTextSize.entries.lastIndex,
        onClick = { viewModel.setTextSize(ArabicTextSize.entries[size.ordinal + 1]) },
    ) {
        val label = stringResource(R.string.text_larger)
        Text("A+", style = LocalTextStyle.current.copy(textDirection = TextDirection.Ltr), modifier = Modifier.semantics { contentDescription = label })
    }
}

/** How far into the category: a thin line and "3 of 19". */
@Composable
private fun Progress(index: Int, size: Int, modifier: Modifier) {
    val part by animateFloatAsState((index + 1f) / size, label = "progress")
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .weight(1f)
                .height(4.dp)
                .clip(CircleShape)
                .background(Cream.copy(alpha = 0.15f)),
        ) {
            Box(
                Modifier
                    .fillMaxWidth(part)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(Brush.horizontalGradient(listOf(Gold, Ember))),
            )
        }
        Spacer(Modifier.width(12.dp))
        Text(
            stringResource(R.string.dhikr_position, (index + 1).toString(), size.toString()),
            color = Gold,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

/** One dhikr in an arched card; a tap anywhere on it counts. */
@Composable
private fun Page(dhikr: Dhikr, size: ArabicTextSize, onTap: () -> Unit) {
    val language = appLanguage()
    val shape = RoundedCornerShape(topStart = 110.dp, topEnd = 110.dp, bottomStart = 28.dp, bottomEnd = 28.dp)
    val tap by rememberUpdatedState(onTap)
    val scroll = rememberScrollState()
    // A− and A+ grow the words smoothly.
    val words by animateFloatAsState(size.sp.toFloat(), tween(MOTION), label = "words")
    // A short dhikr sits in the middle of the card; a long one scrolls.
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(shape)
            .background(LocalSeason.current.surface)
            .border(1.dp, Gold.copy(alpha = 0.3f), shape)
            .pointerInput(Unit) { detectTapGestures { tap() } }
            .padding(top = 36.dp, bottom = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(scroll)
                .padding(horizontal = 22.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            val title = dhikr.title(language)
            if (title.isNotEmpty()) {
                Text(
                    title,
                    color = Gold,
                    style = MaterialTheme.typography.labelLarge,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(Gold.copy(alpha = 0.14f))
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                )
            }
            Text(
                dhikr.arabic,
                style = TextStyle(
                    fontFamily = Amiri,
                    fontSize = words.sp,
                    lineHeight = (words * 1.9f).sp,
                    textDirection = TextDirection.Rtl,
                ),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            val translation = dhikr.translation(language)
            if (translation.isNotEmpty()) {
                Box(
                    Modifier
                        .width(48.dp)
                        .height(2.dp)
                        .clip(CircleShape)
                        .background(Gold.copy(alpha = 0.5f)),
                )
                Text(translation, textAlign = TextAlign.Center, color = Cream.copy(alpha = 0.9f))
            }
            val source = dhikr.source(language)
            if (source.isNotEmpty()) {
                Text(
                    stringResource(R.string.dhikr_source, source),
                    style = MaterialTheme.typography.bodySmall,
                    color = Gold,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/** The large round button: how often it has been said, inside a ring that fills. */
@Composable
private fun Counter(said: Int, repeat: Int, onCount: () -> Unit) {
    val part by animateFloatAsState(said.toFloat() / repeat, label = "count")
    val left = repeat - said
    val spoken = if (left > 0) {
        stringResource(R.string.repeat_left, left.toString())
    } else {
        stringResource(R.string.repeat_done)
    }
    val face by animateColorAsState(if (left > 0) LocalSeason.current.surface else Gold, tween(400), label = "face")
    // Each count gives the button a small push.
    val push = remember { Animatable(1f) }
    LaunchedEffect(said) {
        if (said > 0) {
            push.snapTo(0.92f)
            push.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 500f))
        }
    }
    Box(
        modifier = Modifier
            .padding(vertical = 12.dp)
            .size(132.dp)
            .graphicsLayer {
                scaleX = push.value
                scaleY = push.value
            }
            .clip(CircleShape)
            .background(face)
            .clickable(enabled = left > 0, role = Role.Button, onClick = onCount)
            .semantics(mergeDescendants = true) { contentDescription = spoken },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val width = 8.dp.toPx()
            val corner = Offset(width / 2, width / 2)
            val arc = Size(size.width - width, size.height - width)
            val stroke = Stroke(width, cap = StrokeCap.Round)
            drawArc(Cream.copy(alpha = 0.12f), 0f, 360f, useCenter = false, corner, arc, style = stroke)
            if (part > 0f) {
                val color: Color = if (left > 0) Gold else Night
                drawArc(color, -90f, 360f * part, useCenter = false, corner, arc, style = stroke)
            }
        }
        AnimatedContent(
            targetState = left > 0,
            contentAlignment = Alignment.Center,
            transitionSpec = {
                (scaleIn(spring(dampingRatio = 0.55f, stiffness = 400f), initialScale = 0.4f) + fadeIn())
                    .togetherWith(fadeOut(tween(MOTION / 2)))
            },
            label = "done",
        ) { counting ->
            if (counting) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    RollingText(
                        said.toString(),
                        LocalTextStyle.current.merge(TextStyle(fontSize = 42.sp, lineHeight = 48.sp, color = Cream)),
                    )
                    Text(stringResource(R.string.of_target, repeat.toString()), fontSize = 14.sp, color = Gold)
                }
            } else {
                Icon(
                    painterResource(R.drawable.ic_check),
                    contentDescription = null,
                    tint = Night,
                    modifier = Modifier.size(48.dp),
                )
            }
        }
    }
}
