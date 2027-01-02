package com.v4x1.tawba.ui.screens

import android.Manifest
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.v4x1.tawba.R
import com.v4x1.tawba.data.AppSettings
import com.v4x1.tawba.data.ClockFormat
import com.v4x1.tawba.domain.Alert
import com.v4x1.tawba.domain.Prayer
import com.v4x1.tawba.notifications.Channels
import com.v4x1.tawba.notifications.baseNotification
import com.v4x1.tawba.notifications.canPostNotifications
import com.v4x1.tawba.notifications.post
import com.v4x1.tawba.ui.AppLanguage
import com.v4x1.tawba.ui.components.ChoiceDialog
import com.v4x1.tawba.ui.components.FadingText
import com.v4x1.tawba.ui.components.PrayerIcon
import com.v4x1.tawba.ui.components.SettingsRow
import com.v4x1.tawba.ui.components.SettingsSection
import com.v4x1.tawba.ui.components.SwitchRow
import com.v4x1.tawba.ui.components.found
import com.v4x1.tawba.ui.components.prayerFade
import com.v4x1.tawba.ui.prayerName
import com.v4x1.tawba.ui.rememberTimeFormatter
import com.v4x1.tawba.ui.theme.Gold
import com.v4x1.tawba.ui.theme.Raised

fun Context.openNotificationSettings() {
    startActivity(
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, packageName),
    )
}

/** Null when notifications work; otherwise what to do about it. */
@Composable
fun rememberNotificationFix(): (() -> Unit)? {
    val context = LocalContext.current
    var allowed by remember { mutableStateOf(context.canPostNotifications()) }
    // The answer may have changed while the user was in the phone settings.
    LifecycleResumeEffect(Unit) {
        allowed = context.canPostNotifications()
        onPauseOrDispose {}
    }
    var asked by remember { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        allowed = context.canPostNotifications()
        // Android stops showing its dialog after two refusals.
        if (!granted && asked) context.openNotificationSettings()
    }
    if (allowed) return null
    return {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !asked) {
            asked = true
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            context.openNotificationSettings()
        }
    }
}

@Composable
fun NotificationSettings(settings: AppSettings, viewModel: SettingsViewModel) {
    val context = LocalContext.current
    val reminders = settings.reminders
    val fix = rememberNotificationFix()

    SettingsSection(null) {
        if (fix != null) {
            SettingsRow(stringResource(R.string.notifications_blocked), stringResource(R.string.action_allow), fix)
        }
        SwitchRow(stringResource(R.string.setting_all_notifications), reminders.enabled) { on ->
            viewModel.update { setNotifications(on) }
        }
    }

    SettingsSection(R.string.section_alerts) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Prayer.entries.forEach { prayer ->
                AlertBar(prayer, reminders.alert(prayer), reminders.enabled) { alert ->
                    viewModel.update { setAlert(prayer, alert) }
                }
            }
        }
    }

    AnimatedVisibility(
        visible = reminders.enabled,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SettingsSection(R.string.section_daily) {
                SwitchRow(stringResource(R.string.reminder_morning), reminders.morningAdhkar) { on ->
                    viewModel.update { setMorningAdhkar(on) }
                }
                SwitchRow(stringResource(R.string.reminder_evening), reminders.eveningAdhkar) { on ->
                    viewModel.update { setEveningAdhkar(on) }
                }
                SwitchRow(stringResource(R.string.reminder_jumuah), reminders.jumuah) { on ->
                    viewModel.update { setJumuahReminder(on) }
                }
                SwitchRow(stringResource(R.string.reminder_monday_thursday), reminders.mondayThursday) { on ->
                    viewModel.update { setMondayThursday(on) }
                }
                SwitchRow(stringResource(R.string.reminder_shawwal), reminders.shawwalSix) { on ->
                    viewModel.update { setShawwalSix(on) }
                }
            }
            SettingsSection(R.string.section_events) {
                SwitchRow(stringResource(R.string.reminder_day_before), reminders.eventsDayBefore) { on ->
                    viewModel.update { setEventsDayBefore(on) }
                }
                // The hour only matters for the reminder of the day before.
                if (reminders.eventsDayBefore) {
                    val time = reminders.eventTime
                    val formatter = rememberTimeFormatter(settings.clockFormat)
                    SettingsRow(stringResource(R.string.reminder_time), formatter.format(time)) {
                        TimePickerDialog(
                            context,
                            { _, hour, minute -> viewModel.update { setEventTime(hour * 60 + minute) } },
                            time.hour,
                            time.minute,
                            settings.clockFormat == ClockFormat.H24 ||
                                settings.clockFormat == ClockFormat.SYSTEM && DateFormat.is24HourFormat(context),
                        ).show()
                    }
                }
                SwitchRow(stringResource(R.string.reminder_on_day), reminders.eventsOnTheDay) { on ->
                    viewModel.update { setEventsOnTheDay(on) }
                }
            }
            TextButton(
                onClick = {
                    val localized = AppLanguage.context(context)
                    Channels.create(localized)
                    context.post(
                        2,
                        localized.baseNotification(
                            Channels.BEEP,
                            localized.getString(R.string.test_notification),
                            localized.getString(R.string.test_notification_text),
                        ).build(),
                    )
                },
                modifier = Modifier.found(stringResource(R.string.test_notification)).heightIn(min = 48.dp),
            ) { Text(stringResource(R.string.test_notification)) }
        }
    }
}

/** One prayer's bar with how it announces itself; a tap changes that. */
@Composable
private fun AlertBar(prayer: Prayer, alert: Alert, enabled: Boolean, onSelect: (Alert) -> Unit) {
    var choosing by rememberSaveable { mutableStateOf(false) }
    val name = stringResource(prayerName(prayer, friday = false))
    val strength by animateFloatAsState(if (enabled && alert != Alert.OFF) 1f else 0.5f, label = "alert")
    // Laid out like the prayer screen: the picture and the colour start on the left in every language.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .alpha(strength)
                .clip(RoundedCornerShape(18.dp))
                .prayerFade(prayer, Raised)
                .clickable(enabled = enabled, role = Role.Button) { choosing = true }
                .heightIn(min = 52.dp)
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            PrayerIcon(prayer)
            Text(name, modifier = Modifier.weight(1f))
            FadingText(stringResource(alertName(alert))) {
                Text(it, color = Gold, style = MaterialTheme.typography.bodyMedium)
            }
            Icon(
                painterResource(R.drawable.ic_chevron_right),
                contentDescription = null,
                tint = Gold,
                modifier = Modifier.size(16.dp),
            )
        }
    }
    if (!choosing) return
    val choices = Alert.entries.filter { it != Alert.ADHAN || prayer != Prayer.SUNRISE }
    ChoiceDialog(
        title = name,
        options = choices.map { it to stringResource(alertName(it)) },
        selected = alert,
        onDismiss = { choosing = false },
        onSelect = onSelect,
    )
}

private fun alertName(alert: Alert): Int = when (alert) {
    Alert.ADHAN -> R.string.alert_adhan
    Alert.BEEP -> R.string.alert_beep
    Alert.SILENT -> R.string.alert_silent
    Alert.OFF -> R.string.alert_off
}
