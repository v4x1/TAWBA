package com.v4x1.tawba.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.v4x1.tawba.R
import com.v4x1.tawba.domain.Qibla
import com.v4x1.tawba.ui.components.ScreenScaffold
import com.v4x1.tawba.ui.components.TitleHeader
import com.v4x1.tawba.ui.components.appear
import com.v4x1.tawba.ui.theme.Cream
import com.v4x1.tawba.ui.theme.Ember
import com.v4x1.tawba.ui.theme.Gold
import com.v4x1.tawba.ui.theme.LocalSeason
import com.v4x1.tawba.ui.theme.Night
import com.v4x1.tawba.ui.theme.ReemKufi
import java.util.Locale
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun QiblaScreen(onOpenLocation: () -> Unit, shown: Boolean = true, viewModel: QiblaViewModel = hiltViewModel()) {
    // The compass runs only while this tab is the one on screen, not while it waits beside another.
    val live by if (shown) viewModel.state.collectAsStateWithLifecycle() else remember { mutableStateOf(viewModel.latest) }
    val still by viewModel.still.collectAsStateWithLifecycle()
    val state = if (live.loading) still else live

    // Fades in if it had to be read first.
    val arriving = remember { state.loading }

    ScreenScaffold(
        header = { TitleHeader(stringResource(R.string.qibla_title), stringResource(R.string.qibla_subtitle)) },
    ) {
        if (state.loading) return@ScreenScaffold
        if (state.place == null) {
            Text(stringResource(R.string.no_place_text), textAlign = TextAlign.Center)
            Button(onClick = onOpenLocation) { Text(stringResource(R.string.action_choose_location)) }
            return@ScreenScaffold
        }

        val bearing = degreesText(state.bearing)
        // The number that moves: where the top of the phone points right now.
        val heading = state.heading?.let { degreesText(it) }
        val turn = state.heading?.let { Qibla.turn(it, state.bearing) }
        val description = stringResource(R.string.qibla_bearing, bearing)

        Dial(
            bearing = state.bearing,
            heading = state.heading ?: 0.0,
            aligned = state.aligned,
            modifier = Modifier
                .appear(arriving)
                .padding(top = 8.dp)
                .widthIn(max = minOf(320, LocalConfiguration.current.screenHeightDp * 2 / 5).dp)
                .fillMaxWidth()
                .aspectRatio(1f)
                .semantics { contentDescription = description },
        )

        val found by animateColorAsState(if (state.aligned) Ember else Gold, label = "found")
        Column(
            modifier = Modifier
                .appear(arriving)
                .clip(RoundedCornerShape(18.dp))
                .background(LocalSeason.current.surface)
                .animateContentSize()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(heading ?: bearing, fontSize = 48.sp, color = found)
            val hint = when {
                !state.hasCompass -> stringResource(R.string.qibla_no_compass)
                state.needsCalibration -> stringResource(R.string.qibla_calibrate)
                turn == null -> null
                state.aligned -> stringResource(R.string.qibla_aligned)
                turn > 0 -> stringResource(R.string.qibla_turn_right, degreesText(turn))
                else -> stringResource(R.string.qibla_turn_left, degreesText(-turn))
            }
            if (hint != null) {
                // One advice fades into another; a change of degrees alone is simply written.
                AnimatedContent(
                    targetState = hint,
                    contentKey = { text -> text.filterNot(Char::isDigit) },
                    contentAlignment = Alignment.Center,
                    label = "hint",
                ) { advice ->
                    // Announced once the Qibla is found, not at every degree.
                    Text(
                        advice,
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.semantics { if (state.aligned) liveRegion = LiveRegionMode.Polite },
                    )
                }
            }
            if (state.hasCompass) {
                Text(
                    stringResource(R.string.qibla_at, bearing),
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/** Whole degrees from 0 to 359, with the digits 0-9. */
private fun degreesText(degrees: Double): String =
    String.format(Locale.ROOT, "%d°", Math.floorMod(degrees.roundToInt(), 360))

/**
 * The compass. The dial turns with the phone and the needle points to the Qibla, so the direction
 * is found when the needle points up. It is never mirrored.
 */
@Composable
private fun Dial(bearing: Double, heading: Double, aligned: Boolean, modifier: Modifier) {
    val ring by animateDpAsState(if (aligned) 10.dp else 6.dp, spring(dampingRatio = 0.45f), label = "ring")
    val measurer = rememberTextMeasurer()
    val letters = listOf(R.string.compass_north, R.string.compass_east, R.string.compass_south, R.string.compass_west)
        .map { stringResource(it) }
    Canvas(modifier) {
        val radius = size.minDimension / 2 - 14.dp.toPx()

        drawCircle(Color(0xFF141A2C), radius, center)
        drawCircle(
            Brush.radialGradient(listOf(Color(0xFF232C47), Color.Transparent), center, radius),
            radius,
            center,
        )
        drawCircle(
            Brush.sweepGradient(
                listOf(Color(0xFF9A6A3C), Gold, Color(0xFF9A6A3C), Gold, Color(0xFF9A6A3C)),
                center,
            ),
            radius,
            center,
            style = Stroke(ring.toPx()),
        )

        rotate(-heading.toFloat()) {
            for (tick in 0 until 72) {
                val major = tick % 6 == 0
                rotate(tick * 5f) {
                    drawLine(
                        Gold.copy(alpha = if (major) 0.9f else 0.35f),
                        Offset(center.x, center.y - radius + 6.dp.toPx()),
                        Offset(center.x, center.y - radius + (if (major) 16 else 11).dp.toPx()),
                        strokeWidth = (if (major) 2 else 1).dp.toPx(),
                    )
                }
            }
            drawStar(radius * 0.62f, 0f)
            drawStar(radius * 0.4f, 45f)
        }

        // Letters stay upright while they travel around the dial.
        letters.zip(listOf(0.0, 90.0, 180.0, 270.0)).forEach { (letter, angle) ->
            drawLetter(measurer, letter, point(angle - heading, radius - 30.dp.toPx()))
        }

        rotate((bearing - heading).toFloat()) {
            needle(radius * 0.72f, Brush.verticalGradient(listOf(Color(0xFFE0A87A), Ember)))
            rotate(180f) { needle(radius * 0.5f, Brush.verticalGradient(listOf(Cream.copy(alpha = 0.5f), Cream.copy(alpha = 0.3f)))) }
        }
        drawCircle(Gold, 9.dp.toPx(), center)
        drawCircle(Night, 3.5.dp.toPx(), center)

        drawKaaba(point(bearing - heading, radius))
    }
}

private fun DrawScope.point(degrees: Double, distance: Float): Offset {
    val angle = Math.toRadians(degrees)
    return Offset(center.x + distance * sin(angle).toFloat(), center.y - distance * cos(angle).toFloat())
}

private fun DrawScope.drawStar(length: Float, turn: Float) {
    val width = 7.dp.toPx()
    rotate(turn) {
        for (quarter in 0 until 4) {
            rotate(quarter * 90f) {
                val path = Path().apply {
                    moveTo(center.x, center.y - length)
                    lineTo(center.x + width, center.y)
                    lineTo(center.x - width, center.y)
                    close()
                }
                drawPath(path, Gold.copy(alpha = 0.16f))
                drawPath(path, Gold.copy(alpha = 0.4f), style = Stroke(1.dp.toPx()))
            }
        }
    }
}

private fun DrawScope.needle(length: Float, brush: Brush) {
    val path = Path().apply {
        moveTo(center.x, center.y - length)
        lineTo(center.x + 8.dp.toPx(), center.y)
        lineTo(center.x - 8.dp.toPx(), center.y)
        close()
    }
    drawPath(path, brush)
}

private fun DrawScope.drawLetter(measurer: TextMeasurer, letter: String, at: Offset) {
    val layout = measurer.measure(letter, TextStyle(color = Cream, fontSize = 16.sp, fontFamily = ReemKufi))
    drawText(layout, topLeft = at - Offset(layout.size.width / 2f, layout.size.height / 2f))
}

/** The Ka'bah on its golden disc: a cube seen from a corner, with its band of gold. */
private fun DrawScope.drawKaaba(at: Offset) {
    drawCircle(Gold, 19.dp.toPx(), at)
    drawCircle(Night, 19.dp.toPx(), at, style = Stroke(1.5.dp.toPx()))
    val unit = 1.dp.toPx()

    fun face(color: Color, vararg corners: Pair<Float, Float>) {
        val path = Path()
        corners.forEachIndexed { index, (x, y) ->
            val point = at + Offset(x * unit, y * unit)
            if (index == 0) path.moveTo(point.x, point.y) else path.lineTo(point.x, point.y)
        }
        path.close()
        drawPath(path, color)
    }
    face(Color(0xFF332C28), 0f to -11f, 10f to -6f, 0f to -1f, -10f to -6f)
    face(Color(0xFF171311), -10f to -6f, 0f to -1f, 0f to 11f, -10f to 6f)
    face(Color(0xFF0D0B0A), 0f to -1f, 10f to -6f, 10f to 6f, 0f to 11f)
    face(Gold, -10f to -2.5f, 0f to 2.5f, 0f to 4.8f, -10f to -0.2f)
    face(Gold, 0f to 2.5f, 10f to -2.5f, 10f to -0.2f, 0f to 4.8f)
}
