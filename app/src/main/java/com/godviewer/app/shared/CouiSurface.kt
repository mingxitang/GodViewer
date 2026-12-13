package com.godviewer.app.shared

import android.content.res.ColorStateList
import android.content.res.Resources
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Outline
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.graphics.drawable.RippleDrawable
import android.os.Build
import android.util.SizeF
import com.itos.coui.CouiCapsuleShape
import com.itos.coui.CouiShape

/** The panel, press mask and clipping outline use the same COUI-Kit contour. */
class CouiSurface(
    color: Int = -1,
    private val radius: Float = 24f * Resources.getSystem().displayMetrics.density,
    private val capsule: Boolean = false,
) : Drawable() {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
    private val path = Path()

    override fun onBoundsChange(bounds: Rect) {
        path.rewind()
        if (bounds.isEmpty) return
        val size = SizeF(bounds.width().toFloat(), bounds.height().toFloat())
        val r = if (capsule) minOf(size.width, size.height) / 2 else radius
        if (Build.VERSION.SDK_INT < 33) {
            // Older Android only supports clipToOutline for round rects and circles.
            path.addRoundRect(android.graphics.RectF(bounds), r, r, Path.Direction.CW)
        } else {
            path.set(if (capsule) CouiCapsuleShape.createOutline(size) else CouiShape(radius).createOutline(size))
            path.offset(bounds.left.toFloat(), bounds.top.toFloat())
        }
    }

    override fun getOutline(outline: Outline) {
        if (Build.VERSION.SDK_INT >= 33) outline.setPath(path)
        else outline.setRoundRect(bounds, if (capsule) minOf(bounds.width(), bounds.height()) / 2f else radius)
        outline.alpha = paint.alpha / 255f
    }

    private var border: Paint? = null

    internal fun highlight(fill: Int, stroke: Int, width: Int) = CouiSurface(fill, radius, capsule).apply {
        border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = width * 2f
            color = stroke
        }
    }

    override fun draw(canvas: Canvas) {
        canvas.drawPath(path, paint)
        border?.let {
            val checkpoint = canvas.save()
            canvas.clipPath(path)
            canvas.drawPath(path, it)
            canvas.restoreToCount(checkpoint)
        }
    }
    override fun setAlpha(alpha: Int) { paint.alpha = alpha; invalidateSelf() }
    override fun setColorFilter(filter: ColorFilter?) { paint.colorFilter = filter; invalidateSelf() }
    @Deprecated("Deprecated in Android")
    override fun getOpacity() = PixelFormat.TRANSLUCENT

    companion object {
        fun button(color: Int) = RippleDrawable(ColorStateList.valueOf(0x20000000),
            CouiSurface(color, capsule = true), CouiSurface(-1, capsule = true))
    }
}
