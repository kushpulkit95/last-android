package com.pulkit.last.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import androidx.core.graphics.PathParser
import com.pulkit.last.R
import com.pulkit.last.ui.components.IconRegistry

internal data class WidgetArt(val icon: Bitmap, val counter: Bitmap)

internal fun Tracked.art(context: Context) = WidgetArt(iconBitmap(icon), counterBitmap(context, digits))

private fun iconBitmap(key: String): Bitmap {
    val bitmap = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    val rows = IconRegistry.spriteRows(key)
    if (rows == null) {
        canvas.scale(4f, 4f)
        canvas.drawPath(PathParser.createPathFromPathData(IconRegistry.vectorPath(key)), paint)
    } else {
        val unit = bitmap.width.toFloat() / rows.size
        canvas.scale(unit, unit)
        rows.forEachIndexed { y, row -> row.forEachIndexed { x, pixel ->
            if (pixel == '#') canvas.drawRect(x.toFloat(), y.toFloat(), x + 1f, y + 1f, paint)
        } }
    }
    return bitmap
}

// Resource tint is applied by the host. One density-independent mask serves all four sizes.
internal fun counterBitmap(context: Context, digits: String): Bitmap {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = context.resources.getFont(R.font.doto)
        fontVariationSettings = "'wght' 900, 'ROND' 100"
        textSize = 128f
    }
    val bounds = Rect()
    paint.getTextBounds(digits, 0, digits.length, bounds)
    val scale = minOf(1f, 376f / bounds.width().coerceAtLeast(1), 120f / bounds.height().coerceAtLeast(1))
    val bitmap = Bitmap.createBitmap(
        kotlin.math.ceil(bounds.width() * scale).toInt() + 8,
        kotlin.math.ceil(bounds.height() * scale).toInt() + 8, Bitmap.Config.ARGB_8888
    )
    Canvas(bitmap).apply {
        translate(4f, 4f)
        scale(scale, scale)
        drawText(digits, -bounds.left.toFloat(), -bounds.top.toFloat(), paint)
    }
    return bitmap
}
