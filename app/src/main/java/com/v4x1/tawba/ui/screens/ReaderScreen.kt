package com.v4x1.tawba.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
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
import com.v4x1.tawba.ui.theme.ArefRuqaa
import com.v4x1.tawba.ui.theme.Gold
import com.v4x1.tawba.ui.theme.LocalSeason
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
    val info = (Categories + ExtraCategories).firstOrNull { it.id == category }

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
                text = info?.let { stringResource(it.arabic) }.orEmpty(),
                fontFamily = ArefRuqaa,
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
                        when (category) {
                            AdhkarRepository.FAVOURITES -> R.string.favourites_empty
                            AdhkarRepository.MINE -> R.string.mine_empty
                            else -> R.string.search_none
                        },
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
    var editing by rememberSaveable { mutableStateOf(false) }
    var deleting by rememberSaveable { mutableStateOf(false) }
    val language = appLanguage()
    val index = pager.currentPage.coerceIn(0, items.lastIndex)
    val dhikr = items[index]
    val left = (dhikr.repeat - (done[dhikr.id] ?: 0)).coerceAtLeast(0)

    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            stringResource(R.string.dhikr_position, (index + 1).toString(), items.size.toString()),
            color = Gold,
            style = MaterialTheme.typography.bodySmall,
        )
        HorizontalPager(state = pager, modifier = Modifier.weight(1f), pageSpacing = 16.dp) { page ->
            val item = items.getOrNull(page) ?: return@HorizontalPager
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 8.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(LocalSeason.current.surface)
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    item.arabic,
                    style = TextStyle(
                        fontFamily = Amiri,
                        fontSize = size.sp.sp,
                        lineHeight = (size.sp * 1.9f).sp,
                        textDirection = TextDirection.Rtl,
                    ),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                val translation = item.translation(language)
                if (translation.isNotEmpty() && (language != "ar" || item.ownId != null)) {
                    Text(translation, textAlign = TextAlign.Center)
                }
                if (item.source.isNotEmpty()) {
                    Text(
                        stringResource(R.string.dhikr_source, item.source),
                        style = MaterialTheme.typography.bodySmall,
                        color = Gold,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            val favourite = dhikr.id in favourites
            IconButton(onClick = { viewModel.setFavourite(dhikr.id, !favourite) }) {
                Icon(
                    painterResource(if (favourite) R.drawable.ic_heart_filled else R.drawable.ic_heart),
                    contentDescription = stringResource(
                        if (favourite) R.string.favourite_remove else R.string.favourite_add,
                    ),
                    tint = Gold,
                    modifier = Modifier.size(26.dp),
                )
            }
            if (dhikr.ownId != null) {
                TextButton(onClick = { editing = true }) { Text(stringResource(R.string.edit_dhikr)) }
                TextButton(onClick = { deleting = true }) { Text(stringResource(R.string.delete_dhikr)) }
            }
        }

        Button(
            enabled = left > 0,
            onClick = {
                done[dhikr.id] = (done[dhikr.id] ?: 0) + 1
                val finished = left == 1
                viewModel.count(finished)
                if (finished && index < items.lastIndex) {
                    scope.launch { pager.animateScrollToPage(index + 1) }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp),
        ) {
            Text(
                if (left > 0) {
                    stringResource(R.string.repeat_left, left.toString())
                } else {
                    stringResource(R.string.repeat_done)
                },
                fontSize = 18.sp,
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            OutlinedButton(
                enabled = index > 0,
                onClick = { scope.launch { pager.animateScrollToPage(index - 1) } },
            ) { Text(stringResource(R.string.action_previous)) }
            OutlinedButton(
                enabled = index < items.lastIndex,
                onClick = { scope.launch { pager.animateScrollToPage(index + 1) } },
            ) { Text(stringResource(R.string.action_next)) }
        }
    }

    if (editing && dhikr.ownId != null) {
        DhikrEditor(
            existing = dhikr,
            onSave = { arabic, translation, repeat, source ->
                viewModel.save(dhikr.ownId, arabic, translation, repeat, source)
                editing = false
            },
            onDismiss = { editing = false },
        )
    }
    if (deleting) {
        AlertDialog(
            onDismissRequest = { deleting = false },
            title = { Text(stringResource(R.string.delete_dhikr)) },
            text = { Text(stringResource(R.string.delete_dhikr_text)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.delete(dhikr)
                        deleting = false
                    },
                ) { Text(stringResource(R.string.delete_dhikr)) }
            },
            dismissButton = {
                TextButton(onClick = { deleting = false }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }
}
