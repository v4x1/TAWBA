package com.v4x1.tawba.ui.screens

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.v4x1.tawba.R
import com.v4x1.tawba.notifications.canPostNotifications
import com.v4x1.tawba.ui.AppLanguage
import com.v4x1.tawba.ui.appLanguage
import com.v4x1.tawba.ui.components.FadingText
import com.v4x1.tawba.ui.components.ScreenScaffold
import com.v4x1.tawba.ui.components.TitleHeader
import com.v4x1.tawba.ui.components.appear
import com.v4x1.tawba.ui.countryName
import com.v4x1.tawba.ui.displayName
import com.v4x1.tawba.ui.theme.Gold
import com.v4x1.tawba.ui.theme.LocalSeason
import com.v4x1.tawba.ui.theme.Night
import com.v4x1.tawba.ui.theme.headingFont

/**
 * The first launch, on one screen and with nothing required: the language is already Arabic, the
 * city is already guessed from the phone's time zone, and Start is enough.
 */
@Composable
fun WelcomeScreen(
    onOpenLocation: () -> Unit,
    onDone: () -> Unit,
    viewModel: LocationViewModel = hiltViewModel(),
) {
    val chosen by viewModel.active.collectAsStateWithLifecycle()
    val guess by viewModel.guess.collectAsStateWithLifecycle()
    val gps by viewModel.gps.collectAsStateWithLifecycle()
    val context = LocalContext.current

    fun finish() = viewModel.finishSetup(onDone)

    val locationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) viewModel.useGps() else viewModel.permissionDenied()
    }
    // Whatever the answer, the app opens; the prayer screen offers it again if it was refused.
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        finish()
    }

    ScreenScaffold(
        header = { TitleHeader(stringResource(R.string.wordmark), stringResource(R.string.welcome_title)) },
    ) {
        LanguageSwitch()

        val place = chosen ?: guess
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(LocalSeason.current.surface)
                .animateContentSize()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(stringResource(R.string.welcome_location), style = MaterialTheme.typography.titleMedium)
            if (place != null) {
                FadingText(place.displayName(appLanguage())) {
                    Text(it, color = Gold, fontFamily = headingFont, fontSize = 32.sp, textAlign = TextAlign.Center)
                }
                val source = when {
                    chosen == null -> stringResource(R.string.from_time_zone)
                    place.fromGps -> stringResource(R.string.from_gps)
                    else -> place.countryName(appLanguage())
                }
                if (source.isNotEmpty()) Text(source, style = MaterialTheme.typography.bodySmall)
            }
            if (gps == GpsStatus.SEARCHING) LinearProgressIndicator(Modifier.fillMaxWidth())
            GpsProblem(gps)
            OutlinedButton(
                onClick = { locationPermission.launch(Manifest.permission.ACCESS_COARSE_LOCATION) },
                enabled = gps != GpsStatus.SEARCHING,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
            ) { Text(stringResource(R.string.action_use_gps)) }
            TextButton(onClick = onOpenLocation, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.action_choose_location))
            }
        }

        Button(
            onClick = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !context.canPostNotifications()) {
                    notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    finish()
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp),
        ) { Text(stringResource(R.string.welcome_finish), fontSize = 18.sp) }
        Text(
            stringResource(R.string.welcome_note),
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center,
        )
    }
}

/** Arabic is already chosen; each language is written in its own letters. */
@Composable
private fun LanguageSwitch() {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(LocalSeason.current.surface)
            .padding(4.dp)
            .selectableGroup(),
    ) {
        listOf("ar" to R.string.language_ar, "en" to R.string.language_en, "fr" to R.string.language_fr)
            .forEach { (code, name) ->
                val selected = code == AppLanguage.current
                Text(
                    stringResource(name),
                    color = if (selected) Night else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (selected) Gold else Color.Transparent)
                        .selectable(selected = selected, role = Role.RadioButton) {
                            if (!selected) AppLanguage.choose(code)
                        }
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                )
            }
    }
}

/** Why the position could not be used, with a way to the setting that stands in the way. */
@Composable
fun GpsProblem(status: GpsStatus) {
    val context = LocalContext.current
    val (message, settings) = when (status) {
        GpsStatus.DENIED -> R.string.gps_denied to Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            android.net.Uri.fromParts("package", context.packageName, null),
        )
        GpsStatus.DISABLED -> R.string.gps_disabled to Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
        GpsStatus.FAILED -> R.string.gps_failed to null
        GpsStatus.IDLE, GpsStatus.SEARCHING -> return
    }
    Column(Modifier.appear(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(stringResource(message), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
        if (settings != null) {
            TextButton(onClick = { context.startActivity(settings) }) {
                Text(stringResource(R.string.action_open_settings))
            }
        }
    }
}
