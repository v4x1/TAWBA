package com.v4x1.tawba.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.v4x1.tawba.R
import com.v4x1.tawba.domain.Prayer
import com.v4x1.tawba.ui.appLanguage
import com.v4x1.tawba.ui.components.FadingText
import com.v4x1.tawba.ui.components.ScreenScaffold
import com.v4x1.tawba.ui.components.SunsetHeader
import com.v4x1.tawba.ui.components.turnPage
import com.v4x1.tawba.ui.displayName
import com.v4x1.tawba.ui.prayerName
import com.v4x1.tawba.ui.theme.Cream
import com.v4x1.tawba.ui.theme.Ember
import com.v4x1.tawba.ui.theme.Gold
import com.v4x1.tawba.ui.theme.LocalSeason
import com.v4x1.tawba.ui.theme.Night
import com.v4x1.tawba.ui.use24Hour
import java.time.DayOfWeek
import java.time.format.DateTimeFormatter
import java.util.Locale

/** All prayer times of one month in a table. */
@Composable
fun TimetableScreen(onBack: () -> Unit, viewModel: TimetableViewModel = hiltViewModel()) {
    val current by viewModel.state.collectAsStateWithLifecycle()
    val state = current
    val language = appLanguage()
    val appLocale = LocalConfiguration.current.locales[0]
    // In Tunisia, Algeria and Morocco the Arabic month names differ, so keep the place's region.
    val locale = if (language == "ar" && state != null) Locale("ar", state.place.country) else appLocale

    // The month arrows sit on a shade, so that they read against the sky.
    val arrows = IconButtonDefaults.iconButtonColors(containerColor = Night.copy(alpha = 0.45f))
    ScreenScaffold(
        header = {
            SunsetHeader(minHeight = 165.dp) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 8.dp, end = 8.dp, bottom = 50.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        stringResource(R.string.timetable_title),
                        color = Gold,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                    if (state != null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(onClick = { viewModel.move(-1) }, colors = arrows) {
                                Icon(
                                    painterResource(R.drawable.ic_chevron_left),
                                    contentDescription = stringResource(R.string.calendar_previous),
                                    tint = Gold,
                                )
                            }
                            val title = DateTimeFormatter.ofPattern("LLLL yyyy", locale).format(state.month)
                                .replaceFirstChar { it.titlecase(locale) }
                            FadingText(title, Modifier.weight(1f)) {
                                Text(
                                    it,
                                    fontSize = 28.sp,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.semantics { heading() },
                                )
                            }
                            IconButton(onClick = { viewModel.move(1) }, colors = arrows) {
                                Icon(
                                    painterResource(R.drawable.ic_chevron_right),
                                    contentDescription = stringResource(R.string.calendar_next),
                                    tint = Gold,
                                )
                            }
                        }
                        Text(state.place.displayName(language), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        },
    ) {
        if (state != null) {
            AnimatedContent(
                targetState = state,
                contentKey = { it.month },
                transitionSpec = { turnPage(forward = targetState.month > initialState.month) },
                label = "month",
            ) { shown -> Table(shown) }
        }
        TextButton(onClick = onBack) { Text(stringResource(R.string.action_back)) }
    }
}

@Composable
private fun Table(state: TimetableState) {
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    // AM and PM are left out to fit seven columns; the headings say which half of the day it is.
    val use24 = use24Hour(context, state.clockFormat)
    val formatter = DateTimeFormatter.ofPattern(if (use24) "HH:mm" else "h:mm", locale)
    // The columns grow with the font size; the table then scrolls sideways.
    val dayWidth = with(LocalDensity.current) { 34.sp.toDp() }
    val timeWidth = with(LocalDensity.current) { 47.sp.toDp() }
    // A column is as wide as its heading where that is longer than a time, so no name is cut off.
    val measurer = rememberTextMeasurer()
    val headingStyle = LocalTextStyle.current.copy(fontSize = 10.sp)
    val headings = Prayer.entries.map { stringResource(prayerName(it, friday = false)) }
    val widths = headings.map { name ->
        val text = with(LocalDensity.current) { measurer.measure(name, headingStyle).size.width.toDp() }
        maxOf(timeWidth, text + 6.dp)
    }
    val scroll = rememberScrollState()

    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .background(LocalSeason.current.surface)
            .horizontalScroll(scroll)
            .padding(horizontal = 4.dp, vertical = 8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Cell(stringResource(R.string.timetable_day), dayWidth, Gold, 10)
            headings.forEachIndexed { column, name -> Cell(name, widths[column], Gold, 10) }
        }
        state.days.forEachIndexed { row, day ->
            val today = day.date == state.today
            val friday = day.date.dayOfWeek == DayOfWeek.FRIDAY
            val color = if (today) Night else Cream
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        when {
                            today -> Brush.horizontalGradient(listOf(Gold, Ember))
                            row % 2 == 1 -> SolidColor(Cream.copy(alpha = 0.05f))
                            else -> SolidColor(Color.Transparent)
                        },
                    )
                    .then(if (today) Modifier.testTag("today-row") else Modifier)
                    .semantics(mergeDescendants = true) {}
                    .heightIn(min = 30.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Fridays are marked in the day column.
                Cell(day.date.dayOfMonth.toString(), dayWidth, if (friday && !today) Ember else color, 13)
                Prayer.entries.forEach { prayer ->
                    Cell(formatter.format(day.at(prayer).atZone(state.zone)), widths[prayer.ordinal], color, 13)
                }
            }
        }
    }
}

@Composable
private fun Cell(text: String, width: Dp, color: Color, size: Int) {
    Text(
        text,
        color = color,
        fontSize = size.sp,
        textAlign = TextAlign.Center,
        maxLines = 1,
        softWrap = false,
        modifier = Modifier.width(width),
    )
}
