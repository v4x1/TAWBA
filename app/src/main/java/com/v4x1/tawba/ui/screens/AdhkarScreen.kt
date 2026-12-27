package com.v4x1.tawba.ui.screens

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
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
import com.v4x1.tawba.ui.theme.Amiri
import com.v4x1.tawba.ui.theme.ArefRuqaa
import com.v4x1.tawba.ui.theme.Cream
import com.v4x1.tawba.ui.theme.Gold
import com.v4x1.tawba.ui.theme.LocalSeason
import com.v4x1.tawba.ui.theme.Night

/** One group of adhkar, with its own picture. */
data class Category(
    val id: String,
    @StringRes val arabic: Int,
    @StringRes val label: Int,
    @DrawableRes val art: Int,
)

/** In the order of the grid, two to a row. */
val Categories = listOf(
    Category("morning", R.string.arabic_category_morning, R.string.category_morning_short, R.drawable.adhkar_morning),
    Category("after_prayer", R.string.arabic_category_after_prayer, R.string.category_after_prayer, R.drawable.adhkar_after_prayer),
    Category("sleep", R.string.arabic_category_sleep, R.string.category_sleep, R.drawable.adhkar_sleep),
    Category("waking", R.string.arabic_category_waking, R.string.category_waking, R.drawable.adhkar_waking),
    Category("mosque", R.string.arabic_category_mosque, R.string.category_mosque, R.drawable.adhkar_mosque),
    Category("home", R.string.arabic_category_home, R.string.category_home, R.drawable.adhkar_home),
    Category("food", R.string.arabic_category_food, R.string.category_food, R.drawable.adhkar_food),
    Category("travel", R.string.arabic_category_travel, R.string.category_travel, R.drawable.adhkar_travel),
    Category("evening", R.string.arabic_category_evening, R.string.category_evening_short, R.drawable.adhkar_evening),
    Category(
        AdhkarRepository.FAVOURITES,
        R.string.arabic_category_favourites,
        R.string.category_favourites,
        R.drawable.adhkar_favourites,
    ),
)

@Composable
fun AdhkarScreen(
    onOpen: (category: String, dhikrId: String?) -> Unit,
    viewModel: AdhkarViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val suggested by viewModel.suggested.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }

    ScreenScaffold(
        header = {
            Hero(suggested, state) { category -> onOpen(category, null) }
        },
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text(stringResource(R.string.search_adhkar)) },
            leadingIcon = { Icon(painterResource(R.drawable.ic_search), contentDescription = null, tint = Gold) },
            singleLine = true,
            shape = CircleShape,
            modifier = Modifier.fillMaxWidth(),
        )

        if (query.isNotBlank()) {
            val results = Adhkar.search(state.all, query)
            if (results.isEmpty()) Text(stringResource(R.string.search_none))
            results.forEach { dhikr -> Result(dhikr) { onOpen(dhikr.category, dhikr.id) } }
            return@ScreenScaffold
        }

        // Very large text gets one card to a row, so that names are not squeezed.
        val perRow = if (LocalDensity.current.fontScale > 1.3f) 1 else 2
        Categories.chunked(perRow).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { category ->
                    Tile(
                        category = category,
                        count = state.category(category.id).size,
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(if (perRow == 1) 1.7f else 0.95f),
                    ) { onOpen(category.id, null) }
                }
            }
        }
    }
}

/** The large picture at the top: what is best said now. */
@Composable
private fun Hero(suggested: Suggested?, state: AdhkarState, onOpen: (String) -> Unit) {
    val suggestion = suggested?.suggestion
    val category = Categories.first { it.id == (suggestion ?: Suggestion.MORNING).category }
    val art = when (suggestion) {
        Suggestion.EVENING -> R.drawable.adhkar_hero_evening
        Suggestion.SLEEP -> R.drawable.adhkar_hero_sleep
        else -> R.drawable.adhkar_hero_morning
    }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val page = LocalSeason.current.backgroundTop
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 36.dp, bottomEnd = 36.dp))
            .clickable(enabled = suggestion != null, role = Role.Button) { onOpen(category.id) },
    ) {
        Image(
            painterResource(art),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            // The sun or the moon stays on the side away from the words.
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer { scaleX = if (rtl) -1f else 1f },
        )
        Box(
            Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        0f to page.copy(alpha = 0.35f),
                        0.3f to Color.Transparent,
                        0.55f to page.copy(alpha = 0.15f),
                        1f to page.copy(alpha = 0.92f),
                    ),
                ),
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .heightIn(min = 300.dp)
                .padding(horizontal = 22.dp)
                .padding(top = 8.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    stringResource(R.string.adhkar_title),
                    fontFamily = ArefRuqaa,
                    fontSize = 34.sp,
                    color = Cream,
                    modifier = Modifier.semantics { heading() },
                )
            }
            if (suggested == null) return@Column
            Column {
                Spacer(Modifier.height(24.dp))
                val reason = when (suggested.suggestion) {
                    Suggestion.MORNING -> R.string.suggested_after_fajr
                    Suggestion.EVENING -> R.string.suggested_after_asr
                    Suggestion.SLEEP -> R.string.suggested_after_isha
                }
                Text(
                    stringResource(if (suggested.fromPrayerTimes) reason else R.string.suggested_now),
                    color = Gold,
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(stringResource(category.arabic), color = Cream, fontFamily = ArefRuqaa, fontSize = 34.sp)
                val count = state.category(category.id).size
                val words = pluralStringResource(R.plurals.adhkar_count, count, count.toString())
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (appLanguage() == "ar") words else "${stringResource(category.label)} · $words",
                        color = Cream,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        stringResource(R.string.adhkar_start),
                        color = Night,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Gold)
                            .padding(horizontal = 28.dp, vertical = 10.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun Tile(category: Category, count: Int, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(26.dp)
    Box(
        modifier
            .clip(shape)
            .border(1.dp, Color.White.copy(alpha = 0.1f), shape)
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        Image(
            painterResource(category.art),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alignment = Alignment.TopCenter,
            modifier = Modifier.matchParentSize(),
        )
        Box(
            Modifier
                .matchParentSize()
                .background(Brush.verticalGradient(0.5f to Color.Transparent, 1f to Color(0xF2140D26))),
        )
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(start = 14.dp, end = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(category.arabic), color = Cream, fontFamily = ArefRuqaa, fontSize = 21.sp)
                if (appLanguage() != "ar") {
                    Text(stringResource(category.label), color = Gold, style = MaterialTheme.typography.bodySmall)
                }
            }
            Text(
                count.toString(),
                color = Cream,
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier
                    .padding(bottom = 2.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.18f))
                    .padding(horizontal = 9.dp, vertical = 3.dp),
            )
        }
    }
}

/** One dhikr found by the search. */
@Composable
private fun Result(dhikr: Dhikr, onClick: () -> Unit) {
    val language = appLanguage()
    val category = Categories.firstOrNull { it.id == dhikr.category }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(LocalSeason.current.surface)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (category != null) {
            Text(stringResource(category.arabic), color = Gold, style = MaterialTheme.typography.labelMedium)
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
