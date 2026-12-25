package com.v4x1.tawba.widget

import android.graphics.Paint
import android.graphics.Rect

data class HijriContent(
    /** "Rajab 1448". */
    val month: String,
    val day: String,
    /** The next Islamic date and the days until it. */
    val event: String,
    val rtl: Boolean,
)

/** Today's Hijri date, large; the design is a square of 190 units. */
fun Card.drawHijri(content: HijriContent) {
    val rtl = content.rtl
    val pad = 18 * unit
    val inside = width - 2 * pad
    val start = if (rtl) width - pad else pad

    val month = paint(if (rtl) arabic else kufiMedium, 18f, if (rtl) Paint.Align.RIGHT else Paint.Align.LEFT)
        .fit(content.month, inside)
    canvas.drawText(content.month, start, 38 * unit, month)

    val big = figurePaint(58f)
    val figures = Card.Figures(big, content.day)
    if (figures.width > inside) big.textSize *= inside / figures.width
    val zero = Rect()
    big.getTextBounds("0", 0, 1, zero)
    val left = if (rtl) width - pad - figures.width else pad - figures.spare
    figures.draw(canvas, left, height / 2f + zero.height() / 2f - 4 * unit)

    // At most two lines: a long name is written smaller.
    var size = 14f
    var layout = paragraph(content.event, paint(if (rtl) arabic else kufi, size), inside, rtl)
    while (layout.lineCount > 2 && size > 9f) {
        size -= 0.5f
        layout = paragraph(content.event, paint(if (rtl) arabic else kufi, size), inside, rtl)
    }
    draw(layout, pad, height - 18 * unit - layout.height)
}
