package com.v4x1.tawba.ui.screens

import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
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
            .background(Brush.verticalGradient(listOf(palette.backgroundTop, palette.backgroundBottom)))
            .statusBarsPadding()
            .padding(horizontal = 16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(painterResource(R.drawable.ic_back), contentDescription = stringResource(R.string.action_back))
            }
            Text(
                text = info?.let { stringResource(it.label) }.orEmpty(),
                fontFamily = headingFont,
                fontSize = 24.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() },
            )
            val size = settings.arabicTextSize
            TextButton(
                enabled = size.ordinal > 0,
                onClick = { viewModel.setTextSize(ArabicTextSize.entries[size.ordinal - 1]) },
            ) {
                val label = stringResource(R.string.text_smaller)
                Text("A−", modifier = Modifier.semantics { contentDescription = label })
            }
            TextButton(
                enabled = size.ordinal < ArabicTextSize.entries.lastIndex,
                onClick = { viewModel.setTextSize(ArabicTextSize.entries[size.ordinal + 1]) },
            ) {
                val label = stringResource(R.string.text_larger)
                Text("A+", modifier = Modifier.semantics { contentDescription = label })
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

        Pages(items, startId, state.favourites, settings.arabicTextSize, viewModel)
    }
}

@Composable
private fun Pages(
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
    val left = (dhikr.repeat - (done[dhikr.id] ?: 0)).coerceAtLeast(0)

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

    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Progress(index, items.size)
        HorizontalPager(state = pager, modifier = Modifier.weight(1f), pageSpacing = 16.dp) { page ->
            val item = items.getOrNull(page) ?: return@HorizontalPager
            Page(
                dhikr = item,
                size = size,
                favourite = item.id in favourites,
                onFavourite = { viewModel.setFavourite(item.id, item.id !in favourites) },
                onTap = { if (page == pager.currentPage) count() },
            )
        }

        if (items.all { (done[it.id] ?: 0) >= it.repeat }) {
            Text(stringResource(R.string.adhkar_all_done), color = Gold, style = MaterialTheme.typography.titleMedium)
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Step(R.drawable.ic_chevron_left, R.string.action_previous, enabled = index > 0) {
                scope.launch { pager.animateScrollToPage(index - 1) }
            }
            Counter(left, dhikr.repeat) { count() }
            Step(R.drawable.ic_chevron_right, R.string.action_next, enabled = index < items.lastIndex) {
                scope.launch { pager.animateScrollToPage(index + 1) }
            }
        }
    }
}

/** How far into the category: a thin line and "3 of 19". */
@Composable
private fun Progress(index: Int, size: Int) {
    val part by animateFloatAsState((index + 1f) / size, label = "progress")
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .weight(1f)
                .height(5.dp)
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

/** The card of one dhikr; a tap anywhere on it counts. */
@Composable
private fun Page(
    dhikr: Dhikr,
    size: ArabicTextSize,
    favourite: Boolean,
    onFavourite: () -> Unit,
    onTap: () -> Unit,
) {
    val language = appLanguage()
    val shape = RoundedCornerShape(30.dp)
    val tap by rememberUpdatedState(onTap)
    val scroll = rememberScrollState()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 10.dp)
            .clip(shape)
            .background(LocalSeason.current.surface)
            .border(1.dp, Gold.copy(alpha = 0.2f), shape)
            .pointerInput(Unit) { detectTapGestures { tap() } },
    ) {
        Row(
            modifier = Modifier.padding(start = 18.dp, end = 8.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.weight(1f)) {
                val title = dhikr.title(language)
                if (title.isNotEmpty()) {
                    Text(
                        title,
                        color = Gold,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(Gold.copy(alpha = 0.14f))
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                    )
                }
            }
            IconButton(onClick = onFavourite) {
                Icon(
                    painterResource(if (favourite) R.drawable.ic_heart_filled else R.drawable.ic_heart),
                    contentDescription = stringResource(
                        if (favourite) R.string.favourite_remove else R.string.favourite_add,
                    ),
                    tint = Gold,
                    modifier = Modifier.size(26.dp),
                )
            }
        }
        // A short dhikr sits in the middle of the card; a long one scrolls.
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(scroll)
                    .padding(horizontal = 22.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Text(
                    dhikr.arabic,
                    style = TextStyle(
                        fontFamily = Amiri,
                        fontSize = size.sp.sp,
                        lineHeight = (size.sp * 1.9f).sp,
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
                        color = Gold.copy(alpha = 0.8f),
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

/** The large round button: what is left to say, inside a ring that fills. */
@Composable
private fun Counter(left: Int, repeat: Int, onCount: () -> Unit) {
    val part by animateFloatAsState((repeat - left).toFloat() / repeat, label = "count")
    val spoken = if (left > 0) {
        stringResource(R.string.repeat_left, left.toString())
    } else {
        stringResource(R.string.repeat_done)
    }
    Box(
        modifier = Modifier
            .size(104.dp)
            .clip(CircleShape)
            .background(if (left > 0) LocalSeason.current.surface else Gold)
            .clickable(enabled = left > 0, role = Role.Button, onClick = onCount)
            .semantics(mergeDescendants = true) { contentDescription = spoken },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val width = 7.dp.toPx()
            val corner = Offset(width, width)
            val arc = Size(size.width - 2 * width, size.height - 2 * width)
            val stroke = Stroke(width, cap = StrokeCap.Round)
            drawArc(Cream.copy(alpha = 0.15f), 0f, 360f, useCenter = false, corner, arc, style = stroke)
            if (part > 0f) {
                val color: Color = if (left > 0) Ember else Night
                drawArc(color, -90f, 360f * part, useCenter = false, corner, arc, style = stroke)
            }
        }
        if (left > 0) {
            Text(left.toString(), fontSize = 34.sp, color = Cream)
        } else {
            Icon(
                painterResource(R.drawable.ic_check),
                contentDescription = null,
                tint = Night,
                modifier = Modifier.size(40.dp),
            )
        }
    }
}

@Composable
private fun Step(icon: Int, label: Int, enabled: Boolean, onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .size(56.dp)
            .clip(CircleShape)
            .background(Cream.copy(alpha = if (enabled) 0.12f else 0.04f)),
    ) {
        Icon(painterResource(icon), contentDescription = stringResource(label))
    }
}
