package com.v4x1.tawba.ui.screens

import android.Manifest
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.v4x1.tawba.R
import com.v4x1.tawba.domain.Place
import com.v4x1.tawba.ui.appLanguage
import com.v4x1.tawba.ui.components.ScreenScaffold
import com.v4x1.tawba.ui.components.TitleHeader
import com.v4x1.tawba.ui.countryName
import com.v4x1.tawba.ui.displayName
import com.v4x1.tawba.ui.theme.Gold
import com.v4x1.tawba.ui.theme.LocalSeason

@Composable
fun LocationScreen(onDone: () -> Unit, viewModel: LocationViewModel = hiltViewModel()) {
    val query by viewModel.query.collectAsStateWithLifecycle()
    val results by viewModel.results.collectAsStateWithLifecycle()
    val saved by viewModel.saved.collectAsStateWithLifecycle()
    val active by viewModel.active.collectAsStateWithLifecycle()
    val gps by viewModel.gps.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(Unit) { viewModel.done.collect { onDone() } }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) viewModel.useGps() else viewModel.permissionDenied()
    }

    ScreenScaffold(
        header = {
            TitleHeader(stringResource(R.string.arabic_location), stringResource(R.string.location_subtitle))
        },
    ) {
        Button(
            onClick = { permission.launch(Manifest.permission.ACCESS_COARSE_LOCATION) },
            enabled = gps != GpsStatus.SEARCHING,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
        ) { Text(stringResource(R.string.action_use_gps)) }

        Text(
            stringResource(R.string.location_why),
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center,
        )

        when (gps) {
            GpsStatus.SEARCHING -> LinearProgressIndicator(Modifier.fillMaxWidth())
            GpsStatus.DENIED -> Problem(R.string.gps_denied) {
                context.startActivity(
                    Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        android.net.Uri.fromParts("package", context.packageName, null),
                    ),
                )
            }
            GpsStatus.DISABLED -> Problem(R.string.gps_disabled) {
                context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
            }
            GpsStatus.FAILED -> Text(stringResource(R.string.gps_failed), textAlign = TextAlign.Center)
            GpsStatus.IDLE -> Unit
        }

        OutlinedTextField(
            value = query,
            onValueChange = viewModel::search,
            label = { Text(stringResource(R.string.search_city)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        if (query.trim().length >= 2) {
            if (results.isEmpty()) {
                Text(stringResource(R.string.no_results))
            } else {
                PlaceCard(results, activeId = null, onSelect = viewModel::select)
            }
        } else if (saved.isNotEmpty()) {
            Text(
                stringResource(R.string.saved_places),
                color = Gold,
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 8.dp),
            )
            PlaceCard(saved, activeId = active?.id, onSelect = viewModel::select, onDelete = viewModel::delete)
        }

        Text(
            stringResource(R.string.geonames_credit),
            style = MaterialTheme.typography.labelSmall,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun Problem(message: Int, onFix: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(stringResource(message), textAlign = TextAlign.Center)
        TextButton(onClick = onFix) { Text(stringResource(R.string.action_open_settings)) }
    }
}

@Composable
private fun PlaceCard(
    places: List<Place>,
    activeId: Long?,
    onSelect: (Place) -> Unit,
    onDelete: ((Place) -> Unit)? = null,
) {
    val language = appLanguage()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(LocalSeason.current.surface)
            .padding(vertical = 6.dp),
    ) {
        places.forEach { place ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelect(place) }
                    .heightIn(min = 56.dp)
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        place.displayName(language),
                        color = if (place.id == activeId) Gold else MaterialTheme.colorScheme.onSurface,
                    )
                    val details = listOfNotNull(
                        place.countryName(language).takeIf { it.isNotEmpty() },
                        stringResource(R.string.from_gps).takeIf { place.fromGps },
                    ).joinToString(" · ")
                    if (details.isNotEmpty()) Text(details, style = MaterialTheme.typography.bodySmall)
                }
                if (onDelete != null && place.id != activeId) {
                    TextButton(onClick = { onDelete(place) }) { Text(stringResource(R.string.action_delete)) }
                }
            }
        }
    }
}
