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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.v4x1.tawba.domain.Season
import com.v4x1.tawba.ui.theme.Cream
import com.v4x1.tawba.ui.theme.Gold
import com.v4x1.tawba.ui.theme.LocalSeason
import com.v4x1.tawba.ui.theme.SeasonPalette

/**
 * The sunset sky with dunes and a faint mihrab arch, drawn behind [content].
 * It grows when large font sizes need more room, so text is never clipped.
 * The art is not mirrored in right-to-left layouts.
 */
@Composable
fun SunsetHeader(
    minHeight: Dp,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val palette = LocalSeason.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clipToBounds()
            .drawBehind { drawSunset(palette) }
            .windowInsetsPadding(WindowInsets.statusBars)
            .heightIn(min = minHeight),
        content = content,
    )
}

// Star positions as fractions of the header size.
private val Stars = listOf(
    0.749f to 0.09f, 0.226f to 0.22f, 0.928f to 0.33f, 0.072f to 0.355f, 0.959f to 0.42f,
)

private fun DrawScope.drawSunset(palette: SeasonPalette) {
    val w = size.width
    val h = size.height
    drawRect(Brush.verticalGradient(colorStops = palette.sky.toTypedArray()))

    Stars.forEach { (x, y) -> drawCircle(Cream, radius = 1.5.dp.toPx(), center = Offset(w * x, h * y)) }
    if (palette.season == Season.EID_FITR) drawSparkles()

    // Mihrab arch.
    val half = minOf(w * 0.31f, 130.dp.toPx())
    val cx = w / 2
    val apex = h * 0.05f
    val shoulder = h * 0.50f
    val arch = Path().apply {
        moveTo(cx - half, h)
        lineTo(cx - half, shoulder)
        cubicTo(cx - half, h * 0.26f, cx - half * 0.36f, h * 0.20f, cx, apex)
        cubicTo(cx + half * 0.36f, h * 0.20f, cx + half, h * 0.26f, cx + half, shoulder)
        lineTo(cx + half, h)
    }
    drawPath(arch, Gold.copy(alpha = 0.25f), style = Stroke(width = 2.dp.toPx()))

    // Dunes keep a fixed height at the bottom, whatever the header height is.
    val duneHeight = minOf(64.dp.toPx(), h * 0.3f)
    val top = h - duneHeight
    fun y(f: Float) = top + duneHeight * f
    fun x(f: Float) = w * f

    when (palette.season) {
        Season.RAMADAN ->
            drawCrescent(Offset(x(if (h < 260.dp.toPx()) 0.89f else 0.77f), y(-0.1f)), duneHeight * 0.5f, palette.sun)
        Season.EID_ADHA -> drawMosque(Offset(x(0.85f), y(0.3f)), 0.65f * minOf(1f, h / 260.dp.toPx()), palette.sun)
        else -> drawCircle(palette.sun, radius = duneHeight * 0.47f, center = Offset(x(0.77f), y(0.17f)))
    }

    val back = Path().apply {
        moveTo(0f, y(0.02f))
        cubicTo(x(0.15f), y(-0.37f), x(0.28f), y(-0.14f), x(0.43f), y(0.05f))
        cubicTo(x(0.56f), y(0.20f), x(0.62f), y(0.23f), x(0.69f), y(0.14f))
        cubicTo(x(0.93f), y(-0.14f), x(0.92f), y(-0.35f), x(1f), y(-0.09f))
        lineTo(w, h)
        lineTo(0f, h)
        close()
    }
    drawPath(back, palette.duneBack)

    val front = Path().apply {
        moveTo(0f, y(0.45f))
        cubicTo(x(0.21f), y(0.71f), x(0.38f), y(0f), x(0.64f), y(0.48f))
        cubicTo(x(0.88f), y(0.94f), x(0.88f), y(0.78f), x(1f), y(0.37f))
        lineTo(w, h)
        lineTo(0f, h)
        close()
    }
    drawPath(front, palette.duneFront)

    // The ground has the page colour, so the header flows into the screen.
    val ground = Path().apply {
        moveTo(0f, y(0.72f))
        cubicTo(x(0.30f), y(0.48f), x(0.64f), y(0.84f), x(1f), y(0.64f))
        lineTo(w, h + 1f)
        lineTo(0f, h + 1f)
        close()
    }
    drawPath(ground, palette.backgroundTop)

    if (palette.season == Season.RAMADAN) {
        val short = h < 260.dp.toPx()
        drawLantern(Offset(w * if (short) 0.10f else 0.25f, (if (short) 48 else 62).dp.toPx()))
        drawLantern(Offset(w * if (short) 0.90f else 0.75f, (if (short) 62 else 82).dp.toPx()))
    }
}

private fun DrawScope.drawCrescent(center: Offset, radius: Float, color: Color) {
    val moon = Path().apply { addOval(Rect(center, radius)) }
    val shade = Path().apply { addOval(Rect(center + Offset(radius * 0.55f, -radius * 0.3f), radius * 0.85f)) }
    drawPath(Path.combine(PathOperation.Difference, moon, shade), color)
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
    drawPath(body, Color(0xFFF2B84C))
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

/** A mosque skyline against the sun; [base] is the middle of its ground line. */
private fun DrawScope.drawMosque(base: Offset, scale: Float, sun: Color) {
    fun d(value: Float) = value.dp.toPx() * scale
    val dark = Color(0xFF14130C)
    drawCircle(sun, d(34f), Offset(base.x, base.y - d(64f)))
    drawRect(dark, Offset(base.x - d(40f), base.y - d(30f)), Size(d(80f), d(42f)))
    val dome = Path().apply {
        moveTo(base.x - d(30f), base.y - d(30f))
        cubicTo(base.x - d(32f), base.y - d(54f), base.x - d(6f), base.y - d(54f), base.x, base.y - d(68f))
        cubicTo(base.x + d(6f), base.y - d(54f), base.x + d(32f), base.y - d(54f), base.x + d(30f), base.y - d(30f))
        close()
    }
    drawPath(dome, dark)
    listOf(-52f, 46f).forEach { x ->
        drawRect(dark, Offset(base.x + d(x), base.y - d(78f)), Size(d(7f), d(90f)))
        drawOval(dark, Offset(base.x + d(x), base.y - d(86f)), Size(d(7f), d(14f)))
    }
}
