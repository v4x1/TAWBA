package com.v4x1.tawba.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.v4x1.tawba.R
import com.v4x1.tawba.data.ClockFormat
import com.v4x1.tawba.domain.DayTimes
import com.v4x1.tawba.domain.Prayer
import com.v4x1.tawba.domain.Season
import com.v4x1.tawba.ui.appLanguage
import com.v4x1.tawba.ui.components.PrayerIcon
import com.v4x1.tawba.ui.components.RollingText
import com.v4x1.tawba.ui.components.ScreenScaffold
import com.v4x1.tawba.ui.components.SunsetHeader
import com.v4x1.tawba.ui.components.appear
import com.v4x1.tawba.ui.components.prayerFade
import com.v4x1.tawba.ui.countdown
import com.v4x1.tawba.ui.displayName
import com.v4x1.tawba.ui.hijriText
import com.v4x1.tawba.ui.methodName
import com.v4x1.tawba.ui.prayerName
import com.v4x1.tawba.ui.rememberTimeFormatter
import com.v4x1.tawba.ui.theme.ArabicUi
import com.v4x1.tawba.ui.theme.Cream
import com.v4x1.tawba.ui.theme.Ember
import com.v4x1.tawba.ui.theme.Gold
import com.v4x1.tawba.ui.theme.LocalSeason
import com.v4x1.tawba.ui.theme.Night
import com.v4x1.tawba.ui.theme.headingFont
import com.v4x1.tawba.ui.theme.skyFor
import com.v4x1.tawba.ui.time
import java.time.DayOfWeek
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun PrayerScreen(
    onOpenSettings: () -> Unit,
    onOpenLocation: () -> Unit,
    onOpenTimetable: () -> Unit,
    viewModel: PrayerViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val ready = state as? PrayerUiState.Ready
    // What had to be read first fades in; what was already there is simply shown.
    val arriving = remember { state is PrayerUiState.Loading }

    ScreenScaffold(
        header = {
            SunsetHeader(minHeight = 300.dp, art = ready?.moment?.current?.let(::skyFor)) {
                Column(Modifier.fillMaxWidth()) {
                    TopRow(ready?.place?.displayName(appLanguage()), onOpenLocation, onOpenSettings)
                    if (ready != null) Box(Modifier.appear(arriving)) { HeaderInfo(ready) }
                }
            }
        },
    ) {
        when (val current = state) {
            PrayerUiState.Loading -> Unit
            PrayerUiState.NoPlace -> NoPlaceCard(onOpenLocation)
            is PrayerUiState.Ready -> {
                if (current.day == null) {
                    Text(stringResource(R.string.times_unavailable), textAlign = TextAlign.Center)
                } else {
                    NotificationBanner()
                    // Only what the list shows, so that it is not redrawn at every second of the countdown.
                    PrayerList(
                        day = current.day,
                        now = current.moment?.current,
                        friday = current.date.dayOfWeek == DayOfWeek.FRIDAY,
                        zoneId = current.zone.id,
                        clockFormat = current.clockFormat,
                        modifier = Modifier.appear(arriving),
                    )
                    OutlinedButton(onClick = onOpenTimetable, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.timetable_title))
                    }
                }
            }
        }
    }

    ready?.suggestion?.let { suggestion ->
        val name = stringResource(methodName(suggestion.method))
        AlertDialog(
            onDismissRequest = { viewModel.answer(suggestion, accept = false) },
            title = { Text(stringResource(R.string.method_change_title)) },
            text = { Text(stringResource(R.string.method_change_text, name)) },
            confirmButton = {
                TextButton(onClick = { viewModel.answer(suggestion, accept = true) }) {
                    Text(stringResource(R.string.method_change_accept))
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.answer(suggestion, accept = false) }) {
                    Text(stringResource(R.string.method_change_keep))
                }
            },
        )
    }
}

@Composable
private fun TopRow(city: String?, onOpenLocation: () -> Unit, onOpenSettings: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(R.string.wordmark), fontFamily = headingFont, fontSize = 26.sp, color = Cream)
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
            if (city != null) {
                Text(
                    city,
                    color = Cream,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(
                            onClickLabel = stringResource(R.string.action_change_location),
                            onClick = onOpenLocation,
                        )
                        .padding(horizontal = 12.dp, vertical = 14.dp),
                )
            }
        }
        FilledIconButton(
            onClick = onOpenSettings,
            modifier = Modifier.size(48.dp),
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = Night.copy(alpha = 0.45f),
                contentColor = Gold,
            ),
        ) {
            Icon(painterResource(R.drawable.ic_settings), contentDescription = stringResource(R.string.action_settings))
        }
    }
}

@Composable
private fun HeaderInfo(state: PrayerUiState.Ready) {
    val locale = LocalConfiguration.current.locales[0]
    val friday = state.date.dayOfWeek == DayOfWeek.FRIDAY
    // In Tunisia, Algeria and Morocco the Arabic month names differ, so keep the place's region.
    val dateLocale = if (locale.language == "ar") java.util.Locale("ar", state.place.country) else locale
    val gregorian = DateTimeFormatter.ofPattern("EEEE d MMMM", dateLocale).format(state.date)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 24.dp, end = 24.dp, bottom = 78.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val season = LocalSeason.current.season
        val moment = state.moment
        val formatter = rememberTimeFormatter(state.clockFormat)
        val day = state.day
        val hijriText = hijriText(state.hijri)

        // In Ramadan the big number counts down to the meal that breaks the fast.
        val fasting = season == Season.RAMADAN && day != null &&
            state.now >= day.at(Prayer.FAJR) && state.now < day.at(Prayer.MAGHRIB)
        val eid = season == Season.EID_FITR || season == Season.EID_ADHA

        if (eid) {
            val fitr = season == Season.EID_FITR
            val name = stringResource(if (fitr) R.string.event_eid_fitr else R.string.event_eid_adha)
            Text("$name · $hijriText", fontSize = 16.sp, textAlign = TextAlign.Center)
            Text(
                stringResource(if (fitr) R.string.greeting_fitr else R.string.greeting_adha),
                fontFamily = headingFont,
                fontSize = 40.sp,
                color = Color.White,
                textAlign = TextAlign.Center,
            )
            if (!fitr || state.hijri.day == 1) {
                Text(
                    stringResource(if (fitr) R.string.zakat_note else R.string.takbir_note),
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            if (moment != null) {
                val nextFriday = moment.nextAt.atZone(state.zone).dayOfWeek == DayOfWeek.FRIDAY
                val (main, seconds) = countdown(state.now, moment.nextAt)
                Text(
                    stringResource(R.string.next_prayer, stringResource(prayerName(moment.next, nextFriday))) +
                        "  \u2066$main$seconds\u2069",
                    fontSize = 17.sp,
                    color = Gold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        } else if (moment != null) {
            val nextFriday = moment.nextAt.atZone(state.zone).dayOfWeek == DayOfWeek.FRIDAY
            val target = if (fasting && day != null) day.at(Prayer.MAGHRIB) else moment.nextAt
            Text(
                if (fasting) {
                    stringResource(R.string.iftar_in)
                } else {
                    stringResource(R.string.next_prayer, stringResource(prayerName(moment.next, nextFriday)))
                },
                fontSize = 17.sp,
                textAlign = TextAlign.Center,
            )
            val (main, seconds) = countdown(state.now, target)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row {
                    RollingText(
                        main,
                        LocalTextStyle.current.merge(TextStyle(fontSize = 76.sp, color = Color.White)),
                        Modifier.alignByBaseline(),
                    )
                    RollingText(
                        seconds,
                        LocalTextStyle.current.merge(TextStyle(fontSize = 24.sp, color = Cream)),
                        Modifier.alignByBaseline(),
                    )
                }
            }
        }

        if (season == Season.RAMADAN && day != null) {
            // Suhoor ends when the next Fajr begins.
            val fajr = if (state.now < day.at(Prayer.FAJR)) day.at(Prayer.FAJR) else state.tomorrow?.at(Prayer.FAJR)
            if (fajr != null) {
                Text(
                    stringResource(R.string.suhoor_ends, formatter.time(fajr, state.zone)),
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                )
            }
        }
        Text(
            if (eid) gregorian else stringResource(R.string.date_line, hijriText, gregorian),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
        )
        if (friday) {
            Text(stringResource(R.string.prayer_jumuah), color = Gold, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun NotificationBanner() {
    val fix = rememberNotificationFix()
    AnimatedVisibility(visible = fix != null, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(LocalSeason.current.surface)
            .padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(R.string.notifications_blocked),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = { fix?.invoke() }) { Text(stringResource(R.string.action_allow)) }
    }
    }
}

@Composable
private fun NoPlaceCard(onOpenLocation: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(LocalSeason.current.surface)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            stringResource(R.string.no_place_title),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        Text(
            stringResource(R.string.no_place_text),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
        )
        Button(onClick = onOpenLocation) { Text(stringResource(R.string.action_choose_location)) }
    }
}

/**
 * The prayer list is never mirrored: in Arabic the name stays on the left and the time on the right,
 * as the design requires.
 */
@Composable
private fun PrayerList(
    day: DayTimes,
    now: Prayer?,
    friday: Boolean,
    zoneId: String,
    clockFormat: ClockFormat,
    modifier: Modifier = Modifier,
) {
    val arabic = appLanguage() == "ar"
    val formatter = rememberTimeFormatter(clockFormat)
    val zone = remember(zoneId) { ZoneId.of(zoneId) }
    val timeWidth = with(LocalDensity.current) { 92.sp.toDp() }

    val surface = LocalSeason.current.surface
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Prayer.entries.forEach { prayer ->
                val current = now == prayer
                // The gold flows from one prayer to the next.
                val lit by animateFloatAsState(if (current) 1f else 0f, tween(700), label = "current")
                val textColor = lerp(Cream, Night, lit)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .prayerFade(prayer, surface)
                        .then(
                            if (lit > 0f) {
                                Modifier.background(Brush.horizontalGradient(listOf(Gold, Ember)), alpha = lit)
                            } else {
                                Modifier
                            },
                        )
                        .semantics(mergeDescendants = true) { selected = current }
                        .heightIn(min = 52.dp)
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    PrayerIcon(prayer, textColor)
                    // One name, in the app's language. In Arabic it stays on the left, as the design asks.
                    Text(
                        stringResource(prayerName(prayer, friday)),
                        fontSize = if (arabic) 20.sp else 17.sp,
                        fontFamily = if (arabic) ArabicUi else null,
                        color = textColor,
                        modifier = Modifier
                            .testTag("name-${prayer.name}")
                            .weight(1f),
                    )
                    Text(
                        formatter.time(day.at(prayer), zone),
                        fontSize = 20.sp,
                        color = textColor,
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        softWrap = false,
                        // The same width on every row, so that the other columns stay aligned.
                        modifier = Modifier
                            .widthIn(min = timeWidth)
                            .testTag("time-${prayer.name}"),
                    )
                }
            }
        }
    }
}
