package com.v4x1.tawba.widget

import android.graphics.Paint
import android.graphics.RectF
import android.text.StaticLayout
import com.v4x1.tawba.data.Dua

data class DuaContent(
    val text: String,
    /** Who the dua is from and where it is written down. */
    val source: String,
    val rtl: Boolean,
)

/** The sizes, in design units, a dua may be written at: as large as fits, never unreadably small. */
private val SIZES = (32 downTo 13).map { it.toFloat() }

/** At most two lines under the dua. */
private fun Card.sourceLayout(source: String): StaticLayout {
    var size = 13f
    var layout = paragraph(source, paint(arabic, size), width - 36 * unit, rtl = true)
    while (layout.lineCount > 2 && size > 9f) {
        size -= 1f
        layout = paragraph(source, paint(arabic, size), width - 36 * unit, rtl = true)
    }
    return layout
}

/** The design is 390 by 190 units: the dua has all that the button and the source leave. */
private fun Card.duaLayout(dua: String, sourceHeight: Int): StaticLayout? {
    val room = width - 36 * unit
    val tall = height - sourceHeight - 46 * unit
    return SIZES.firstNotNullOfOrNull { size ->
        paragraph(dua, paint(amiri, size), room, rtl = true).takeIf { it.height <= tall }
    }
}

/** Whether the whole of [dua] can be shown on this card. A dua is never cut off. */
fun Card.fits(dua: Dua): Boolean = duaLayout(dua.arabic, sourceLayout(dua.source).height) != null

/** The dua large in the middle, its source at the bottom and the button for another in the corner. */
fun Card.drawDua(content: DuaContent) {
    val source = sourceLayout(content.source)
    val bottom = height - 10 * unit
    draw(source, (width - source.width) / 2f, bottom - source.height)

    val layout = duaLayout(content.text, source.height)
    if (layout != null) {
        val above = 34 * unit
        val below = bottom - source.height - 2 * unit
        draw(layout, (width - layout.width) / 2f, above + (below - above - layout.height) / 2)
    }
    reload(width - 26 * unit, 22 * unit)
}

/** A round arrow on a faint disc. The whole card answers a tap, this shows that it does. */
private fun Card.reload(x: Float, y: Float) {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    paint.color = faded(0.18f)
    canvas.drawCircle(x, y, 14 * unit, paint)

    paint.color = ink
    paint.style = Paint.Style.STROKE
    paint.strokeWidth = 2.2f * unit
    paint.strokeCap = Paint.Cap.ROUND
    paint.strokeJoin = Paint.Join.ROUND
    val r = 6.5f * unit
    canvas.drawArc(RectF(x - r, y - r, x + r, y + r), -20f, 295f, false, paint)
    // The arrow head, at the end of the arc (at -85 degrees).
    val endX = x + r * 0.087f
    val endY = y - r * 0.996f
    val head = 3.6f * unit
    canvas.drawLine(endX, endY, endX - head, endY - head * 0.75f, paint)
    canvas.drawLine(endX, endY, endX - head * 0.8f, endY + head * 0.85f, paint)
}
