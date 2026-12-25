package com.v4x1.tawba.widget

import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface

/** Everything written on the square widget. */
data class NowContent(
    /** The prayer's name in French or English; null in Arabic, where one name is enough. */
    val name: String?,
    val arabicName: String,
    /** The hours of the timer take two digits. */
    val longWait: Boolean,
    val until: String,
    val progress: Float,
    val description: String,
)

/**
 * Where, in the picture's pixels, the live timer goes: [edge] is its left side, or its right side
 * in Arabic.
 */
data class TimerSlot(val textSize: Float, val edge: Float, val top: Float)

/**
 * The timer is written by the home screen, which cannot use the app's font. It is one text with
 * the hours, minutes and seconds: no part of it is hidden, because the widths of a phone's digits
 * cannot be known.
 */
internal const val TIMER_FONT = "sans-serif-medium"

/** Draws the square widget; the measures are those of the design, on a square 180 units wide. */
fun Card.drawNow(content: NowContent): TimerSlot {
    val pad = 18 * unit
    val inside = width - 2 * pad
    val rtl = content.name == null
    // Where a line starts: on the right in Arabic.
    val start = if (rtl) width - pad else pad
    val startAlign = if (rtl) Paint.Align.RIGHT else Paint.Align.LEFT

    if (content.name == null) {
        val title = paint(ruqaa, 29f, startAlign).fit(content.arabicName, inside)
        canvas.drawText(content.arabicName, start, title.baselineFor(content.arabicName, 46 * unit), title)
    } else {
        val title = paint(ruqaa, 25f, Paint.Align.RIGHT).fit(content.arabicName, inside / 2)
        canvas.drawText(content.arabicName, width - pad, title.baselineFor(content.arabicName, 41 * unit), title)
        val free = inside - title.measureText(content.arabicName) - 8 * unit
        val name = paint(kufiMedium, 18f).fit(content.name, free)
        canvas.drawText(content.name, pad, 40 * unit, name)
    }

    val slot = timer(content.longWait, rtl)

    val small = paint(if (rtl) arabic else kufi, if (rtl) 15.5f else 14.5f, startAlign).fit(content.until, inside)
    canvas.drawText(content.until, start, height - 36 * unit, small)

    val bar = RectF(pad, height - 23 * unit, width - pad, height - 19.5f * unit)
    val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    fill.color = faded(0.3f)
    canvas.drawRoundRect(bar, bar.height() / 2, bar.height() / 2, fill)
    val done = inside * content.progress
    if (done > 0) {
        val length = done.coerceAtLeast(bar.height())
        val part = if (rtl) {
            RectF(bar.right - length, bar.top, bar.right, bar.bottom)
        } else {
            RectF(bar.left, bar.top, bar.left + length, bar.bottom)
        }
        fill.color = ink
        canvas.drawRoundRect(part, bar.height() / 2, bar.height() / 2, fill)
    }
    return slot
}

/** The room of the timer, in the middle of the card. */
private fun Card.timer(longWait: Boolean, rtl: Boolean): TimerSlot {
    val paint = paint(Typeface.create(TIMER_FONT, Typeface.NORMAL), 40f)
    // Room to spare, in case the home screen's digits are wider than the app's.
    // A square card's room, so that a stretched widget keeps the same size of timer.
    val room = 0.86f * (minOf(width, height) - 36 * unit)
    val longest = paint.measureText(if (longWait) "00:00:00" else "0:00:00")
    if (longest > room) paint.textSize *= room / longest

    val zero = Rect()
    paint.getTextBounds("0", 0, 1, zero)
    val baseline = height / 2f + zero.height() / 2f
    val edge = if (rtl) width - 18 * unit else 18 * unit
    return TimerSlot(paint.textSize, edge, baseline + paint.fontMetrics.ascent)
}
