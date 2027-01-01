package com.v4x1.tawba.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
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
import com.v4x1.tawba.ui.AppLanguage
import com.v4x1.tawba.ui.appLanguage
import com.v4x1.tawba.ui.components.ChoiceDialog
import com.v4x1.tawba.ui.components.ChoiceRow
import com.v4x1.tawba.ui.components.ScreenScaffold
import com.v4x1.tawba.ui.components.SettingsRow
import com.v4x1.tawba.ui.components.SettingsSection
import com.v4x1.tawba.ui.components.Stepper
import com.v4x1.tawba.ui.components.SwitchRow
import com.v4x1.tawba.ui.components.TitleHeader
import com.v4x1.tawba.ui.components.pressable
import com.v4x1.tawba.ui.displayName
import com.v4x1.tawba.ui.methodName
import com.v4x1.tawba.ui.prayerName
import com.v4x1.tawba.ui.theme.Cream
import com.v4x1.tawba.ui.theme.Gold
import com.v4x1.tawba.ui.theme.LocalSeason
import com.v4x1.tawba.ui.theme.Raised
import com.v4x1.tawba.ui.theme.Violet

/** "+2", "0" or "−1", with the digits 0-9 in every language. */
private fun signed(value: Int): String = if (value > 0) "+$value" else value.toString()

/** The short pages behind the entries of the settings. */
enum class SettingsPage(val route: String, val title: Int) {
    Notifications("notifications", R.string.settings_notifications),
    PrayerTimes("prayer", R.string.section_prayer),
    App("app", R.string.section_app),
    About("about", R.string.section_about),
    ;

    companion object {
        fun of(route: String?) = entries.find { it.route == route } ?: Notifications
    }
}

/** The settings: a few large entries, each leading to one short page. */
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpen: (SettingsPage) -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val place by viewModel.place.collectAsStateWithLifecycle()

    ScreenScaffold(
        header = { SettingsHeader(R.string.settings_title, stringResource(R.string.settings_subtitle), onBack) },
    ) {
        val current = settings ?: return@ScreenScaffold
        Entry(
            R.drawable.ic_notify,
            stringResource(R.string.settings_notifications),
            stringResource(
                if (current.reminders.enabled) R.string.summary_notifications else R.string.alert_off,
            ),
        ) { onOpen(SettingsPage.Notifications) }
        val method = stringResource(methodName(current.calculation.method))
        Entry(
            R.drawable.ic_prayer,
            stringResource(R.string.section_prayer),
            place?.let { "${it.displayName(appLanguage())} · $method" } ?: method,
        ) { onOpen(SettingsPage.PrayerTimes) }
        LanguageEntry()
        Entry(R.drawable.ic_settings, stringResource(R.string.section_app), stringResource(R.string.summary_app)) {
            onOpen(SettingsPage.App)
        }
        Entry(
            R.drawable.ic_info,
            stringResource(R.string.section_about),
            stringResource(R.string.about_version, BuildConfig.VERSION_NAME),
        ) { onOpen(SettingsPage.About) }
    }
}

@Composable
fun SettingsPageScreen(
    page: SettingsPage,
    onBack: () -> Unit,
    onOpenLocation: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val place by viewModel.place.collectAsStateWithLifecycle()

    ScreenScaffold(header = { SettingsHeader(page.title, stringResource(R.string.settings_title), onBack) }) {
        val current = settings ?: return@ScreenScaffold
        when (page) {
            SettingsPage.Notifications -> NotificationSettings(current, viewModel)
            SettingsPage.PrayerTimes -> {
                SettingsSection(null) {
                    SettingsRow(
                        stringResource(R.string.setting_location),
                        place?.displayName(appLanguage()) ?: stringResource(R.string.not_set),
                        onOpenLocation,
                    )
                    CalculationRows(current, place?.country, viewModel)
                }
                SettingsSection(R.string.section_calendar) {
                    ChoiceRow(
                        label = stringResource(R.string.setting_hijri),
                        options = (-2..2).map { it to signed(it) },
                        selected = current.hijriAdjustment,
                        onSelect = { days -> viewModel.update { setHijriAdjustment(days) } },
                    )
                }
                AdvancedSection(current, viewModel)
            }
            SettingsPage.App -> AppSections(current, viewModel)
            SettingsPage.About -> {
                AboutSection()
                ResetButton(viewModel)
            }
        }
    }
}

@Composable
private fun SettingsHeader(title: Int, subtitle: String, onBack: () -> Unit) {
    Box {
        TitleHeader(stringResource(title), subtitle)
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(4.dp),
        ) {
            Icon(painterResource(R.drawable.ic_back), contentDescription = stringResource(R.string.action_back), tint = Cream)
        }
    }
}

/** One large entry: its picture, its name and what is chosen there now. */
@Composable
private fun Entry(@DrawableRes icon: Int, title: String, summary: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressable(RoundedCornerShape(20.dp), onClick = onClick)
            .background(LocalSeason.current.surface)
            .heightIn(min = 76.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(Raised),
            contentAlignment = Alignment.Center,
        ) {
            Icon(painterResource(icon), contentDescription = null, tint = Violet, modifier = Modifier.size(24.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(summary, style = MaterialTheme.typography.bodySmall, color = Gold)
        }
        // Points towards the end of the line, to the left in Arabic.
        Icon(
            painterResource(R.drawable.ic_chevron_right),
            contentDescription = null,
            tint = Gold,
            modifier = Modifier.size(16.dp),
        )
    }
}

/** The language stays one tap from the start, for whoever cannot read the one shown. */
@Composable
private fun LanguageEntry() {
    var open by rememberSaveable { mutableStateOf(false) }
    val languages = listOf(
        "ar" to stringResource(R.string.language_ar),
        "en" to stringResource(R.string.language_en),
        "fr" to stringResource(R.string.language_fr),
    )
    val label = stringResource(R.string.setting_language)
    Entry(R.drawable.ic_globe, label, languages.firstOrNull { it.first == AppLanguage.current }?.second.orEmpty()) {
        open = true
    }
    if (open) {
        ChoiceDialog(
            label,
            languages,
            AppLanguage.current,
            onDismiss = { open = false },
            onSelect = { AppLanguage.choose(it) },
        )
    }
}

/** What few people ever need, closed until asked for. */
@Composable
private fun AdvancedSection(settings: AppSettings, viewModel: SettingsViewModel) {
    var open by rememberSaveable { mutableStateOf(false) }
    val turn by animateFloatAsState(if (open) 90f else 0f, label = "advanced")
    val side = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1f else 1f
    SettingsSection(null) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button) { open = !open }
                .heightIn(min = 52.dp)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.settings_advanced), modifier = Modifier.weight(1f))
            Icon(
                painterResource(R.drawable.ic_chevron_right),
                contentDescription = null,
                tint = Gold,
                modifier = Modifier.size(16.dp).rotate(turn * side),
            )
        }
        AnimatedVisibility(open, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
            Column {
                ChoiceRow(
                    label = stringResource(R.string.setting_high_latitude),
                    options = listOf(
                        HighLatitude.AUTOMATIC to stringResource(R.string.latitude_automatic),
                        HighLatitude.MIDDLE_OF_NIGHT to stringResource(R.string.latitude_middle),
                        HighLatitude.SEVENTH_OF_NIGHT to stringResource(R.string.latitude_seventh),
                        HighLatitude.TWILIGHT_ANGLE to stringResource(R.string.latitude_angle),
                    ),
                    selected = settings.calculation.highLatitude,
                    onSelect = { rule -> viewModel.update { setHighLatitude(rule) } },
                )
                AdjustMinutesRow(settings, viewModel)
            }
        }
    }
}

@Composable
private fun AppSections(settings: AppSettings, viewModel: SettingsViewModel) {
    SettingsSection(R.string.section_display) {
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
}

@Composable
private fun CalculationRows(settings: AppSettings, country: String?, viewModel: SettingsViewModel) {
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
                    AppLanguage.choose(AppLanguage.DEFAULT)
                },
            ) { Text(stringResource(R.string.action_reset)) }
        },
        dismissButton = { TextButton(onClick = { asking = false }) { Text(stringResource(R.string.action_cancel)) } },
    )
}
