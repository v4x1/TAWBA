package com.v4x1.tawba.widget

import android.text.StaticLayout
import com.v4x1.tawba.data.Dua

data class DuaContent(
    val text: String,
    /** Who the dua is from and where it is written down. */
    val source: String,
    val rtl: Boolean,
)

/** The sizes, in design units, a dua may be written at: as large as fits, and never small. */
private val SIZES = (32 downTo 22).map { it.toFloat() }

/** A dua that takes more lines than this is left out, never cut. */
private const val MAX_LINES = 3

/** At most two lines under the dua. */
private fun Card.sourceLayout(source: String): StaticLayout {
    var size = 14f
    var layout = paragraph(source, paint(arabic, size), width - 36 * unit, rtl = true)
    while (layout.lineCount > 2 && size > 9f) {
        size -= 1f
        layout = paragraph(source, paint(arabic, size), width - 36 * unit, rtl = true)
    }
    return layout
}

/** The design is 390 by 190 units: the dua has all that the source leaves. */
private fun Card.duaLayout(dua: String, sourceHeight: Int): StaticLayout? {
    val room = width - 36 * unit
    val tall = height - sourceHeight - 28 * unit
    return SIZES.firstNotNullOfOrNull { size ->
        paragraph(dua, paint(amiri, size), room, rtl = true).takeIf { it.lineCount <= MAX_LINES && it.height <= tall }
    }
}

/** Whether the whole of [dua] can be shown on this card. A dua is never cut off. */
fun Card.fits(dua: Dua): Boolean = duaLayout(dua.arabic, sourceLayout(dua.source).height) != null

/** The dua large in the middle and its source at the bottom. A tap anywhere shows another. */
fun Card.drawDua(content: DuaContent) {
    val source = sourceLayout(content.source)
    val bottom = height - 10 * unit
    draw(source, (width - source.width) / 2f, bottom - source.height)

    val layout = duaLayout(content.text, source.height)
    if (layout != null) {
        val above = 14 * unit
        val below = bottom - source.height - 2 * unit
        draw(layout, (width - layout.width) / 2f, above + (below - above - layout.height) / 2)
    }
}
