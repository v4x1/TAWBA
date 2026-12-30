package com.v4x1.tawba.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.v4x1.tawba.R
import com.v4x1.tawba.domain.Prayer
import com.v4x1.tawba.ui.theme.Cream

/** The colour of each prayer's hour. */
private fun hourColor(prayer: Prayer): Color = when (prayer) {
    Prayer.FAJR -> Color(0xFF5A4C96)
    Prayer.SUNRISE -> Color(0xFFAD5F73)
    Prayer.DHUHR -> Color(0xFF3F6C9C)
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

/** A prayer's bar: the colour of its hour from the left, fading into [base] towards the right. */
fun Modifier.prayerFade(prayer: Prayer, base: Color): Modifier {
    val color = hourColor(prayer)
    val fade = Brush.horizontalGradient(
        0f to color,
        0.45f to lerp(base, color, 0.45f),
        0.9f to base,
    )
    return background(fade)
}

@Composable
fun PrayerIcon(prayer: Prayer, tint: Color = Cream) {
    Icon(painterResource(picture(prayer)), contentDescription = null, tint = tint, modifier = Modifier.size(26.dp))
}
