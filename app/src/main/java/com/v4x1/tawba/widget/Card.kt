package com.v4x1.tawba.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import com.v4x1.tawba.R
import com.v4x1.tawba.domain.Sky
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * The picture a widget is made of: the prayer's gradient with what is drawn on it. A home screen
 * cannot be relied on to load the app's fonts or to shade a gradient that changes through the day,
 * so the whole card is drawn here.
 *
 * Measures are in the units of the design, which is [designWidth] by [designHeight]; [density]
 * gives the corners their 28 dp whatever the size of the widget.
 */
class Card(
    context: Context,
    val sky: Sky,
    val width: Int,
    val height: Int,
    density: Float,
    val designWidth: Float,
    val designHeight: Float,
) {
    val bitmap: Bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    /** Pixels in one unit of the design. */
    val unit = minOf(width / designWidth, height / designHeight)

    val ink = sky.text

    val kufi by lazy { font(context, R.font.reem_kufi) }
    val kufiMedium by lazy { font(context, R.font.reem_kufi_medium) }
    val ruqaa by lazy { font(context, R.font.aref_ruqaa) }
    val amiri by lazy { font(context, R.font.amiri) }
    /** Arabic letters with the same figures as the other languages. */
    val arabic by lazy { font(context, R.font.tawba_arabic) }

    init {
        background(density)
    }

    private fun font(context: Context, id: Int): Typeface = ResourcesCompat.getFont(context, id) ?: Typeface.DEFAULT

    private fun background(density: Float) {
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

    /** Cuts an opening through the card, for something underneath to show. */
    fun open(left: Float, top: Float, right: Float, bottom: Float) {
        val clear = Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR) }
        canvas.drawRect(left, top, right, bottom, clear)
    }

    /** The text colour, [alpha] of 1 being solid. */
    fun faded(alpha: Float): Int = ink and 0x00FFFFFF or ((alpha * 255).toInt() shl 24)

    /** A text paint; [size] is in design units. */
    fun paint(face: Typeface, size: Float, align: Paint.Align = Paint.Align.LEFT, color: Int = ink) =
        TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            typeface = face
            textSize = size * unit
            this.color = color
            textAlign = align
        }

    /** Makes long text smaller so that it is never cut off. */
    fun <T : Paint> T.fit(text: String, room: Float): T {
        val wide = measureText(text)
        if (wide > room && room > 0) textSize *= room / wide
        return this
    }

    /** [usual], or lower when tall letters would come too close to the top edge. */
    fun Paint.baselineFor(text: String, usual: Float): Float {
        val bounds = Rect()
        getTextBounds(text, 0, text.length, bounds)
        return maxOf(usual, 14 * unit - bounds.top)
    }

    /** Lines that wrap inside [room] pixels, centred unless [align] says otherwise. */
    fun paragraph(
        text: String,
        paint: TextPaint,
        room: Float,
        rtl: Boolean,
        spacing: Float = 1f,
        align: Layout.Alignment = Layout.Alignment.ALIGN_CENTER,
    ): StaticLayout {
        // A layout does its own alignment.
        paint.textAlign = Paint.Align.LEFT
        return StaticLayout.Builder.obtain(text, 0, text.length, paint, room.toInt().coerceAtLeast(1))
            .setAlignment(align)
            .setTextDirection(if (rtl) TextDirectionHeuristics.RTL else TextDirectionHeuristics.LTR)
            .setLineSpacing(0f, spacing)
            .setIncludePad(false)
            .build()
    }

    fun draw(layout: StaticLayout, left: Float, top: Float) {
        canvas.save()
        canvas.translate(left, top)
        layout.draw(canvas)
        canvas.restore()
    }

    /** A sentence in the middle, for when there is nothing else to show. */
    fun message(text: String) {
        val layout = paragraph(text, paint(arabic, 14f), width - 28 * unit, rtl = false)
        draw(layout, (width - layout.width) / 2f, (height - layout.height) / 2f)
    }

    /**
     * Large figures. Every digit gets the same room, as Reem Kufi's "1" is narrow and the number
     * would otherwise shift from minute to minute.
     */
    class Figures(private val paint: Paint, private val text: String) {
        // A little less than the widest digit, so that the narrow ones do not leave holes.
        private val cell get() = ('0'..'9').maxOf { paint.measureText(it.toString()) } * 0.92f
        private fun advance(c: Char, cell: Float) = if (c.isDigit()) cell else paint.measureText(c.toString())
        val width get() = cell.let { cell -> text.sumOf { advance(it, cell).toDouble() }.toFloat() }

        /** The empty room to the left of the first figure, which stands against the margin. */
        val spare get() = if (text.firstOrNull()?.isDigit() == true) (cell - paint.measureText(text.take(1))) / 2 else 0f

        fun draw(canvas: Canvas, left: Float, baseline: Float) {
            var x = left
            val cell = cell
            text.forEach { c ->
                val step = advance(c, cell)
                canvas.drawText(c.toString(), x + (step - paint.measureText(c.toString())) / 2, baseline, paint)
                x += step
            }
        }
    }

    /** The paint whose figures are [height] units tall. */
    fun figurePaint(height: Float): TextPaint {
        val paint = paint(kufiMedium, 100f)
        val zero = Rect()
        paint.getTextBounds("0", 0, 1, zero)
        paint.textSize = paint.textSize * (height * unit) / zero.height().coerceAtLeast(1)
        return paint
    }
}
