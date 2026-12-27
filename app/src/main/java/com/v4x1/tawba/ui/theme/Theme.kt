package com.v4x1.tawba.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.v4x1.tawba.R
import com.v4x1.tawba.domain.Season

val Night = Color(0xFF17122E)
val Plum = Color(0xFF4A2246)
val Rose = Color(0xFFC25558)
val Ember = Color(0xFFF09A5C)
val Gold = Color(0xFFFFD9A0)
val Cream = Color(0xFFF4EAD5)
val Surface = Color(0xFF221638)

/** Everything a seasonal theme may change. Screens read these values and never hard-code them. */
@Immutable
data class SeasonPalette(
    /** Sky gradient stops of the header, top to bottom. */
    val sky: List<Pair<Float, Color>>,
    val duneBack: Color,
    val duneFront: Color,
    val sun: Color,
    val backgroundTop: Color,
    val backgroundBottom: Color,
    val surface: Color,
    /** Decides the art of the header and the greeting on the home screen. */
    val season: Season = Season.NONE,
)

val DefaultPalette = SeasonPalette(
    sky = listOf(
        0f to Color(0xFF2F2350),
        0.32f to Color(0xFF603257),
        0.63f to Color(0xFF94435B),
        1f to Color(0xFFD9724C),
    ),
    duneBack = Color(0xFF8C3B3A),
    duneFront = Color(0xFF4C2138),
    sun = Color(0xFFFFE6AE),
    backgroundTop = Night,
    backgroundBottom = Color(0xFF35214F),
    surface = Surface,
)

private val RamadanPalette = SeasonPalette(
    sky = listOf(0f to Color(0xFF071A33), 0.55f to Color(0xFF113C65), 1f to Color(0xFF2A7A8C)),
    duneBack = Color(0xFF15455C),
    duneFront = Color(0xFF0C2A44),
    sun = Color(0xFFFFE6AE),
    backgroundTop = Color(0xFF081428),
    backgroundBottom = Color(0xFF132642),
    surface = Color(0xFF12223E),
    season = Season.RAMADAN,
)

private val FitrPalette = SeasonPalette(
    sky = listOf(0f to Color(0xFF0E3B3A), 0.55f to Color(0xFF1D695F), 1f to Color(0xFFC8953C)),
    duneBack = Color(0xFF2F6B52),
    duneFront = Color(0xFF16443A),
    sun = Color(0xFFFFE6AE),
    backgroundTop = Color(0xFF0B2321),
    backgroundBottom = Color(0xFF14372F),
    surface = Color(0xFF12302C),
    season = Season.EID_FITR,
)

private val AdhaPalette = SeasonPalette(
    sky = listOf(0f to Color(0xFF1F2A1C), 0.5f to Color(0xFF576437), 1f to Color(0xFFD8A760)),
    duneBack = Color(0xFF7C6A3A),
    duneFront = Color(0xFF3F3A22),
    sun = Color(0xFFF2DBA8),
    backgroundTop = Color(0xFF181810),
    backgroundBottom = Color(0xFF2B2718),
    surface = Color(0xFF262418),
    season = Season.EID_ADHA,
)

fun paletteFor(season: Season): SeasonPalette = when (season) {
    Season.NONE -> DefaultPalette
    Season.RAMADAN -> RamadanPalette
    Season.EID_FITR -> FitrPalette
    Season.EID_ADHA -> AdhaPalette
}

val LocalSeason = staticCompositionLocalOf { DefaultPalette }

val ArefRuqaa = FontFamily(
    Font(R.font.aref_ruqaa, FontWeight.Normal),
    Font(R.font.aref_ruqaa_bold, FontWeight.Bold),
)
val ReemKufi = FontFamily(
    Font(R.font.reem_kufi, FontWeight.Normal),
    Font(R.font.reem_kufi_medium, FontWeight.Medium),
)
val Amiri = FontFamily(Font(R.font.amiri))

/** For headings: the calligraphy in Arabic, the plain display face in French and English. */
val headingFont: FontFamily
    @Composable get() = if (LocalConfiguration.current.locales[0].language == "ar") ArefRuqaa else ReemKufi

/**
 * Reem Kufi's Arabic letters are decorative and hard to read at small sizes, so Arabic uses Tajawal
 * letters. Its digits are those of Reem Kufi (tools/make_arabic_font.py), to match the other languages.
 */
val ArabicUi = FontFamily(
    Font(R.font.tawba_arabic, FontWeight.Normal),
    Font(R.font.tawba_arabic_medium, FontWeight.Medium),
)

private fun Typography.withFamily(family: FontFamily): Typography {
    fun TextStyle.f() = copy(fontFamily = family)
    return Typography(
        displayLarge = displayLarge.f(),
        displayMedium = displayMedium.f(),
        displaySmall = displaySmall.f(),
        headlineLarge = headlineLarge.f(),
        headlineMedium = headlineMedium.f(),
        headlineSmall = headlineSmall.f(),
        titleLarge = titleLarge.f(),
        titleMedium = titleMedium.f(),
        titleSmall = titleSmall.f(),
        bodyLarge = bodyLarge.f(),
        bodyMedium = bodyMedium.f(),
        bodySmall = bodySmall.f(),
        labelLarge = labelLarge.f(),
        labelMedium = labelMedium.f(),
        labelSmall = labelSmall.f(),
    )
}

private val Colors = darkColorScheme(
    primary = Gold,
    onPrimary = Night,
    secondary = Ember,
    onSecondary = Night,
    tertiary = Rose,
    background = Night,
    onBackground = Cream,
    surface = Surface,
    onSurface = Cream,
    surfaceContainer = Surface,
    surfaceContainerHigh = Color(0xFF2B1D44),
    onSurfaceVariant = Cream,
    outline = Gold.copy(alpha = 0.3f),
)

@Composable
fun TawbaTheme(palette: SeasonPalette = DefaultPalette, content: @Composable () -> Unit) {
    val arabic = LocalConfiguration.current.locales[0].language == "ar"
    CompositionLocalProvider(LocalSeason provides palette) {
        MaterialTheme(
            colorScheme = Colors.copy(
                background = palette.backgroundTop,
                surface = palette.surface,
                surfaceContainer = palette.surface,
                surfaceContainerHigh = palette.surface,
            ),
            typography = Typography().withFamily(if (arabic) ArabicUi else ReemKufi),
            content = content,
        )
    }
}
