package com.v4x1.tawba.widget

import android.graphics.Paint
import android.graphics.Rect
import android.text.Layout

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

    // This number does not tick, so its digits keep their own widths.
    val big = figurePaint(58f)
    big.textAlign = if (rtl) Paint.Align.RIGHT else Paint.Align.LEFT
    big.fit(content.day, inside)
    val zero = Rect()
    big.getTextBounds("0", 0, 1, zero)
    canvas.drawText(content.day, start, height / 2f + zero.height() / 2f - 4 * unit, big)

    // Stretched sideways, the line starts under the date instead of floating in the middle.
    val align = if (width > 1.3f * height) Layout.Alignment.ALIGN_NORMAL else Layout.Alignment.ALIGN_CENTER
    fun lines(size: Float) =
        paragraph(content.event, paint(if (rtl) arabic else kufi, size), inside, rtl, align = align)

    // At most two lines: a long name is written smaller.
    var size = 14f
    var layout = lines(size)
    while (layout.lineCount > 2 && size > 9f) {
        size -= 0.5f
        layout = lines(size)
    }
    draw(layout, pad, height - 18 * unit - layout.height)
}
