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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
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
import com.v4x1.tawba.ui.components.ChoiceRow
import com.v4x1.tawba.ui.components.SettingsRow
import com.v4x1.tawba.ui.components.SettingsSection
import com.v4x1.tawba.ui.components.SwitchRow
import com.v4x1.tawba.ui.prayerName
import com.v4x1.tawba.ui.rememberTimeFormatter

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

    SettingsSection(R.string.section_notifications) {
        if (fix != null) {
            SettingsRow(stringResource(R.string.notifications_blocked), stringResource(R.string.action_allow), fix)
        }
        SwitchRow(stringResource(R.string.setting_all_notifications), reminders.enabled) { on ->
            viewModel.update { setNotifications(on) }
        }
        if (!reminders.enabled) return@SettingsSection

        Prayer.entries.forEach { prayer ->
            val choices = Alert.entries.filter { it != Alert.ADHAN || prayer != Prayer.SUNRISE }
            ChoiceRow(
                label = stringResource(prayerName(prayer, friday = false)),
                options = choices.map { it to stringResource(alertName(it)) },
                selected = reminders.alert(prayer),
                onSelect = { alert -> viewModel.update { setAlert(prayer, alert) } },
            )
        }
        SwitchRow(stringResource(R.string.reminder_day_before), reminders.eventsDayBefore) { on ->
            viewModel.update { setEventsDayBefore(on) }
        }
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
        SwitchRow(stringResource(R.string.reminder_on_day), reminders.eventsOnTheDay) { on ->
            viewModel.update { setEventsOnTheDay(on) }
        }
        SwitchRow(stringResource(R.string.reminder_jumuah), reminders.jumuah) { on ->
            viewModel.update { setJumuahReminder(on) }
        }
        SwitchRow(stringResource(R.string.reminder_morning), reminders.morningAdhkar) { on ->
            viewModel.update { setMorningAdhkar(on) }
        }
        SwitchRow(stringResource(R.string.reminder_evening), reminders.eveningAdhkar) { on ->
            viewModel.update { setEveningAdhkar(on) }
        }
        SwitchRow(stringResource(R.string.reminder_monday_thursday), reminders.mondayThursday) { on ->
            viewModel.update { setMondayThursday(on) }
        }
        SwitchRow(stringResource(R.string.reminder_shawwal), reminders.shawwalSix) { on ->
            viewModel.update { setShawwalSix(on) }
        }
        SettingsRow(stringResource(R.string.test_notification), "") {
            val localized = ContextCompat.getContextForLanguage(context)
            Channels.create(localized)
            context.post(
                2,
                localized.baseNotification(
                    Channels.BEEP,
                    localized.getString(R.string.test_notification),
                    localized.getString(R.string.test_notification_text),
                ).build(),
            )
        }
    }
}

private fun alertName(alert: Alert): Int = when (alert) {
    Alert.ADHAN -> R.string.alert_adhan
    Alert.BEEP -> R.string.alert_beep
    Alert.SILENT -> R.string.alert_silent
    Alert.OFF -> R.string.alert_off
}
