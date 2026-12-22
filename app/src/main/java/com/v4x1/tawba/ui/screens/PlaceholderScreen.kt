package com.v4x1.tawba.ui.screens

import androidx.annotation.StringRes
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.v4x1.tawba.R
import com.v4x1.tawba.ui.components.ScreenScaffold
import com.v4x1.tawba.ui.components.TitleHeader

@Composable
fun PlaceholderScreen(@StringRes title: Int, @StringRes subtitle: Int) {
    ScreenScaffold(header = { TitleHeader(stringResource(title), stringResource(subtitle)) }) {
        Text(stringResource(R.string.coming_soon), textAlign = TextAlign.Center)
    }
}
