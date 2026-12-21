package com.v4x1.tawba.ui.screens

import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import com.v4x1.tawba.R
import com.v4x1.tawba.ui.components.ScreenScaffold
import com.v4x1.tawba.ui.components.TitleHeader
import com.v4x1.tawba.ui.theme.Gold
import com.v4x1.tawba.ui.theme.LocalSeason

private val Languages = listOf(
    "" to R.string.language_system,
    "en" to R.string.language_en,
    "fr" to R.string.language_fr,
    "ar" to R.string.language_ar,
)

@Composable
fun SettingsScreen(onBack: () -> Unit) {
    ScreenScaffold(
        header = {
            TitleHeader(stringResource(R.string.settings_title), stringResource(R.string.settings_subtitle))
        },
    ) {
        SettingsSection(R.string.section_app) {
            LanguagePicker()
        }
        TextButton(onClick = onBack) { Text(stringResource(R.string.action_back)) }
    }
}

@Composable
private fun SettingsSection(@StringRes title: Int, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Text(
            stringResource(title),
            color = Gold,
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier
                .padding(start = 8.dp, bottom = 6.dp)
                .semantics { heading() },
        )
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(LocalSeason.current.surface)
                .padding(vertical = 6.dp),
        ) { content() }
    }
}

@Composable
private fun LanguagePicker() {
    // An empty list means "follow the phone language".
    val current = AppCompatDelegate.getApplicationLocales().toLanguageTags().substringBefore('-')
    Column(Modifier.selectableGroup()) {
        Text(
            stringResource(R.string.setting_language),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
        Languages.forEach { (tag, label) ->
            val selected = tag == current
            val select = {
                AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .selectable(selected = selected, role = Role.RadioButton, onClick = select)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(selected = selected, onClick = null)
                Text(stringResource(label), modifier = Modifier.padding(start = 12.dp))
            }
        }
    }
}
