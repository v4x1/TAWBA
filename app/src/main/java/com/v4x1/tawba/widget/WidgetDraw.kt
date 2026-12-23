package com.v4x1.tawba.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader

/** Draws the parts of a widget that RemoteViews cannot express dynamically: gradients and bars. */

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
