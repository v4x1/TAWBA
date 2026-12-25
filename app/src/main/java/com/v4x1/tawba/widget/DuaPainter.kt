package com.v4x1.tawba.widget

import android.graphics.Paint
import android.text.StaticLayout
import com.v4x1.tawba.data.Dua

data class DuaContent(
    val title: String,
    val source: String,
    val text: String,
    val hint: String,
    val rtl: Boolean,
)

/** The sizes, in design units, a dua may be written at: as large as fits, never unreadably small. */
private val SIZES = (25 downTo 13).map { it.toFloat() }

/** The design is 390 by 190 units; the dua has all of it but the two small lines. */
private fun Card.duaLayout(text: String): StaticLayout? {
    val room = width - 36 * unit
    val tall = height - 80 * unit
    return SIZES.firstNotNullOfOrNull { size ->
        paragraph(text, paint(amiri, size), room, rtl = true).takeIf { it.height <= tall }
    }
}

/** Whether the whole of [dua] can be shown on this card. A dua is never cut off. */
fun Card.fits(dua: Dua): Boolean = duaLayout(dua.arabic) != null

/** The dua with its source, and how to get another. */
fun Card.drawDua(content: DuaContent) {
    val rtl = content.rtl
    val pad = 18 * unit
    val face = if (rtl) arabic else kufiMedium
    val title = paint(face, 15f, if (rtl) Paint.Align.RIGHT else Paint.Align.LEFT).fit(content.title, width * 0.3f)
    canvas.drawText(content.title, if (rtl) width - pad else pad, 32 * unit, title)
    val source = paint(arabic, 14f, if (rtl) Paint.Align.LEFT else Paint.Align.RIGHT).fit(content.source, width * 0.55f)
    canvas.drawText(content.source, if (rtl) pad else width - pad, 32 * unit, source)

    val layout = duaLayout(content.text)
    if (layout != null) {
        val top = 44 * unit + (height - 80 * unit - layout.height) / 2
        draw(layout, (width - layout.width) / 2f, top)
    }
    val hint = paint(if (rtl) arabic else kufi, 12f, if (rtl) Paint.Align.RIGHT else Paint.Align.LEFT)
        .fit(content.hint, width - 2 * pad)
    canvas.drawText(content.hint, if (rtl) width - pad else pad, height - 16 * unit, hint)
}
