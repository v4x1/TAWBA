package com.v4x1.tawba.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import com.v4x1.tawba.R
import com.v4x1.tawba.domain.Sky
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** Everything written on the square widget. */
data class NowContent(
    /** The prayer's name in French or English; null in Arabic, where one name is enough. */
    val name: String?,
    val arabicName: String,
    /** Hours and minutes still to wait, such as "1:12". */
    val countdown: String,
    val until: String,
    val progress: Float,
    val sky: Sky,
    val description: String,
)

/**
 * Draws the widget as one picture. A home screen cannot be relied on to load the app's fonts,
 * to shade a gradient that changes through the day, or to count down without seconds.
 * The measures are those of the design, on a square 180 units wide.
 */
class NowPainter(private val context: Context) {
    private fun font(id: Int): Typeface = ResourcesCompat.getFont(context, id) ?: Typeface.DEFAULT

    private val kufi = font(R.font.reem_kufi)
    private val kufiMedium = font(R.font.reem_kufi_medium)
    private val ruqaa = font(R.font.aref_ruqaa)
    private val arabic = font(R.font.tawba_arabic)

    /** [density] gives the corners their 28 dp whatever the size of the widget. */
    fun draw(content: NowContent, width: Int, height: Int, density: Float): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        background(canvas, content.sky, width, height, density)

        val unit = minOf(width, height) / 180f
        val pad = 18 * unit
        val inside = width - 2 * pad
        val rtl = content.name == null
        // Where a line starts: on the right in Arabic.
        val start = if (rtl) width - pad else pad
        val startAlign = if (rtl) Paint.Align.RIGHT else Paint.Align.LEFT
        val color = content.sky.text

        if (content.name == null) {
            val title = paint(ruqaa, 29 * unit, color, startAlign).fit(content.arabicName, inside)
            canvas.drawText(content.arabicName, start, title.baselineFor(content.arabicName, 46 * unit, unit), title)
        } else {
            val title = paint(ruqaa, 25 * unit, color, Paint.Align.RIGHT).fit(content.arabicName, inside / 2)
            canvas.drawText(content.arabicName, width - pad, title.baselineFor(content.arabicName, 41 * unit, unit), title)
            val free = inside - title.measureText(content.arabicName) - 8 * unit
            val name = paint(kufiMedium, 18 * unit, color, Paint.Align.LEFT).fit(content.name, free)
            canvas.drawText(content.name, pad, 40 * unit, name)
        }

        countdown(canvas, content.countdown, color, unit, width, height, rtl)

        val small = paint(if (rtl) arabic else kufi, (if (rtl) 15.5f else 14.5f) * unit, color, startAlign)
            .fit(content.until, inside)
        canvas.drawText(content.until, start, height - 36 * unit, small)

        val bar = RectF(pad, height - 23 * unit, width - pad, height - 19.5f * unit)
        val fill = Paint(Paint.ANTI_ALIAS_FLAG)
        fill.color = color and 0x00FFFFFF or 0x4D000000
        canvas.drawRoundRect(bar, bar.height() / 2, bar.height() / 2, fill)
        val done = inside * content.progress
        if (done > 0) {
            val length = done.coerceAtLeast(bar.height())
            val part = if (rtl) {
                RectF(bar.right - length, bar.top, bar.right, bar.bottom)
            } else {
                RectF(bar.left, bar.top, bar.left + length, bar.bottom)
            }
            fill.color = color
            canvas.drawRoundRect(part, bar.height() / 2, bar.height() / 2, fill)
        }
        return bitmap
    }

    /** A sentence in the middle, for when there is nothing to count down to. */
    fun message(text: String, sky: Sky, width: Int, height: Int, density: Float): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        background(canvas, sky, width, height, density)
        val unit = minOf(width, height) / 180f
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = arabic
            textSize = 15 * unit
            color = sky.text
        }
        val room = (width - 36 * unit).toInt().coerceAtLeast(1)
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, room)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .build()
        canvas.translate((width - room) / 2f, (height - layout.height) / 2f)
        layout.draw(canvas)
        return bitmap
    }

    private fun background(canvas: Canvas, sky: Sky, width: Int, height: Int, density: Float) {
        // A gradient at 160 degrees: downwards, leaning a little to the right.
        val angle = Math.toRadians(160.0)
        val dx = sin(angle).toFloat()
        val dy = -cos(angle).toFloat()
        val half = (abs(width * dx) + abs(height * dy)) / 2
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG)
        paint.shader = LinearGradient(
            width / 2f - dx * half,
            height / 2f - dy * half,
            width / 2f + dx * half,
            height / 2f + dy * half,
            sky.top,
            sky.bottom,
            Shader.TileMode.CLAMP,
        )
        val radius = minOf(28 * density, minOf(width, height) / 2f)
        canvas.drawRoundRect(0f, 0f, width.toFloat(), height.toFloat(), radius, radius, paint)
    }

    private fun paint(face: Typeface, size: Float, ink: Int, align: Paint.Align) =
        Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            typeface = face
            textSize = size
            color = ink
            textAlign = align
        }

    /** [usual], or lower when the letters would come too close to the top edge. */
    private fun Paint.baselineFor(text: String, usual: Float, unit: Float): Float {
        val bounds = Rect()
        getTextBounds(text, 0, text.length, bounds)
        return maxOf(usual, 14 * unit - bounds.top)
    }

    /** Makes long text smaller so that it is never cut off. */
    private fun Paint.fit(text: String, room: Float): Paint {
        val width = measureText(text)
        if (width > room && room > 0) textSize *= room / width
        return this
    }

    /**
     * The large figures. Every digit gets the same room, as this font's "1" is narrow and the
     * number would otherwise shift from minute to minute.
     */
    private fun countdown(
        canvas: Canvas,
        text: String,
        ink: Int,
        unit: Float,
        width: Int,
        height: Int,
        rtl: Boolean,
    ) {
        val paint = paint(kufiMedium, 100f, ink, Paint.Align.LEFT)
        val zero = Rect()
        paint.getTextBounds("0", 0, 1, zero)
        paint.textSize = 100f * (42 * unit) / zero.height().coerceAtLeast(1)

        // A little less than the widest digit, so that the narrow ones do not leave holes.
        fun cell() = ('0'..'9').maxOf { paint.measureText(it.toString()) } * 0.92f
        fun advance(c: Char, cell: Float) = if (c.isDigit()) cell else paint.measureText(c.toString())
        fun total() = cell().let { cell -> text.sumOf { advance(it, cell).toDouble() }.toFloat() }

        val room = width - 36 * unit
        if (total() > room) paint.textSize *= room / total()

        val cell = cell()
        // The first figure stands against the margin, like the lines above and below it.
        val spare = (cell - paint.measureText(text.take(1))) / 2
        var x = if (rtl) width - 18 * unit - total() else 18 * unit - spare
        paint.getTextBounds("0", 0, 1, zero)
        val baseline = height / 2f + zero.height() / 2f
        text.forEach { c ->
            val step = advance(c, cell)
            canvas.drawText(c.toString(), x + (step - paint.measureText(c.toString())) / 2, baseline, paint)
            x += step
        }
    }
}
