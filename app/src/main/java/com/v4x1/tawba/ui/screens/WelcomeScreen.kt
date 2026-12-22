package com.v4x1.tawba.ui.screens

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.v4x1.tawba.R
import com.v4x1.tawba.ui.appLanguage
import com.v4x1.tawba.ui.components.ScreenScaffold
import com.v4x1.tawba.ui.components.SettingsRow
import com.v4x1.tawba.ui.components.SettingsSection
import com.v4x1.tawba.ui.components.TitleHeader
import com.v4x1.tawba.ui.displayName

private const val STEPS = 5

/** The first launch: language, location, method, notifications and battery. Every step can be skipped. */
@Composable
fun WelcomeScreen(
    onOpenLocation: () -> Unit,
    onDone: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val place by viewModel.place.collectAsStateWithLifecycle()
    var step by rememberSaveable { mutableIntStateOf(0) }
    val context = LocalContext.current

    fun next() {
        if (step < STEPS - 1) {
            step++
        } else {
            viewModel.update { setOnboarded() }
            onDone()
        }
    }
    BackHandler(enabled = step > 0) { step-- }

    ScreenScaffold(
        header = { TitleHeader(stringResource(R.string.wordmark), stringResource(R.string.welcome_title)) },
    ) {
        Text(
            stringResource(R.string.welcome_step, (step + 1).toString(), STEPS.toString()),
            style = MaterialTheme.typography.bodySmall,
        )
        when (step) {
            0 -> {
                Title(R.string.welcome_language)
                SettingsSection(R.string.section_app) { LanguageRow() }
            }
            1 -> {
                Title(R.string.welcome_location)
                Explanation(R.string.welcome_location_text)
                SettingsSection(R.string.section_prayer) {
                    SettingsRow(
                        stringResource(R.string.setting_location),
                        place?.displayName(appLanguage()) ?: stringResource(R.string.action_choose_location),
                        onOpenLocation,
                    )
                }
            }
            2 -> {
                Title(R.string.welcome_method)
                Explanation(R.string.welcome_method_text)
                SettingsSection(R.string.section_prayer) { CalculationRows(settings, place?.country, viewModel) }
            }
            3 -> {
                Title(R.string.welcome_notifications)
                Explanation(R.string.welcome_notifications_text)
                val fix = rememberNotificationFix()
                Button(onClick = { fix?.invoke() }, enabled = fix != null) {
                    Text(stringResource(if (fix != null) R.string.action_allow else R.string.welcome_allowed))
                }
                ExactAlarmButton()
            }
            else -> {
                Title(R.string.welcome_battery)
                Explanation(R.string.welcome_battery_text)
                Button(onClick = { context.openBatterySettings() }) {
                    Text(stringResource(R.string.welcome_battery_button))
                }
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = ::next) { Text(stringResource(R.string.welcome_skip)) }
            Button(onClick = ::next, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(if (step < STEPS - 1) R.string.action_next else R.string.welcome_finish))
            }
        }
    }
}

@Composable
private fun Title(text: Int) {
    Text(stringResource(text), style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
}

@Composable
private fun Explanation(text: Int) {
    Text(stringResource(text), textAlign = TextAlign.Center)
}

/** Android 12 asks the user to allow exact alarms; newer versions grant it to this kind of app. */
@Composable
private fun ExactAlarmButton() {
    if (Build.VERSION.SDK_INT != Build.VERSION_CODES.S && Build.VERSION.SDK_INT != Build.VERSION_CODES.S_V2) return
    val context = LocalContext.current
    val manager = remember { context.getSystemService(android.app.AlarmManager::class.java) }
    var allowed by remember { mutableStateOf(manager.canScheduleExactAlarms()) }
    LifecycleResumeEffect(Unit) {
        allowed = manager.canScheduleExactAlarms()
        onPauseOrDispose {}
    }
    Button(
        enabled = !allowed,
        onClick = {
            context.open(
                Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.fromParts("package", context.packageName, null)),
            )
        },
    ) { Text(stringResource(if (allowed) R.string.welcome_allowed else R.string.welcome_allow_alarms)) }
}

private fun Context.openBatterySettings() {
    open(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
}

private fun Context.open(intent: Intent) {
    try {
        startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)))
    }
}
