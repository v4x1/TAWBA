package com.v4x1.tawba.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.v4x1.tawba.R
import com.v4x1.tawba.domain.CalendarMonth
import com.v4x1.tawba.domain.Events
import com.v4x1.tawba.domain.Hijri
import com.v4x1.tawba.domain.IslamicEvent
import com.v4x1.tawba.ui.appLanguage
import com.v4x1.tawba.ui.arabicEventName
import com.v4x1.tawba.ui.components.ScreenScaffold
import com.v4x1.tawba.ui.components.SunsetHeader
import com.v4x1.tawba.ui.eventName
import com.v4x1.tawba.ui.hijriText
import com.v4x1.tawba.ui.theme.ArabicUi
import com.v4x1.tawba.ui.theme.Cream
import com.v4x1.tawba.ui.theme.Ember
import com.v4x1.tawba.ui.theme.Gold
import com.v4x1.tawba.ui.theme.LocalSeason
import com.v4x1.tawba.ui.theme.Night
import com.v4x1.tawba.ui.theme.Rose
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun CalendarScreen(viewModel: CalendarViewModel = hiltViewModel()) {
    val current by viewModel.state.collectAsStateWithLifecycle()
    val state = current
    val language = appLanguage()
    val appLocale = LocalConfiguration.current.locales[0]
    // In Tunisia, Algeria and Morocco the Arabic month names differ, so keep the place's region.
    val locale = if (language == "ar" && state != null) Locale("ar", state.country) else appLocale

    ScreenScaffold(
        header = {
            SunsetHeader(minHeight = 165.dp) {
                if (state != null) MonthHeader(state, locale, viewModel)
            }
        },
    ) {
        if (state == null) return@ScreenScaffold
        MonthGrid(state, locale, viewModel::select)

        NearEventCard(state)
        DayCard(state, state.selected ?: state.today, locale)
        MonthEvents(state, locale, viewModel::select)
    }
}

@Composable
private fun MonthHeader(state: CalendarState, locale: Locale, viewModel: CalendarViewModel) {
    val months = stringArrayResource(R.array.hijri_months)
    val first = Hijri.of(state.month.atDay(1), state.hijriAdjustment)
    val last = Hijri.of(state.month.atEndOfMonth(), state.hijriAdjustment)
    val hijriRange = when {
        first.year != last.year -> "${months[first.month - 1]} ${first.year} – ${months[last.month - 1]} ${last.year}"
        first.month != last.month -> "${months[first.month - 1]} – ${months[last.month - 1]} ${last.year}"
        else -> "${months[first.month - 1]} ${first.year}"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 8.dp, end = 8.dp, bottom = 50.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { viewModel.move(-1) }) {
                Icon(
                    painterResource(R.drawable.ic_chevron_left),
                    contentDescription = stringResource(R.string.calendar_previous),
                    tint = Gold,
                )
            }
            Text(
                DateTimeFormatter.ofPattern("LLLL yyyy", locale).format(state.month)
                    .replaceFirstChar { it.titlecase(locale) },
                fontSize = 30.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() },
            )
            IconButton(onClick = { viewModel.move(1) }) {
                Icon(
                    painterResource(R.drawable.ic_chevron_right),
                    contentDescription = stringResource(R.string.calendar_next),
                    tint = Gold,
                )
            }
        }
        Text(hijriRange, color = Gold, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
        TextButton(onClick = viewModel::today) { Text(stringResource(R.string.calendar_today), color = Cream) }
    }
}

@Composable
private fun MonthGrid(state: CalendarState, locale: Locale, onSelect: (LocalDate) -> Unit) {
    val style = if (locale.language == "ar") TextStyle.NARROW else TextStyle.SHORT
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(LocalSeason.current.surface)
            .padding(5.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            DayOfWeek.entries.forEach { day ->
                Text(
                    day.getDisplayName(style, locale),
                    color = Gold,
                    fontSize = 12.sp,
                    maxLines = 1,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        CalendarMonth.weeks(state.month).forEach { week ->
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                week.forEach { date ->
                    if (date == null) {
                        Spacer(Modifier.weight(1f))
                    } else {
                        DayCell(state, date, Modifier.weight(1f)) { onSelect(date) }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCell(state: CalendarState, date: LocalDate, modifier: Modifier, onClick: () -> Unit) {
    val hijri = Hijri.of(date, state.hijriAdjustment)
    val events = Events.on(date, state.events, state.hijriAdjustment)
    val isSelected = date == state.selected
    val isToday = date == state.today
    val shape = RoundedCornerShape(12.dp)
    val background = when {
        isSelected -> Gold
        isToday -> Rose
        else -> Color(0x14B08CFF)
    }
    val text = if (isSelected) Night else Cream
    val months = stringArrayResource(R.array.hijri_months)
    val names = events.mapNotNull { eventName(it.id) }.map { stringResource(it) }
    val description = listOf("${date.dayOfMonth}, ${hijri.day} ${months[hijri.month - 1]}")
        .plus(names)
        .joinToString()

    Column(
        modifier = modifier
            .clip(shape)
            .background(background)
            .then(if (date.dayOfWeek == DayOfWeek.FRIDAY) Modifier.border(2.dp, Ember, shape) else Modifier)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) {
                contentDescription = description
                selected = isSelected
            }
            .heightIn(min = 52.dp)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(date.dayOfMonth.toString(), color = text, fontSize = 17.sp)
        Text(hijri.day.toString(), color = text, fontSize = 11.sp)
        Box(
            Modifier
                .size(5.dp)
                .clip(CircleShape)
                .background(if (events.isEmpty()) Color.Transparent else if (isSelected) Night else Gold),
        )
    }
}

/** Today's or tomorrow's event, in the golden card of the design. */
@Composable
private fun NearEventCard(state: CalendarState) {
    val today = Events.startingOn(state.today, state.events, state.hijriAdjustment)
    val tomorrow = Events.startingOn(state.today.plusDays(1), state.events, state.hijriAdjustment)
    val event = today.firstOrNull() ?: tomorrow.firstOrNull() ?: return
    val isToday = today.isNotEmpty()
    val name = eventName(event.id) ?: return
    val arabic = arabicEventName(event.id) ?: return

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.linearGradient(listOf(Gold, Ember)))
            .padding(18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(R.drawable.ic_notify), contentDescription = null, tint = Night)
        Spacer(Modifier.width(14.dp))
        Column {
            val template = if (isToday) R.string.calendar_today_is else R.string.calendar_tomorrow_is
            Text(stringResource(template, stringResource(name)), color = Night, fontSize = 18.sp)
            if (appLanguage() != "ar") {
                val arabicTemplate = if (isToday) R.string.arabic_today_is else R.string.arabic_tomorrow_is
                Text(
                    stringResource(arabicTemplate, stringResource(arabic)),
                    color = Night,
                    fontFamily = ArabicUi,
                    fontSize = 17.sp,
                )
            }
        }
    }
}

@Composable
private fun DayCard(state: CalendarState, date: LocalDate, locale: Locale) {
    val hijri = Hijri.of(date, state.hijriAdjustment)
    val events = Events.on(date, state.events, state.hijriAdjustment)
    val fastDay = state.suggestMondayThursday && Events.isVoluntaryFastDay(date, state.hijriAdjustment)
    // The six days can be any days of Shawwal after the Eid.
    val shawwal = state.suggestShawwalSix && hijri.month == 10 && hijri.day > 1
    val friday = date.dayOfWeek == DayOfWeek.FRIDAY
    // An ordinary day has nothing to tell beyond what the grid shows.
    if (events.isEmpty() && !friday && !fastDay && !shawwal) return

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(LocalSeason.current.surface)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", locale).format(date)
                .replaceFirstChar { it.titlecase(locale) },
            style = MaterialTheme.typography.titleMedium,
        )
        Text(hijriText(hijri), color = Gold)
        events.forEach { EventName(it) }
        if (friday) {
            Text(stringResource(R.string.calendar_friday) + " · " + stringResource(R.string.event_jumuah_note))
        }
        if (fastDay || shawwal) {
            Text(stringResource(R.string.fast_optional), style = MaterialTheme.typography.bodyMedium)
        }
        if (date > state.today) {
            Text(stringResource(R.string.calendar_expected), style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun EventName(event: IslamicEvent) {
    val name = eventName(event.id) ?: return
    val arabic = arabicEventName(event.id) ?: return
    Text(stringResource(name), fontSize = 18.sp)
    if (appLanguage() != "ar") {
        Text(stringResource(arabic), fontFamily = ArabicUi, color = Gold)
    }
}

/** The events that begin in the month shown. */
@Composable
private fun MonthEvents(state: CalendarState, locale: Locale, onSelect: (LocalDate) -> Unit) {
    val events = CalendarMonth.events(state.month, state.events, state.hijriAdjustment)
        .filter { (_, event) -> eventName(event.id) != null }
    if (events.isEmpty()) return
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(LocalSeason.current.surface)
            .padding(vertical = 10.dp),
    ) {
        Text(
            stringResource(R.string.calendar_events_month),
            color = Gold,
            modifier = Modifier
                .padding(horizontal = 18.dp, vertical = 6.dp)
                .semantics { heading() },
        )
        events.forEach { (date, event) ->
            val name = eventName(event.id) ?: return@forEach
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button) { onSelect(date) }
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 18.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(name), Modifier.weight(1f))
                Text(DateTimeFormatter.ofPattern("d MMM", locale).format(date), color = Gold)
            }
        }
    }
}
