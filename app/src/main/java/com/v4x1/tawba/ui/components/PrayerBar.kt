package com.v4x1.tawba.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.v4x1.tawba.R
import com.v4x1.tawba.domain.Prayer
import com.v4x1.tawba.ui.theme.Cream

/** The colour of each prayer's hour. On Friday the noon prayer is Jumu'ah, in green. */
private fun hourColor(prayer: Prayer, friday: Boolean): Color = when (prayer) {
    Prayer.FAJR -> Color(0xFF5A4C96)
    Prayer.SUNRISE -> Color(0xFFAD5F73)
    Prayer.DHUHR -> if (friday) Color(0xFF2F7D55) else Color(0xFF3F6C9C)
    Prayer.ASR -> Color(0xFFA9683F)
    Prayer.MAGHRIB -> Color(0xFF8F456F)
    Prayer.ISHA -> Color(0xFF41377F)
}

/** Every prayer has a picture of its own. */
@DrawableRes
private fun picture(prayer: Prayer): Int = when (prayer) {
    Prayer.FAJR -> R.drawable.ic_fajr
    Prayer.SUNRISE -> R.drawable.ic_rise
    Prayer.DHUHR -> R.drawable.ic_sun
    Prayer.ASR -> R.drawable.ic_asr
    Prayer.MAGHRIB -> R.drawable.ic_maghrib
    Prayer.ISHA -> R.drawable.ic_isha
}

/**
 * A prayer's bar: the colour of its hour on the left, fading away into [base] towards the right.
 * Two colours only: a fade with a middle step brought down the graphics of the CI virtual phone.
 */
fun Modifier.prayerFade(prayer: Prayer, base: Color, friday: Boolean = false): Modifier =
    background(Brush.horizontalGradient(listOf(hourColor(prayer, friday), base)))

@Composable
fun PrayerIcon(prayer: Prayer, tint: Color = Cream) {
    Icon(painterResource(picture(prayer)), contentDescription = null, tint = tint, modifier = Modifier.size(26.dp))
}
