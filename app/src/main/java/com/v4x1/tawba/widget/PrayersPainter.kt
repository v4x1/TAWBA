package com.v4x1.tawba.widget

import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import com.v4x1.tawba.domain.Skies

/** One of the five columns. */
data class PrayerColumn(
    val arabicName: String,
    val time: String,
    /** The name in French or English; null in Arabic. */
    val name: String?,
    val current: Boolean,
)

data class PrayersContent(
    /** City and Hijri date. */
    val title: String,
    /** "Asr in 1:12"; null where the home screen counts it itself. */
    val next: String?,
    val columns: List<PrayerColumn>,
    val rtl: Boolean,
)

/** The five prayers side by side, the current one on white; the design is 390 by 190 units. */
fun Card.drawPrayers(content: PrayersContent): TimerSlot {
    val pad = 18 * unit
    val rtl = content.rtl
    val face = if (rtl) arabic else kufiMedium
    // Extra height is shared above and below the row.
    val shift = (height - designHeight * unit) / 2
    fun y(design: Float) = design * unit + shift

    // The next prayer and its countdown go on the other side of this line.
    val timer = paint(Typeface.create(TIMER_FONT, Typeface.NORMAL), 15f)
    val slot = TimerSlot(timer.textSize, pad, 32 * unit + timer.fontMetrics.ascent)
    content.next?.let { text ->
        val next = paint(face, 15f, if (rtl) Paint.Align.LEFT else Paint.Align.RIGHT).fit(text, (width - 2 * pad) * 0.46f)
        canvas.drawText(text, if (rtl) pad else width - pad, 32 * unit, next)
    }
    val title = paint(face, 15f, if (rtl) Paint.Align.RIGHT else Paint.Align.LEFT)
        .fit(content.title, (width - 2 * pad) * 0.5f)
    canvas.drawText(content.title, if (rtl) width - pad else pad, 32 * unit, title)

    val margin = 14 * unit
    val column = (width - 2 * margin) / content.columns.size
    val room = column - 6 * unit
    content.columns.forEachIndexed { index, item ->
        val place = if (rtl) content.columns.lastIndex - index else index
        val centre = margin + column * (place + 0.5f)
        var color = ink
        if (item.current) {
            val half = minOf(column / 2 - 2 * unit, 34 * unit)
            val box = RectF(centre - half, y(82f), centre + half, y(176f))
            val white = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = Skies.WHITE }
            canvas.drawRoundRect(box, 18 * unit, 18 * unit, white)
            color = if (sky.text == Skies.WHITE) sky.top else Skies.DARK
        }
        val arabicName = paint(ruqaa, if (rtl) 20f else 18f, Paint.Align.CENTER, color).fit(item.arabicName, room)
        canvas.drawText(item.arabicName, centre, y(if (rtl) 119f else 112f), arabicName)
        val time = paint(if (rtl) arabic else kufiMedium, 15f, Paint.Align.CENTER, color).fit(item.time, room)
        canvas.drawText(item.time, centre, y(if (rtl) 152f else 141f), time)
        if (item.name != null) {
            val name = paint(kufi, 12f, Paint.Align.CENTER, color).fit(item.name, room)
            canvas.drawText(item.name, centre, y(163f), name)
        }
    }
    return slot
}
