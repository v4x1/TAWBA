package com.v4x1.tawba.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.v4x1.tawba.R
import com.v4x1.tawba.domain.Prayer
import com.v4x1.tawba.domain.Season
import com.v4x1.tawba.domain.SkyHour

val Night = Color(0xFF0D111D)
val Surface = Color(0xFF171D2E)
/** A step lighter than [Surface], for tiles inside a card. */
val Raised = Color(0xFF212940)
val Gold = Color(0xFFD9AE73)
/** Copper: the second colour beside the gold. */
val Ember = Color(0xFFC9895C)
val Cream = Color(0xFFEDE6DA)
/** The soft violet of small pictures; menus and cards stay navy. */
val Violet = Color(0xFFB9A2E0)

/** The sky of a header and the two hills in front of it. */
@Immutable
data class SkyArt(
    /** Gradient stops of the sky, top to bottom. */
    val sky: List<Pair<Float, Color>>,
    val duneBack: Color,
    val duneFront: Color,
    val sun: Color = Color(0xFFF3DBAE),
)

private fun sky(top: Long, middle: Long, horizon: Long) =
    listOf(0f to Color(top), 0.55f to Color(middle), 1f to Color(horizon))

/** An everyday sky: navy above, then violet, then a rose glow over the warm horizon. */
private fun sky(top: Long, violet: Long, rose: Long, horizon: Long) =
    listOf(0f to Color(top), 0.42f to Color(violet), 0.72f to Color(rose), 1f to Color(horizon))

/** Dusk, the colours of the app. */
private val Dusk = SkyArt(
    sky = sky(0xFF0E1024, 0xFF3F3466, 0xFF85507A, 0xFFD6966B),
    duneBack = Color(0xFF8A4E5C),
    duneFront = Color(0xFF35254A),
)

/** The sky at the time of each prayer: the same calm colours, lighter or darker. */
private fun skyFor(prayer: Prayer): SkyArt = when (prayer) {
    Prayer.FAJR -> Dusk.copy(
        sky = sky(0xFF0D0F26, 0xFF3A3670, 0xFF7D5C92, 0xFFD3A191),
        duneBack = Color(0xFF6C5078),
    )
    Prayer.SUNRISE, Prayer.DHUHR -> Dusk.copy(
        sky = sky(0xFF191F45, 0xFF45568F, 0xFF8579AE, 0xFFD6BBB4),
        duneBack = Color(0xFF9E6B68),
    )
    Prayer.ASR -> Dusk.copy(
        sky = sky(0xFF15132F, 0xFF4B4378, 0xFF9A637C, 0xFFDDA66E),
        duneBack = Color(0xFF975852),
    )
    Prayer.MAGHRIB -> Dusk
    Prayer.ISHA -> SkyArt(
        sky = sky(0xFF0A0B1E, 0xFF1A1840, 0xFF2F2558, 0xFF4A3670),
        duneBack = Color(0xFF342A55),
        duneFront = Color(0xFF201A3B),
    )
}

/** The warm first light after the sun is up. */
private val Morning = SkyArt(
    sky = sky(0xFF1A1A44, 0xFF554A88, 0xFFB56F8A, 0xFFECB07E),
    duneBack = Color(0xFF8E5662),
    duneFront = Color(0xFF35254A),
)

private fun artOf(hour: SkyHour): SkyArt = when (hour) {
    SkyHour.NIGHT -> skyFor(Prayer.ISHA)
    SkyHour.DAWN -> skyFor(Prayer.FAJR)
    SkyHour.SUNRISE -> Morning
    SkyHour.DAY -> skyFor(Prayer.DHUHR)
    SkyHour.AFTERNOON -> skyFor(Prayer.ASR)
    SkyHour.DUSK -> Dusk
}

/** The everyday colours part of the way from one hour's sky to another's. */
fun skyBetween(from: SkyHour, to: SkyHour, blend: Float): SkyArt {
    val a = artOf(from)
    val b = artOf(to)
    return a.copy(
        sky = a.sky.zip(b.sky) { (stop, start), (_, end) -> stop to lerp(start, end, blend) },
        duneBack = lerp(a.duneBack, b.duneBack, blend),
        duneFront = lerp(a.duneFront, b.duneFront, blend),
    )
}

/** A season's colours over the sky of the hour: light by day, strong after dark. */
fun seasonSky(hour: SkyArt, season: SkyArt, night: Float): SkyArt {
    val strength = 0.3f + 0.6f * night
    return hour.copy(
        sky = hour.sky.map { (stop, color) -> stop to lerp(color, season.colorAt(stop), strength) },
        duneBack = lerp(hour.duneBack, season.duneBack, strength),
        duneFront = lerp(hour.duneFront, season.duneFront, strength),
    )
}

/** The colour of the sky part of the way down, between the two stops around it. */
private fun SkyArt.colorAt(stop: Float): Color {
    val below = sky.indexOfFirst { it.first >= stop }
    if (below <= 0) return if (below == 0) sky.first().second else sky.last().second
    val (from, start) = sky[below - 1]
    val (to, end) = sky[below]
    return lerp(start, end, (stop - from) / (to - from))
}

/** Everything a seasonal theme may change. Screens read these values and never hard-code them. */
@Immutable
data class SeasonPalette(
    val art: SkyArt,
    val backgroundTop: Color = Night,
    val backgroundBottom: Color = Night,
    val surface: Color = Surface,
    /** Decides the art of the header and the greeting on the home screen. */
    val season: Season = Season.NONE,
)

val DefaultPalette = SeasonPalette(art = Dusk)

private val RamadanPalette = SeasonPalette(
    art = SkyArt(
        sky = sky(0xFF081225, 0xFF15355A, 0xFF3F7380),
        duneBack = Color(0xFF1C4A5C),
        duneFront = Color(0xFF122B45),
    ),
    season = Season.RAMADAN,
)

private val FitrPalette = SeasonPalette(
    art = SkyArt(
        sky = sky(0xFF0B2A2C, 0xFF245C55, 0xFFC49A55),
        duneBack = Color(0xFF356552),
        duneFront = Color(0xFF173D36),
    ),
    season = Season.EID_FITR,
)

private val AdhaPalette = SeasonPalette(
    art = SkyArt(
        sky = sky(0xFF141C16, 0xFF4B5638, 0xFFC9A066),
        duneBack = Color(0xFF75653C),
        duneFront = Color(0xFF353322),
    ),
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
    tertiary = Ember,
    background = Night,
    onBackground = Cream,
    surface = Surface,
    onSurface = Cream,
    surfaceContainer = Surface,
    surfaceContainerHigh = Raised,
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
                surfaceContainerHigh = Raised,
            ),
            typography = Typography().withFamily(if (arabic) ArabicUi else ReemKufi),
            content = content,
        )
    }
}
