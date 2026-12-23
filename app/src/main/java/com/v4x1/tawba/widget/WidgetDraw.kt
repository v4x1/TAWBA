package com.v4x1.tawba.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import android.util.TypedValue
import com.v4x1.tawba.R
import kotlin.math.ceil
import kotlin.math.max

/** Draws widget graphics that RemoteViews cannot express dynamically: gradients, bars, and text. */

private const val GRADIENT_ANGLE_DEG = 160f

/**
 * A rounded-rectangle card filled with a vertical gradient at 160° (darker at the top, lighter at
 * the bottom). Returned as a bitmap so it can be shown through an [android.widget.ImageView].
 */
fun roundedGradient(width: Int, height: Int, top: Int, bottom: Int, radiusPx: Float): Bitmap {
    val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val path = Path().apply {
        addRoundRect(RectF(0f, 0f, width.toFloat(), height.toFloat()), radiusPx, radiusPx, Path.Direction.CW)
    }
    canvas.clipPath(path)
    val (x0, y0, x1, y1) = gradientLine(width, height, GRADIENT_ANGLE_DEG)
    val paint = Paint().apply {
        shader = LinearGradient(x0, y0, x1, y1, intArrayOf(top, bottom), null, Shader.TileMode.CLAMP)
    }
    canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
    return bmp
}

/**
 * A thin progress bar: a faint full-width track with a solid fill from the start to [fraction]
 * (0f..1f). On right-to-left layouts the fill grows from the right.
 */
fun progressBar(width: Int, height: Int, fraction: Float, color: Int, rtl: Boolean): Bitmap {
    val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val r = height / 2f
    val track = Paint().apply { this.color = 0xFF7B8496.toInt() }
    canvas.drawRoundRect(RectF(0f, 0f, width.toFloat(), height.toFloat()), r, r, track)
    val fillW = (width * fraction.coerceIn(0f, 1f))
    if (fillW > 1f) {
        val fill = Paint().apply { this.color = color }
        val rect = if (rtl) {
            RectF(width - fillW, 0f, width.toFloat(), height.toFloat())
        } else {
            RectF(0f, 0f, fillW, height.toFloat())
        }
        canvas.drawRoundRect(rect, r, r, fill)
    }
    return bmp
}

/**
 * Draws Arabic prayer names with the bundled Aref Ruqaa font. A bitmap is used because launcher
 * RemoteViews can otherwise fall back to the system font instead of the XML font resource.
 */
fun arabicTextBitmap(context: Context, text: String, color: Int, textSizeSp: Float): Bitmap {
    val metrics = context.resources.displayMetrics
    val paint = TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
        typeface = context.resources.getFont(R.font.aref_ruqaa)
        textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, textSizeSp, metrics)
        this.color = color
    }
    val padding = ceil(2 * metrics.density).toInt()
    val textWidth = max(1, ceil(Layout.getDesiredWidth(text, paint)).toInt() + 2)
    val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, textWidth)
        .setAlignment(Layout.Alignment.ALIGN_NORMAL)
        .setTextDirection(TextDirectionHeuristics.RTL)
        .setIncludePad(false)
        .build()
    val bitmap = Bitmap.createBitmap(
        textWidth + padding * 2,
        max(1, layout.height + padding * 2),
        Bitmap.Config.ARGB_8888,
    )
    val canvas = Canvas(bitmap)
    canvas.translate(padding.toFloat(), padding.toFloat())
    layout.draw(canvas)
    return bitmap
}

/**
 * Endpoints of a linear gradient across a [width]×[height] box, using CSS-style angle maths so that
 * 0° points up and 160° leans slightly to the right (top darker, bottom lighter).
 */
private fun gradientLine(width: Int, height: Int, angleDeg: Float): FloatArray {
    val rad = Math.toRadians(angleDeg.toDouble())
    val dx = Math.sin(rad)
    val dy = -Math.cos(rad)
    val len = Math.abs(width * dx) + Math.abs(height * dy)
    val cx = width / 2.0
    val cy = height / 2.0
    return floatArrayOf(
        (cx - dx * len / 2).toFloat(),
        (cy - dy * len / 2).toFloat(),
        (cx + dx * len / 2).toFloat(),
        (cy + dy * len / 2).toFloat(),
    )
}
