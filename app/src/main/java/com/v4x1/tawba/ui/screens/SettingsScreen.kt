package com.v4x1.tawba.ui.screens

import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.v4x1.tawba.BuildConfig
import com.v4x1.tawba.R
import com.v4x1.tawba.data.AppSettings
import com.v4x1.tawba.data.ArabicTextSize
import com.v4x1.tawba.data.ClockFormat
import com.v4x1.tawba.domain.HighLatitude
import com.v4x1.tawba.domain.Method
import com.v4x1.tawba.domain.Prayer
import com.v4x1.tawba.ui.appLanguage
import com.v4x1.tawba.ui.components.ChoiceRow
import com.v4x1.tawba.ui.components.ScreenScaffold
import com.v4x1.tawba.ui.components.SettingsRow
import com.v4x1.tawba.ui.components.SettingsSection
import com.v4x1.tawba.ui.components.Stepper
import com.v4x1.tawba.ui.components.SwitchRow
import com.v4x1.tawba.ui.components.TitleHeader
import com.v4x1.tawba.ui.displayName
import com.v4x1.tawba.ui.methodName
import com.v4x1.tawba.ui.prayerName

/** "+2", "0" or "−1", with the digits 0-9 in every language. */
private fun signed(value: Int): String = if (value > 0) "+$value" else value.toString()

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenLocation: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val place by viewModel.place.collectAsStateWithLifecycle()

    ScreenScaffold(
        header = {
            TitleHeader(stringResource(R.string.settings_title), stringResource(R.string.settings_subtitle))
        },
    ) {
        NotificationSettings(settings, viewModel)

        SettingsSection(R.string.section_prayer) {
            SettingsRow(
                stringResource(R.string.setting_location),
                place?.displayName(appLanguage()) ?: stringResource(R.string.not_set),
                onOpenLocation,
            )
            CalculationRows(settings, place?.country, viewModel)
            AdjustMinutesRow(settings, viewModel)
        }

        SettingsSection(R.string.section_calendar) {
            ChoiceRow(
                label = stringResource(R.string.setting_hijri),
                options = (-2..2).map { it to signed(it) },
                selected = settings.hijriAdjustment,
                onSelect = { days -> viewModel.update { setHijriAdjustment(days) } },
            )
        }

        SettingsSection(R.string.section_app) {
            LanguageRow()
            ChoiceRow(
                label = stringResource(R.string.setting_clock),
                options = listOf(
                    ClockFormat.SYSTEM to stringResource(R.string.clock_system),
                    ClockFormat.H24 to stringResource(R.string.clock_24),
                    ClockFormat.H12 to stringResource(R.string.clock_12),
                ),
                selected = settings.clockFormat,
                onSelect = { format -> viewModel.update { setClockFormat(format) } },
            )
            ChoiceRow(
                label = stringResource(R.string.setting_text_size),
                options = listOf(
                    ArabicTextSize.SMALL to stringResource(R.string.size_small),
                    ArabicTextSize.MEDIUM to stringResource(R.string.size_medium),
                    ArabicTextSize.LARGE to stringResource(R.string.size_large),
                    ArabicTextSize.EXTRA_LARGE to stringResource(R.string.size_extra_large),
                ),
                selected = settings.arabicTextSize,
                onSelect = { size -> viewModel.update { setArabicTextSize(size) } },
            )
            SwitchRow(stringResource(R.string.setting_seasonal), settings.seasonalThemes) { on ->
                viewModel.update { setSeasonalThemes(on) }
            }
        }

        SettingsSection(R.string.section_sound) {
            SwitchRow(stringResource(R.string.setting_vibration), settings.vibration) { on ->
                viewModel.update { setVibration(on) }
            }
            SwitchRow(stringResource(R.string.setting_sounds), settings.soundEffects) { on ->
                viewModel.update { setSoundEffects(on) }
            }
        }

        SettingsSection(R.string.section_widgets) {
            SwitchRow(stringResource(R.string.setting_widget_font), settings.widgetAppFont) { on ->
                viewModel.update { setWidgetAppFont(on) }
            }
            Text(
                stringResource(R.string.setting_widget_font_about),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(16.dp, 0.dp, 16.dp, 8.dp),
            )
        }

        AboutSection()
        ResetButton(viewModel)

        TextButton(onClick = onBack) { Text(stringResource(R.string.action_back)) }
    }
}

@Composable
fun CalculationRows(settings: AppSettings, country: String?, viewModel: SettingsViewModel) {
    val calculation = settings.calculation
    ChoiceRow(
        label = stringResource(R.string.setting_method),
        options = Method.entries.map { it to stringResource(methodName(it)) },
        selected = calculation.method,
        onSelect = { method -> viewModel.update { setMethod(method, country) } },
    )
    if (calculation.method == Method.CUSTOM) {
        val fajr = calculation.customFajr
        val isha = calculation.customIsha
        Column(Modifier.padding(horizontal = 16.dp)) {
            Stepper(
                stringResource(R.string.setting_fajr_angle),
                "$fajr°",
                onMinus = { viewModel.update { setCustomAngles(fajr - 0.5, isha) } },
                onPlus = { viewModel.update { setCustomAngles(fajr + 0.5, isha) } },
            )
            Stepper(
                stringResource(R.string.setting_isha_angle),
                "$isha°",
                onMinus = { viewModel.update { setCustomAngles(fajr, isha - 0.5) } },
                onPlus = { viewModel.update { setCustomAngles(fajr, isha + 0.5) } },
            )
        }
    }
    ChoiceRow(
        label = stringResource(R.string.setting_asr),
        options = listOf(
            false to stringResource(R.string.asr_standard),
            true to stringResource(R.string.asr_hanafi),
        ),
        selected = calculation.hanafiAsr,
        onSelect = { hanafi -> viewModel.update { setHanafiAsr(hanafi) } },
    )
    ChoiceRow(
        label = stringResource(R.string.setting_high_latitude),
        options = listOf(
            HighLatitude.AUTOMATIC to stringResource(R.string.latitude_automatic),
            HighLatitude.MIDDLE_OF_NIGHT to stringResource(R.string.latitude_middle),
            HighLatitude.SEVENTH_OF_NIGHT to stringResource(R.string.latitude_seventh),
            HighLatitude.TWILIGHT_ANGLE to stringResource(R.string.latitude_angle),
        ),
        selected = calculation.highLatitude,
        onSelect = { rule -> viewModel.update { setHighLatitude(rule) } },
    )
}

@Composable
private fun AdjustMinutesRow(settings: AppSettings, viewModel: SettingsViewModel) {
    var open by rememberSaveable { mutableStateOf(false) }
    val adjustments = settings.calculation.adjustments
    val changed = adjustments.values.count { it != 0 }
    SettingsRow(
        stringResource(R.string.setting_adjust),
        if (changed == 0) "0" else stringResource(R.string.adjusted),
    ) { open = true }
    if (!open) return
    AlertDialog(
        onDismissRequest = { open = false },
        title = { Text(stringResource(R.string.setting_adjust)) },
        confirmButton = { TextButton(onClick = { open = false }) { Text(stringResource(R.string.action_done)) } },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Prayer.entries.forEach { prayer ->
                    val minutes = adjustments[prayer] ?: 0
                    Stepper(
                        stringResource(prayerName(prayer, friday = false)),
                        signed(minutes),
                        onMinus = { viewModel.update { setAdjustment(prayer, minutes - 1) } },
                        onPlus = { viewModel.update { setAdjustment(prayer, minutes + 1) } },
                    )
                }
            }
        },
    )
}

@Composable
fun LanguageRow() {
    // An empty tag means "follow the phone language".
    val current = AppCompatDelegate.getApplicationLocales().toLanguageTags().substringBefore('-')
    ChoiceRow(
        label = stringResource(R.string.setting_language),
        options = listOf(
            "" to stringResource(R.string.language_system),
            "en" to stringResource(R.string.language_en),
            "fr" to stringResource(R.string.language_fr),
            "ar" to stringResource(R.string.language_ar),
        ),
        selected = current,
        onSelect = { AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(it)) },
    )
}

@Composable
private fun AboutSection() {
    SettingsSection(R.string.section_about) {
        val lines = listOf(
            stringResource(R.string.about_version, BuildConfig.VERSION_NAME),
            stringResource(R.string.about_times),
            stringResource(R.string.about_cities),
            stringResource(R.string.about_fonts),
            stringResource(R.string.about_adhkar),
            stringResource(R.string.about_privacy),
        )
        lines.forEach {
            Text(it, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(16.dp, 4.dp))
        }
    }
}

@Composable
private fun ResetButton(viewModel: SettingsViewModel) {
    var asking by rememberSaveable { mutableStateOf(false) }
    OutlinedButton(onClick = { asking = true }) { Text(stringResource(R.string.setting_reset)) }
    if (!asking) return
    AlertDialog(
        onDismissRequest = { asking = false },
        title = { Text(stringResource(R.string.setting_reset)) },
        text = { Text(stringResource(R.string.reset_text)) },
        confirmButton = {
            TextButton(
                onClick = {
                    asking = false
                    viewModel.update { reset() }
                    AppCompatDelegate.setApplicationLocales(LocaleListCompat.getEmptyLocaleList())
                },
            ) { Text(stringResource(R.string.action_reset)) }
        },
        dismissButton = { TextButton(onClick = { asking = false }) { Text(stringResource(R.string.action_cancel)) } },
    )
}
