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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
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

    drawCircle(palette.sun, radius = duneHeight * 0.47f, center = Offset(x(0.77f), y(0.17f)))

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
}
