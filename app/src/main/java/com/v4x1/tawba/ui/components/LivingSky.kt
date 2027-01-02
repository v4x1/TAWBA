package com.v4x1.tawba.ui.components

import android.os.SystemClock
import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.CacheDrawScope
import androidx.compose.ui.draw.DrawResult
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.v4x1.tawba.domain.Season
import com.v4x1.tawba.domain.SkyClock
import com.v4x1.tawba.domain.SkyNow
import com.v4x1.tawba.domain.SkyTimes
import com.v4x1.tawba.ui.theme.Cream
import com.v4x1.tawba.ui.theme.Gold
import com.v4x1.tawba.ui.theme.LocalSeason
import com.v4x1.tawba.ui.theme.SkyArt
import com.v4x1.tawba.ui.theme.seasonSky
import com.v4x1.tawba.ui.theme.skyBetween
import java.time.Instant
import java.time.ZoneId
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** What the sky shows at one moment. */
@Immutable
data class Heavens(val now: SkyNow, val moonPhase: Float)

fun heavensAt(instant: Instant, zone: ZoneId, times: SkyTimes): Heavens {
    val minute = instant.atZone(zone).toLocalTime().toSecondOfDay() / 60f
    return Heavens(SkyClock.at(minute, times), SkyClock.moonPhase(instant.epochSecond / 86_400.0))
}

val LocalHeavens = compositionLocalOf { heavensAt(Instant.now(), ZoneId.systemDefault(), SkyTimes()) }

/**
 * The sky of this moment: the sun on its way or the moon at night, stars, clouds, birds, a mosque
 * and hills. The art is not mirrored in right-to-left layouts.
 */
@Composable
fun LivingSky(
    modifier: Modifier = Modifier,
    /** 1 where nothing is written in the top middle of the header, 0 where its title is. */
    openTop: () -> Float = { 0f },
) {
    val palette = LocalSeason.current
    val season = palette.season
    val heavens = LocalHeavens.current
    val everyday = remember(heavens.now.from, heavens.now.to, heavens.now.blend) {
        skyBetween(heavens.now.from, heavens.now.to, heavens.now.blend)
    }
    // In Ramadan and at Eid the season's colours tint the hour: noon is still day.
    val night = heavens.now.stars
    val tinted = remember(everyday, palette, night) {
        if (season == Season.NONE) everyday else seasonSky(everyday, palette.art, night)
    }
    val art = flowing(tinted)
    val seconds = rememberSkySeconds()
    // A layer of its own: the moving sky redraws nothing else. Nothing of it may spill below.
    Box(
        modifier
            .graphicsLayer { clip = true }
            .drawWithCache { sky(art, season, palette.backgroundTop, heavens, seconds, openTop) },
    )
}

/** Seconds that run while the screen is in front. With the phone's animations off they stand still. */
@Composable
private fun rememberSkySeconds(): State<Float> {
    val seconds = remember { mutableFloatStateOf(0f) }
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(owner) {
        if (!android.animation.ValueAnimator.areAnimatorsEnabled()) return@LaunchedEffect
        owner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            var drawn = 0L
            while (true) {
                withInfiniteAnimationFrameNanos { frame ->
                    // Thirty pictures a second are enough for clouds.
                    if (frame - drawn >= 32_000_000L) {
                        drawn = frame
                        // The same clock for every sky, so that a cloud does not jump between two.
                        seconds.floatValue = (SystemClock.uptimeMillis() % 3_600_000L) / 1000f
                    }
                }
            }
        }
    }
    return seconds
}

private class Star(val x: Float, val y: Float, val size: Float, val pace: Float, val start: Float)

private val Stars = Random(7).let { dice ->
    List(30) {
        Star(
            x = dice.nextFloat(),
            y = dice.nextFloat() * 0.68f,
            size = 0.7f + dice.nextFloat() * 1.1f,
            pace = 0.8f + dice.nextFloat() * 2f,
            start = dice.nextFloat() * 6.28f,
        )
    }
}

/** Where a cloud starts (as parts of the sky), how big it is and how many dp a second it drifts. */
private class Cloud(val x: Float, val y: Float, val scale: Float, val pace: Float, val alpha: Float)

private val Clouds = listOf(
    Cloud(x = 0.22f, y = 0.34f, scale = 0.9f, pace = 5f, alpha = 0.18f),
    Cloud(x = 0.86f, y = 0.48f, scale = 0.8f, pace = 3f, alpha = 0.22f),
    Cloud(x = 0.60f, y = 0.17f, scale = 0.55f, pace = 8f, alpha = 0.13f),
)

/** The colour of the mosque against the hills. */
private val Silhouette = Color(0xFF1B1434)
private val LowSun = Color(0xFFF7A14F)
private val HighSun = Color(0xFFFFD27A)
private val Bird = Color(0xFF17122B)

/** The shapes are made once for a size; each moment after that only moves them. */
private fun CacheDrawScope.sky(
    art: SkyArt,
    season: Season,
    ground: Color,
    heavens: Heavens,
    seconds: State<Float>,
    openTop: () -> Float,
): DrawResult {
    val w = size.width
    val h = size.height
    if (w < 1f || h < 1f) return onDrawBehind {}
    val gradient = Brush.verticalGradient(colorStops = art.sky.toTypedArray())

    // The hills keep a fixed height at the bottom, whatever the header height is.
    val duneHeight = minOf(88.dp.toPx(), h * 0.42f)
    val top = h - duneHeight
    fun y(f: Float) = top + duneHeight * f
    fun x(f: Float) = w * f

    val back = Path().apply {
        moveTo(0f, y(0.38f))
        cubicTo(x(0.14f), y(0.02f), x(0.32f), y(0.30f), x(0.52f), y(0.46f))
        cubicTo(x(0.70f), y(0.60f), x(0.82f), y(0.02f), x(0.93f), y(0.10f))
        cubicTo(x(0.97f), y(0.13f), x(0.99f), y(0.22f), x(1f), y(0.26f))
        lineTo(w, h)
        lineTo(0f, h)
        close()
    }
    val front = Path().apply {
        moveTo(0f, y(0.66f))
        cubicTo(x(0.22f), y(0.88f), x(0.40f), y(0.46f), x(0.62f), y(0.62f))
        cubicTo(x(0.78f), y(0.76f), x(0.88f), y(1.02f), x(1f), y(0.62f))
        lineTo(w, h)
        lineTo(0f, h)
        close()
    }
    // The ground has the page colour, so the header flows into the screen.
    val floor = Path().apply {
        moveTo(0f, y(0.90f))
        cubicTo(x(0.30f), y(0.74f), x(0.66f), y(1.02f), x(1f), y(0.86f))
        lineTo(w, h + 1f)
        lineTo(0f, h + 1f)
        close()
    }

    // 0 in the low headers and 1 in the tall one of the prayer screen. Everything that differs
    // between them goes by this, so that nothing jumps while the sky changes its size.
    val tall = ((h - 200.dp.toPx()) / 120.dp.toPx()).coerceIn(0f, 1f)
    fun byHeight(low: Float, high: Float) = low + (high - low) * tall

    val unit = duneHeight / 88f
    val foot = Offset(x(0.19f), y(0.94f))
    val mosque = mosque(foot, unit)

    // The sun by day and the moon by night cross from left to right, highest in the middle of
    // their time, and rise from and set behind the far hill.
    val now = heavens.now
    val travel = now.travel
    val arc = sin(PI.toFloat() * travel)
    val horizon = y(0.42f)
    val highest = minOf(h * byHeight(0.17f, 0.22f), horizon)
    val body = Offset(w * (0.08f + 0.84f * travel), horizon - (horizon - highest) * arc)
    // Behind the words in the middle it turns faint, so that they stay easy to read.
    val middle = (1f - abs(body.x / w - 0.5f) / 0.36f).coerceIn(0f, 1f)
    val behindWords = middle * middle * (3f - 2f * middle)
    val radius = minOf(duneHeight * 0.31f, byHeight(17f, 23f).dp.toPx()) * (1f - 0.16f * arc)
    val low = (1f - arc / 0.55f).coerceIn(0f, 1f)
    val light = if (now.sunUp) lerp(HighSun, LowSun, low) else art.sun
    val halo = Brush.radialGradient(
        listOf(light.copy(alpha = 0.46f), light.copy(alpha = 0f)),
        center = body,
        radius = radius * 3.2f,
    )
    // Near sunrise and sunset the horizon around the sun glows.
    val glow = if (now.sunUp && low > 0f) {
        Brush.radialGradient(
            listOf(LowSun.copy(alpha = 0.38f * low), LowSun.copy(alpha = 0f)),
            center = Offset(body.x, horizon),
            radius = w * 0.6f,
        )
    } else {
        null
    }
    // Never quite new, so that there is always a moon to see.
    // Brightest at its heart, so that it shines even when it is faint.
    val disc = Brush.radialGradient(
        listOf(lerp(light, Color.White, 0.55f), light),
        center = body,
        radius = radius,
    )
    val moon = if (now.sunUp) null else moon(body, radius * 0.9f, heavens.moonPhase.coerceIn(0.09f, 0.91f))

    val clouds = Clouds.map { cloud(it.scale) }
    val margin = 40.dp.toPx()

    return onDrawBehind {
        val t = seconds.value
        drawRect(gradient)
        if (glow != null) drawRect(glow)

        if (now.stars > 0f) {
            Stars.forEach { star ->
                val twinkle = 0.5f + 0.5f * sin(t * star.pace + star.start)
                drawCircle(
                    Cream.copy(alpha = now.stars * (0.3f + 0.65f * twinkle)),
                    radius = star.size.dp.toPx(),
                    center = Offset(w * star.x, h * star.y),
                )
            }
            shootingStar(t, now.stars)
        }

        val clear = 1f - (0.62f - 0.5f * openTop()) * behindWords
        drawCircle(halo, radius * 3.2f, body, alpha = clear)
        if (moon == null) {
            drawCircle(disc, radius, body, alpha = clear)
        } else {
            rotate(-22f, body) { drawPath(moon, light.copy(alpha = clear)) }
        }

        Clouds.forEachIndexed { index, cloud ->
            // Out at one edge, back in at the other.
            val way = w + 2 * margin
            val at = (cloud.x * w + margin + cloud.pace.dp.toPx() * t) % way - margin
            translate(at, h * cloud.y) {
                drawPath(clouds[index], Cream.copy(alpha = cloud.alpha * (1f - 0.5f * now.stars)))
            }
        }
        if (now.sunUp && now.stars == 0f) birds(t)
        if (season == Season.EID_FITR) drawSparkles()

        drawPath(back, art.duneBack)
        drawPath(mosque, Silhouette)
        if (now.stars > 0f) windows(foot, unit, Gold.copy(alpha = now.stars))
        drawPath(front, art.duneFront)
        drawPath(floor, ground)

        if (season == Season.RAMADAN) {
            // They swing a little, as a lantern in the evening air does.
            val swing = sin(t * 1.1f) * 3f
            // Between the app's name and the city on the prayer screen, at the sides elsewhere.
            listOf(
                Offset(w * byHeight(0.10f, 0.34f), byHeight(48f, 62f).dp.toPx()) to swing,
                Offset(w * byHeight(0.90f, 0.66f), byHeight(62f, 82f).dp.toPx()) to -swing,
            ).forEach { (end, lean) ->
                rotate(lean, Offset(end.x, 0f)) { drawLantern(end) }
            }
        }
    }
}

/** Two birds far away, crossing the day sky. */
private fun DrawScope.birds(t: Float) {
    val way = size.width + 120.dp.toPx()
    listOf(0f to 0f, 22f to 11f).forEachIndexed { index, (behind, below) ->
        val x = (size.width * 0.74f + 60.dp.toPx() - behind.dp.toPx() + 13.dp.toPx() * t) % way - 60.dp.toPx()
        val y = size.height * 0.30f + below.dp.toPx() + sin(t * 0.7f + index) * 5.dp.toPx()
        val wing = 5.dp.toPx() * (1f - index * 0.25f)
        val beat = sin(t * 6f + index * 2f) * wing * 0.5f - wing * 0.35f
        val here = Offset(x, y)
        val stroke = 1.4.dp.toPx()
        drawLine(Bird.copy(alpha = 0.55f), here, here + Offset(-wing, beat), stroke, StrokeCap.Round)
        drawLine(Bird.copy(alpha = 0.55f), here, here + Offset(wing, beat), stroke, StrokeCap.Round)
    }
}

/** Now and then at night. */
private fun DrawScope.shootingStar(t: Float, night: Float) {
    val since = t % 11f
    if (night < 0.8f || since < 4f || since > 4.9f) return
    val part = (since - 4f) / 0.9f
    val head = Offset(size.width * (0.80f - 0.24f * part), size.height * (0.08f + 0.16f * part))
    val tail = head + Offset(size.width * 0.08f, -size.height * 0.053f)
    drawLine(
        Brush.linearGradient(listOf(Cream.copy(alpha = sin(PI.toFloat() * part)), Color.Transparent), head, tail),
        head,
        tail,
        1.5.dp.toPx(),
        StrokeCap.Round,
    )
}

/** The moon as it is tonight: [phase] 0 is new and 0.5 full; it waxes on the right. */
private fun moon(center: Offset, radius: Float, phase: Float): Path = Path().apply {
    val lit = if (phase < 0.5f) 1f else -1f
    val shade = cos(2f * PI.toFloat() * phase)
    arcTo(Rect(center, radius), -90f, 180f * lit, forceMoveTo = true)
    // The edge of the shadow is half an ellipse: into the lit half for a crescent, out of it after.
    val bulge = if (shade > 0f) lit else -lit
    val half = maxOf(radius * abs(shade), 0.5f)
    arcTo(
        Rect(center.x - half, center.y - radius, center.x + half, center.y + radius),
        90f,
        -180f * bulge,
        forceMoveTo = false,
    )
    close()
}

/** A dome between two minarets; [base] is the middle of its ground line and [unit] its scale. */
private fun mosque(base: Offset, unit: Float): Path = Path().apply {
    fun px(value: Float) = base.x + value * unit * 1.6f
    fun py(value: Float) = base.y - value * unit * 1.6f
    addRect(Rect(px(-20f), py(20f), px(20f), py(-8f)))
    moveTo(px(-15f), py(19f))
    cubicTo(px(-17f), py(30f), px(-4f), py(32f), px(0f), py(40f))
    cubicTo(px(4f), py(32f), px(17f), py(30f), px(15f), py(19f))
    close()
    listOf(-31f, 25f).forEach { left ->
        moveTo(px(left), py(-8f))
        lineTo(px(left), py(46f))
        lineTo(px(left + 3f), py(54f))
        lineTo(px(left + 6f), py(46f))
        lineTo(px(left + 6f), py(-8f))
        close()
    }
}

/** The mosque's lamps, lit after dark. */
private fun DrawScope.windows(base: Offset, unit: Float, color: Color) {
    val step = unit * 1.6f
    listOf(-9f, 0f, 9f).forEach { x ->
        drawRoundRect(
            color,
            topLeft = Offset(base.x + (x - 2f) * step, base.y - 14f * step),
            size = Size(4f * step, 7f * step),
            cornerRadius = CornerRadius(2f * step),
        )
    }
}

/** A small flat cloud around the origin: two bumps on a rounded bar. */
private fun CacheDrawScope.cloud(scale: Float): Path {
    fun d(value: Float) = value.dp.toPx() * scale
    val bumps = Path().apply {
        addOval(Rect(Offset(-d(6f), -d(4f)), d(11f)))
        addOval(Rect(Offset(d(10f), -d(1f)), d(8f)))
    }
    val bar = Path().apply {
        addRoundRect(RoundRect(Rect(Offset(-d(24f), -d(2f)), Size(d(48f), d(10f))), CornerRadius(d(5f))))
    }
    // Joined, so that the parts do not show through each other.
    return Path.combine(PathOperation.Union, bumps, bar)
}

/** A lantern hanging from the top of the screen; [top] is where its cord ends. */
private fun DrawScope.drawLantern(top: Offset) {
    fun p(x: Float, y: Float) = Offset(top.x + x.dp.toPx(), top.y + y.dp.toPx())
    drawLine(Gold, Offset(top.x, 0f), top, strokeWidth = 1.5.dp.toPx())
    val body = Path().apply {
        moveTo(p(0f, 0f).x, p(0f, 0f).y)
        listOf(p(9f, 8f), p(13f, 30f), p(6f, 42f), p(-6f, 42f), p(-13f, 30f), p(-9f, 8f))
            .forEach { lineTo(it.x, it.y) }
        close()
    }
    drawPath(body, Color(0xFFD9A05A))
    drawPath(body, Gold, style = Stroke(2.dp.toPx()))
    drawLine(Color(0xFF8A5A24), p(0f, 8f), p(0f, 42f), strokeWidth = 1.5.dp.toPx())
}

/** Four-pointed stars for Eid al-Fitr, kept towards the sides so that they stay clear of the text. */
private fun DrawScope.drawSparkles() {
    listOf(
        Triple(0.11f, 0.30f, 10f), Triple(0.91f, 0.27f, 9f), Triple(0.16f, 0.52f, 6f),
        Triple(0.90f, 0.56f, 6f), Triple(0.09f, 0.68f, 5f), Triple(0.80f, 0.70f, 7f),
    ).forEach { (fx, fy, r) ->
        val c = Offset(size.width * fx, size.height * fy)
        val s = r.dp.toPx()
        val star = Path().apply {
            moveTo(c.x, c.y - s)
            quadraticTo(c.x, c.y, c.x + s, c.y)
            quadraticTo(c.x, c.y, c.x, c.y + s)
            quadraticTo(c.x, c.y, c.x - s, c.y)
            quadraticTo(c.x, c.y, c.x, c.y - s)
            close()
        }
        drawPath(star, Gold)
    }
}
