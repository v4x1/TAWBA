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
    /** Hours and minutes still to wait, such as "1:12". The seconds are a live view on top. */
    val countdown: String,
    val until: String,
    val progress: Float,
    val description: String,
)

/** Where, in the picture's pixels, the ticking seconds show through. */
data class SecondsSlot(val textSize: Float, val left: Float, val top: Float, val right: Float, val bottom: Float)

/**
 * The font of the seconds. A home screen cannot use the app's own. The fixed-width one is the same
 * in the app and on the home screen, also on phones where the other fonts can be swapped.
 */
internal const val SECONDS_FONT = "monospace"

/** Draws the square widget; the measures are those of the design, on a square 180 units wide. */
fun Card.drawNow(content: NowContent): SecondsSlot {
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

    val slot = countdown(content.countdown, rtl)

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

/** The large hours and minutes, leaving room beside them for the small seconds. */
private fun Card.countdown(text: String, rtl: Boolean): SecondsSlot {
    val big = figurePaint(42f)
    val figures = Card.Figures(big, text)
    // The home screen writes the seconds itself; only their room is worked out here.
    val seconds = paint(Typeface.create(SECONDS_FONT, Typeface.BOLD), 22f)
    // The colon has empty room at its sides; a little of it is left out of the opening.
    fun seen() = seconds.measureText(":00") - 0.22f * seconds.measureText(":")
    val gap = unit
    val room = width - 36 * unit
    val total = figures.width + gap + seen()
    if (total > room) {
        big.textSize *= room / total
        seconds.textSize *= room / total
    }

    val zero = Rect()
    big.getTextBounds("0", 0, 1, zero)
    val baseline = height / 2f + zero.height() / 2f
    val left = if (rtl) width - 18 * unit - seen() - gap - figures.width else 18 * unit - figures.spare
    figures.draw(canvas, left, baseline)

    val at = left + figures.width + gap
    val metrics = seconds.fontMetrics
    return SecondsSlot(seconds.textSize, at, baseline + metrics.ascent, at + seen(), baseline + metrics.descent)
}
