package com.v4x1.tawba.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.CacheDrawScope
import androidx.compose.ui.draw.DrawResult
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.v4x1.tawba.domain.Season
import com.v4x1.tawba.ui.theme.Cream
import com.v4x1.tawba.ui.theme.Gold
import com.v4x1.tawba.ui.theme.LocalSeason
import com.v4x1.tawba.ui.theme.SkyArt

/**
 * The evening sky with the sun, two clouds, a mosque and hills, drawn behind [content].
 * It grows when large font sizes need more room, so text is never clipped.
 * The art is not mirrored in right-to-left layouts.
 */
@Composable
fun SunsetHeader(
    minHeight: Dp,
    modifier: Modifier = Modifier,
    /** Another sky than the season's, as the home screen has for each prayer. */
    art: SkyArt? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val palette = LocalSeason.current
    val season = palette.season
    // A season's own look comes first.
    val shown = flowing(art?.takeIf { season == Season.NONE } ?: palette.art)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clipToBounds()
            .drawWithCache { sunset(shown, season, palette.backgroundTop) }
            .windowInsetsPadding(WindowInsets.statusBars)
            .heightIn(min = minHeight),
        content = content,
    )
}

// Star positions as fractions of the header size, and their sizes in dp.
private val Stars = listOf(
    Triple(0.749f, 0.05f, 2f), Triple(0.25f, 0.06f, 1.4f), Triple(0.04f, 0.42f, 2f),
    Triple(0.97f, 0.38f, 1.4f), Triple(0.87f, 0.55f, 1.2f), Triple(0.13f, 0.30f, 1.2f),
)

/** The colour of the mosque against the hills. */
private val Silhouette = Color(0xFF1B1434)

/** The shapes are made once for a size, so that scrolling and counting down cost nothing. */
private fun CacheDrawScope.sunset(art: SkyArt, season: Season, ground: Color): DrawResult {
    val w = size.width
    val h = size.height
    val sky = Brush.verticalGradient(colorStops = art.sky.toTypedArray())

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

    val unit = duneHeight / 88f
    val mosque = mosque(Offset(x(0.19f), y(0.94f)), unit)

    val low = h < 240.dp.toPx()
    // The sun sits out to the side, clear of the titles and the date; lower in the low headers.
    val sunRadius = duneHeight * if (low) 0.30f else 0.34f
    val sunAt = Offset(x(0.91f), y(if (low) 0.26f else 0.12f))
    val crescent = if (art.moon) {
        val moon = Path().apply { addOval(Rect(sunAt, sunRadius * 0.7f)) }
        val shade = Path().apply {
            addOval(Rect(sunAt + Offset(sunRadius * 0.38f, -sunRadius * 0.22f), sunRadius * 0.6f))
        }
        Path.combine(PathOperation.Difference, moon, shade)
    } else {
        null
    }

    return onDrawBehind {
        drawRect(sky)
        Stars.forEach { (sx, sy, r) ->
            drawCircle(Cream.copy(alpha = 0.8f), radius = r.dp.toPx(), center = Offset(w * sx, h * sy))
        }
        drawCloud(Offset(w * 0.22f, h * 0.34f), 0.9f, 0.16f)
        drawCloud(Offset(w * 0.86f, h * 0.48f), 0.8f, 0.20f)
        if (season == Season.EID_FITR) drawSparkles()

        if (crescent == null) {
            drawCircle(art.sun.copy(alpha = 0.18f), sunRadius * 1.5f, sunAt)
            drawCircle(art.sun, sunRadius, sunAt)
        } else {
            drawPath(crescent, art.sun)
        }
        drawPath(back, art.duneBack)
        drawPath(mosque, Silhouette)
        drawPath(front, art.duneFront)
        drawPath(floor, ground)

        if (season == Season.RAMADAN) {
            val short = h < 260.dp.toPx()
            drawLantern(Offset(w * if (short) 0.10f else 0.25f, (if (short) 48 else 62).dp.toPx()))
            drawLantern(Offset(w * if (short) 0.90f else 0.75f, (if (short) 62 else 82).dp.toPx()))
        }
    }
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

/** A small flat cloud: two bumps on a rounded bar. */
private fun DrawScope.drawCloud(center: Offset, scale: Float, alpha: Float) {
    fun d(value: Float) = value.dp.toPx() * scale
    val path = Path().apply {
        addOval(Rect(center + Offset(-d(6f), -d(4f)), d(11f)))
        addOval(Rect(center + Offset(d(10f), -d(1f)), d(8f)))
    }
    val bar = Path().apply {
        addRoundRect(
            androidx.compose.ui.geometry.RoundRect(
                Rect(center + Offset(-d(24f), -d(2f)), Size(d(48f), d(10f))),
                CornerRadius(d(5f)),
            ),
        )
    }
    // Joined, so that the parts do not show through each other.
    drawPath(Path.combine(PathOperation.Union, path, bar), Cream.copy(alpha = alpha))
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
