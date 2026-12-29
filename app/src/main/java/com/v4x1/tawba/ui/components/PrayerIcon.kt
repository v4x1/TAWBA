package com.v4x1.tawba.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.v4x1.tawba.R
import com.v4x1.tawba.domain.Prayer
import com.v4x1.tawba.ui.theme.Cream

/** The small square of each prayer, in the colours of its hour. */
private fun look(prayer: Prayer): Triple<Int, Color, Color> = when (prayer) {
    Prayer.FAJR -> Triple(R.drawable.ic_rise, Color(0xFF34446B), Color(0xFF6B7BA3))
    Prayer.SUNRISE -> Triple(R.drawable.ic_sun, Color(0xFFA8764A), Color(0xFFD9AE73))
    Prayer.DHUHR -> Triple(R.drawable.ic_sun, Color(0xFF2B5273), Color(0xFF5E8CA8))
    Prayer.ASR -> Triple(R.drawable.ic_sun, Color(0xFF8E5635), Color(0xFFC9895C))
    Prayer.MAGHRIB -> Triple(R.drawable.ic_rise, Color(0xFF8C634A), Color(0xFF3D4366))
    Prayer.ISHA -> Triple(R.drawable.ic_moon, Color(0xFF1B2544), Color(0xFF39486F))
}

@Composable
fun PrayerIcon(prayer: Prayer, size: Dp = 44.dp) {
    val (icon, top, bottom) = look(prayer)
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(size / 3))
            .background(Brush.verticalGradient(listOf(top, bottom))),
        contentAlignment = Alignment.Center,
    ) {
        Icon(painterResource(icon), contentDescription = null, tint = Cream, modifier = Modifier.size(size / 2))
    }
}
