package com.v4x1.tawba.ui.screens

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.v4x1.tawba.R
import com.v4x1.tawba.data.AdhkarRepository
import com.v4x1.tawba.domain.Adhkar
import com.v4x1.tawba.domain.Suggestion
import com.v4x1.tawba.ui.appLanguage
import com.v4x1.tawba.ui.components.ScreenScaffold
import com.v4x1.tawba.ui.components.TitleHeader
import com.v4x1.tawba.ui.theme.Amiri
import com.v4x1.tawba.ui.theme.ArefRuqaa
import com.v4x1.tawba.ui.theme.Cream
import com.v4x1.tawba.ui.theme.Ember
import com.v4x1.tawba.ui.theme.Gold
import com.v4x1.tawba.ui.theme.LocalSeason
import com.v4x1.tawba.ui.theme.Night

data class Category(
    val id: String,
    @StringRes val arabic: Int,
    @StringRes val label: Int,
    @DrawableRes val icon: Int,
)

// The order of the design, with the evening adhkar added at the end as a wide tile.
val Categories = listOf(
    Category("morning", R.string.arabic_category_morning, R.string.category_morning_short, R.drawable.ic_sun),
    Category("after_prayer", R.string.arabic_category_after_prayer, R.string.category_after_prayer, R.drawable.ic_tasbih),
    Category("sleep", R.string.arabic_category_sleep, R.string.category_sleep, R.drawable.ic_moon),
    Category("waking", R.string.arabic_category_waking, R.string.category_waking, R.drawable.ic_rise),
    Category("mosque", R.string.arabic_category_mosque, R.string.category_mosque, R.drawable.ic_prayer),
    Category("home", R.string.arabic_category_home, R.string.category_home, R.drawable.ic_home),
    Category("food", R.string.arabic_category_food, R.string.category_food, R.drawable.ic_food),
    Category("travel", R.string.arabic_category_travel, R.string.category_travel, R.drawable.ic_travel),
    Category("evening", R.string.arabic_category_evening, R.string.category_evening_short, R.drawable.ic_moon),
)

val ExtraCategories = listOf(
    Category(
        AdhkarRepository.FAVOURITES,
        R.string.arabic_category_favourites,
        R.string.category_favourites,
        R.drawable.ic_heart,
    ),
    Category(AdhkarRepository.MINE, R.string.arabic_category_mine, R.string.category_mine, R.drawable.ic_adhkar),
)

@Composable
fun AdhkarScreen(
    onOpen: (category: String, dhikrId: String?) -> Unit,
    viewModel: AdhkarViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val suggested by viewModel.suggested.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    var adding by rememberSaveable { mutableStateOf(false) }
    val language = appLanguage()

    ScreenScaffold(
        header = { TitleHeader(stringResource(R.string.adhkar_title), stringResource(R.string.adhkar_subtitle)) },
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text(stringResource(R.string.search_adhkar)) },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth(),
        )

        if (query.isNotBlank()) {
            val results = Adhkar.search(state.all, query)
            if (results.isEmpty()) Text(stringResource(R.string.search_none))
            results.forEach { dhikr ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(LocalSeason.current.surface)
                        .clickable(role = Role.Button) { onOpen(dhikr.category, dhikr.id) }
                        .padding(16.dp),
                ) {
                    Text(
                        dhikr.arabic,
                        fontFamily = Amiri,
                        fontSize = 20.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (language != "ar") {
                        Text(
                            dhikr.translation(language),
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            return@ScreenScaffold
        }

        suggested?.let { SuggestedCard(it) { onOpen(it.suggestion.category, null) } }

        val perRow = if (LocalDensity.current.fontScale > 1.2f) 1 else 2
        Categories.chunked(perRow).forEach { row -> TileRow(row, onOpen) }
        ExtraCategories.chunked(perRow).forEach { row -> TileRow(row, onOpen) }

        Button(onClick = { adding = true }, modifier = Modifier.heightIn(min = 48.dp)) {
            Text(stringResource(R.string.add_dhikr))
        }
    }

    if (adding) {
        DhikrEditor(
            existing = null,
            onSave = { arabic, translation, repeat, source ->
                viewModel.save(null, arabic, translation, repeat, source)
                adding = false
            },
            onDismiss = { adding = false },
        )
    }
}

@Composable
private fun SuggestedCard(suggested: Suggested, onClick: () -> Unit) {
    val (reason, arabic, label, icon) = when (suggested.suggestion) {
        Suggestion.MORNING -> Quad(
            R.string.suggested_after_fajr,
            R.string.arabic_category_morning,
            R.string.category_morning,
            R.drawable.ic_sun,
        )
        Suggestion.EVENING -> Quad(
            R.string.suggested_after_asr,
            R.string.arabic_category_evening,
            R.string.category_evening,
            R.drawable.ic_moon,
        )
        Suggestion.SLEEP -> Quad(
            R.string.suggested_after_isha,
            R.string.arabic_category_sleep,
            R.string.category_sleep,
            R.drawable.ic_moon,
        )
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(listOf(Gold, Ember)))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(if (suggested.fromPrayerTimes) reason else R.string.suggested_now),
                color = Night,
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(stringResource(arabic), color = Night, fontFamily = ArefRuqaa, fontSize = 30.sp)
            if (appLanguage() != "ar") {
                Text(stringResource(label), color = Night, style = MaterialTheme.typography.bodyMedium)
            }
        }
        Spacer(Modifier.width(12.dp))
        ArchIcon(icon, width = 70, height = 86)
    }
}

private data class Quad(val reason: Int, val arabic: Int, val label: Int, val icon: Int)

/** An icon inside the arch-shaped box of the design. */
@Composable
private fun ArchIcon(@DrawableRes icon: Int, width: Int, height: Int) {
    Box(
        modifier = Modifier
            .size(width.dp, height.dp)
            .clip(RoundedCornerShape(topStartPercent = 50, topEndPercent = 50, bottomStartPercent = 12, bottomEndPercent = 12))
            .background(Brush.verticalGradient(listOf(Color(0xFF8E405C), Color(0xFFDF7349)))),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painterResource(icon),
            contentDescription = null,
            tint = Cream,
            modifier = Modifier.size((width / 2).dp),
        )
    }
}

@Composable
private fun TileRow(categories: List<Category>, onOpen: (String, String?) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        categories.forEach { category ->
            val shape = RoundedCornerShape(20.dp)
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(shape)
                    .background(LocalSeason.current.surface)
                    .border(1.dp, Gold.copy(alpha = 0.25f), shape)
                    .clickable(role = Role.Button) { onOpen(category.id, null) }
                    .heightIn(min = 84.dp)
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ArchIcon(category.icon, width = 40, height = 54)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(stringResource(category.arabic), fontFamily = Amiri, fontSize = 18.sp)
                    if (appLanguage() != "ar") {
                        Text(stringResource(category.label), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}
