package com.v4x1.tawba.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.v4x1.tawba.R
import com.v4x1.tawba.ui.components.ScreenScaffold
import com.v4x1.tawba.ui.components.SunsetHeader
import com.v4x1.tawba.ui.theme.ArefRuqaa
import com.v4x1.tawba.ui.theme.Cream
import com.v4x1.tawba.ui.theme.Gold
import com.v4x1.tawba.ui.theme.Surface

@Composable
fun PrayerScreen(onOpenSettings: () -> Unit) {
    ScreenScaffold(
        header = {
            SunsetHeader(minHeight = 270.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(R.string.wordmark), fontFamily = ArefRuqaa, fontSize = 26.sp, color = Cream)
                    FilledIconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.size(48.dp),
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = Surface.copy(alpha = 0.65f),
                            contentColor = Gold,
                        ),
                    ) {
                        Icon(
                            painterResource(R.drawable.ic_settings),
                            contentDescription = stringResource(R.string.action_settings),
                        )
                    }
                }
            }
        },
    ) {
        Text(stringResource(R.string.coming_soon), textAlign = TextAlign.Center)
    }
}
