package com.v4x1.tawba.ui.screens

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.v4x1.tawba.R
import com.v4x1.tawba.data.AdhkarRepository
import com.v4x1.tawba.domain.Adhkar
import com.v4x1.tawba.domain.Dhikr
import com.v4x1.tawba.domain.Suggestion
import com.v4x1.tawba.ui.appLanguage
import com.v4x1.tawba.ui.components.ScreenScaffold
import com.v4x1.tawba.ui.components.TitleHeader
import com.v4x1.tawba.ui.components.appear
import com.v4x1.tawba.ui.components.pressable
import com.v4x1.tawba.ui.theme.Amiri
import com.v4x1.tawba.ui.theme.Cream
import com.v4x1.tawba.ui.theme.Gold
import com.v4x1.tawba.ui.theme.LocalSeason
import com.v4x1.tawba.ui.theme.Night
import com.v4x1.tawba.ui.theme.Violet
import com.v4x1.tawba.ui.theme.headingFont

/** One group of adhkar; [short] is its name on the timeline of the day. */
data class Category(
    val id: String,
    @StringRes val label: Int,
    @DrawableRes val icon: Int,
    @StringRes val short: Int = label,
)

val Categories = listOf(
    Category("waking", R.string.category_waking, R.drawable.ic_sun),
    Category("morning", R.string.category_morning, R.drawable.ic_rise, R.string.day_morning),
    Category("after_prayer", R.string.category_after_prayer, R.drawable.ic_prayer),
    Category("evening", R.string.category_evening, R.drawable.ic_moon, R.string.day_evening),
    Category("sleep", R.string.category_sleep, R.drawable.ic_moon, R.string.day_sleep),
    Category("mosque", R.string.category_mosque, R.drawable.ic_prayer),
    Category("home", R.string.category_home, R.drawable.ic_home),
    Category("food", R.string.category_food, R.drawable.ic_food),
    Category("travel", R.string.category_travel, R.drawable.ic_travel),
    Category(AdhkarRepository.FAVOURITES, R.string.category_favourites, R.drawable.ic_heart),
)

/** The groups that have their time in the day, in its order. */
private val Day = listOf("waking", "morning", "after_prayer", "evening", "sleep")

/** The groups that belong to a place or an act. */
private val Places = listOf("mosque", "home", "food", "travel")

private fun category(id: String) = Categories.first { it.id == id }

@Composable
fun AdhkarScreen(
    onOpen: (category: String, dhikrId: String?) -> Unit,
    viewModel: AdhkarViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val suggested by viewModel.suggested.collectAsStateWithLifecycle()
    var searching by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var searched by remember { mutableStateOf(false) }

    ScreenScaffold(
        header = {
            Box {
                TitleHeader(stringResource(R.string.adhkar_title), stringResource(R.string.adhkar_subtitle))
                IconButton(
                    onClick = {
                        searching = !searching
                        searched = true
                        query = ""
                    },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(8.dp),
                ) {
                    Icon(
                        painterResource(R.drawable.ic_search),
                        contentDescription = stringResource(R.string.search_adhkar),
                        tint = Gold,
                    )
                }
            }
        },
    ) {
        AnimatedVisibility(visible = searching) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(stringResource(R.string.search_adhkar)) },
                singleLine = true,
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (searching) {
            if (query.isNotBlank()) {
                val results = Adhkar.search(state.all, query)
                if (results.isEmpty()) Text(stringResource(R.string.search_none))
                results.forEach { dhikr ->
                    key(dhikr.id) { Result(dhikr, Modifier.appear()) { onOpen(dhikr.category, dhikr.id) } }
                }
                return@ScreenScaffold
            }
        }

        // Back from the search, the page fades in again.
        Column(
            modifier = Modifier.appear(play = searched),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
        val now = suggested?.suggestion?.category
        suggested?.let { SuggestionCard(it, state) { onOpen(it.suggestion.category, null) } }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                stringResource(R.string.your_day),
                color = Gold,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() },
            )
            FavouritesChip { onOpen(AdhkarRepository.FAVOURITES, null) }
        }

        Column(Modifier.fillMaxWidth()) {
            Day.forEachIndexed { index, id ->
                Moment(
                    category = category(id),
                    count = if (state.loading) "" else state.category(id).size.toString(),
                    done = id in state.done,
                    now = id == now,
                    first = index == 0,
                    last = index == Day.lastIndex,
                ) { onOpen(id, null) }
            }
        }

        // Very large text gets two tiles to a row, so that names are not squeezed.
        val perRow = if (LocalDensity.current.fontScale > 1.3f) 2 else 4
        Places.chunked(perRow).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { id -> PlaceTile(category(id), Modifier.weight(1f)) { onOpen(id, null) } }
            }
        }
        }
    }
}

/** What is best said now, on a picture of that time of day which fades away under the words. */
@Composable
private fun SuggestionCard(suggested: Suggested, state: AdhkarState, onClick: () -> Unit) {
    val category = category(suggested.suggestion.category)
    val shape = RoundedCornerShape(26.dp)
    val surface = LocalSeason.current.surface
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .pressable(shape, onClick = onClick)
            .background(surface)
            .border(1.dp, Gold.copy(alpha = 0.4f), shape),
    ) {
        // The picture holds the far side of the card, and is mirrored with the page.
        Box(Modifier.matchParentSize(), contentAlignment = Alignment.CenterEnd) {
            Crossfade(suggested.suggestion, label = "picture") { time ->
                Image(
                    painterResource(
                        when (time) {
                            Suggestion.MORNING -> R.drawable.adhkar_hero_morning
                            Suggestion.EVENING -> R.drawable.adhkar_hero_evening
                            Suggestion.SLEEP -> R.drawable.adhkar_hero_sleep
                        },
                    ),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    // A little above the middle, where the sun, the lantern's top and the moon are.
                    alignment = BiasAlignment(0f, -0.5f),
                    modifier = Modifier
                        .fillMaxWidth(0.76f)
                        .fillMaxHeight()
                        .graphicsLayer { scaleX = if (rtl) -1f else 1f }
                        .drawWithContent {
                            drawContent()
                            drawRect(
                                Brush.horizontalGradient(
                                    listOf(surface, surface.copy(alpha = 0f)),
                                    startX = 0f,
                                    endX = size.width * 0.7f,
                                ),
                            )
                        },
                )
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth(0.7f)
                .heightIn(min = 142.dp)
                .padding(18.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            val reason = when (suggested.suggestion) {
                Suggestion.MORNING -> R.string.suggested_after_fajr
                Suggestion.EVENING -> R.string.suggested_after_asr
                Suggestion.SLEEP -> R.string.suggested_after_isha
            }
            // A soft shadow keeps the words clear where the picture begins.
            val shaded = LocalTextStyle.current.merge(TextStyle(shadow = Shadow(Night, blurRadius = 12f)))
            Text(
                stringResource(if (suggested.fromPrayerTimes) reason else R.string.suggested_now),
                color = Gold,
                style = shaded.merge(MaterialTheme.typography.bodyMedium),
            )
            Text(
                stringResource(category.label),
                color = Cream,
                fontFamily = headingFont,
                fontSize = 30.sp,
                style = shaded,
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (!state.loading) {
                    val count = state.category(category.id).size
                    Text(
                        pluralStringResource(R.plurals.adhkar_count, count, count.toString()),
                        color = Cream.copy(alpha = 0.8f),
                        style = shaded.merge(MaterialTheme.typography.bodySmall),
                    )
                }
                // Points on towards the end of the line, to the left in Arabic.
                Icon(
                    painterResource(R.drawable.ic_chevron_right),
                    contentDescription = null,
                    tint = Gold,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
private fun FavouritesChip(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .pressable(CircleShape, onClick = onClick)
            .background(LocalSeason.current.surface)
            .heightIn(min = 40.dp)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(painterResource(R.drawable.ic_heart), contentDescription = null, tint = Gold, modifier = Modifier.size(18.dp))
        Text(stringResource(R.string.category_favourites), style = MaterialTheme.typography.labelLarge)
    }
}

/**
 * One moment of the day on the line that joins them: a full dot once its adhkar are finished today,
 * a halo around the one for now.
 */
@Composable
private fun Moment(
    category: Category,
    count: String,
    done: Boolean,
    now: Boolean,
    first: Boolean,
    last: Boolean,
    onClick: () -> Unit,
) {
    val page = LocalSeason.current.backgroundTop
    val finished = stringResource(R.string.repeat_done)
    // The dot fills, and the halo comes, rather than switching on.
    val fill by animateFloatAsState(if (done || now) 1f else 0f, tween(500), label = "dot")
    val halo by animateFloatAsState(if (now) 1f else 0f, tween(500), label = "halo")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressable(RoundedCornerShape(16.dp), onClick = onClick)
            .semantics(mergeDescendants = true) { if (done) stateDescription = finished }
            .drawBehind {
                val x = if (layoutDirection == LayoutDirection.Ltr) 20.dp.toPx() else size.width - 20.dp.toPx()
                val middle = size.height / 2
                drawLine(
                    Gold.copy(alpha = 0.35f),
                    Offset(x, if (first) middle else 0f),
                    Offset(x, if (last) middle else size.height),
                    strokeWidth = 1.5.dp.toPx(),
                )
                val dot = Offset(x, middle)
                if (halo > 0f) drawCircle(Gold.copy(alpha = 0.25f * halo), 13.dp.toPx() * halo, dot)
                drawCircle(page, 7.dp.toPx(), dot)
                drawCircle(Gold, 7.dp.toPx(), dot, style = Stroke(1.8.dp.toPx()))
                if (fill > 0f) drawCircle(Gold, 7.dp.toPx() * fill, dot)
            }
            .heightIn(min = 54.dp)
            .padding(start = 48.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(category.short),
            color = if (now) Gold else Cream,
            fontFamily = headingFont,
            fontSize = 21.sp,
            modifier = Modifier.weight(1f),
        )
        Text(count, color = Cream.copy(alpha = 0.55f), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun PlaceTile(category: Category, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier = modifier
            .pressable(RoundedCornerShape(22.dp), onClick = onClick)
            .background(LocalSeason.current.surface)
            .heightIn(min = 88.dp)
            .padding(horizontal = 4.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(painterResource(category.icon), contentDescription = null, tint = Violet, modifier = Modifier.size(28.dp))
        Text(
            stringResource(category.label),
            style = MaterialTheme.typography.labelLarge,
            textAlign = TextAlign.Center,
        )
    }
}

/** One dhikr found by the search. */
@Composable
private fun Result(dhikr: Dhikr, modifier: Modifier, onClick: () -> Unit) {
    val language = appLanguage()
    val category = Categories.firstOrNull { it.id == dhikr.category }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .pressable(RoundedCornerShape(22.dp), onClick = onClick)
            .background(LocalSeason.current.surface)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (category != null) {
            Text(stringResource(category.label), color = Gold, style = MaterialTheme.typography.labelMedium)
        }
        Text(
            dhikr.arabic,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontFamily = Amiri,
                fontSize = 20.sp,
                lineHeight = 36.sp,
                textDirection = TextDirection.Rtl,
            ),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        val translation = dhikr.translation(language)
        if (translation.isNotEmpty()) {
            Text(
                translation,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
