package com.v4x1.tawba.widget

import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import com.v4x1.tawba.domain.Prayer
import com.v4x1.tawba.domain.Skies
import com.v4x1.tawba.domain.SunPath

data class SunContent(
    /** "Next · Maghrib". */
    val title: String,
    val time: String,
    /** The names under Fajr, Dhuhr, Asr, Maghrib and Isha. */
    val names: List<String>,
    /** How far along the line the sun is, in design units. */
    val sunX: Float,
    val rtl: Boolean,
)

/** The day as a line over the horizon; the design is 390 by 190 units. Arabic runs right to left. */
fun Card.drawSunPath(content: SunContent) {
    val rtl = content.rtl
    val pad = 18 * unit
    val shift = (height - designHeight * unit) / 2
    fun x(design: Float): Float {
        val across = design * width / designWidth
        return if (rtl) width - across else across
    }
    fun y(design: Float) = design * unit + shift

    val face = if (rtl) arabic else kufiMedium
    val time = paint(face, 19f, if (rtl) Paint.Align.LEFT else Paint.Align.RIGHT).fit(content.time, width / 3f)
    canvas.drawText(content.time, if (rtl) pad else width - pad, 34 * unit, time)
    val title = paint(face, 15.5f, if (rtl) Paint.Align.RIGHT else Paint.Align.LEFT)
        .fit(content.title, width * 0.55f)
    canvas.drawText(content.title, if (rtl) width - pad else pad, 33 * unit, title)

    val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.2f * unit
        color = faded(0.4f)
        pathEffect = DashPathEffect(floatArrayOf(4 * unit, 6 * unit), 0f)
    }
    canvas.drawLine(x(18f), y(SunPath.HORIZON), x(372f), y(SunPath.HORIZON), line)

    val curve = Path()
    val steps = 120
    for (i in 0..steps) {
        val at = SunPath.start + (SunPath.end - SunPath.start) * i / steps
        if (i == 0) curve.moveTo(x(at), y(SunPath.y(at))) else curve.lineTo(x(at), y(SunPath.y(at)))
    }
    line.pathEffect = null
    line.strokeWidth = 1.8f * unit
    line.color = faded(0.55f)
    canvas.drawPath(curve, line)

    val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink }
    val room = 62f * width / designWidth
    SunPath.POINTS.forEachIndexed { index, prayer: Prayer ->
        val at = SunPath.xOf(prayer)
        canvas.drawCircle(x(at), y(SunPath.y(at)), 4.2f * unit, dot)
        val name = paint(if (rtl) arabic else kufi, 12.5f, Paint.Align.CENTER).fit(content.names[index], room)
        canvas.drawText(content.names[index], x(at), y(172f), name)
    }

    // The sun is golden, but white where the card itself is golden.
    dot.color = if (sky.text == Skies.WHITE) 0xFFFFDCA0.toInt() else Skies.WHITE
    val sunY = y(SunPath.y(content.sunX))
    canvas.drawCircle(x(content.sunX), sunY, 9 * unit, dot)
    if (sky.text != Skies.WHITE) {
        line.color = faded(0.8f)
        line.strokeWidth = 1.4f * unit
        canvas.drawCircle(x(content.sunX), sunY, 9 * unit, line)
    }
}
