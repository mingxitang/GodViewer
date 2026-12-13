package com.godviewer.app.target.edit

import android.content.Context
import android.graphics.Canvas
import android.animation.ValueAnimator
import com.itos.coui.CouiSliderRenderer
import com.itos.coui.CouiSliderMotion
import com.itos.coui.CouiSliderDefaults
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import com.godviewer.app.shared.IGNORE_HOOK
import com.godviewer.app.R
import com.godviewer.app.shared.GvLog
import com.godviewer.app.target.hook.ModuleRes.moduleRes
import kotlin.math.roundToInt

internal class CouiVerticalSlider(
    context: Context,
    private val accent: Int,
    private val begin: () -> Int,
    private val preview: (Int) -> Unit,
    private val end: () -> Unit,
) : View(context) {

    private val density = resources.displayMetrics.density
    private val trackWidth = 20f * density
    private var count = 0
    private var current = -1
    private val renderer = CouiSliderRenderer(density)
    private val motion = CouiSliderMotion()
    private val colors = CouiSliderDefaults.colors(accent)
    private val press = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = 140
        addUpdateListener {
            motion.heightFraction = it.animatedValue as Float
            invalidate()
        }
    }
    private var dragging = false
        set(value) {
            field = value
            press.cancel()
            press.setFloatValues(motion.heightFraction, if (value) 1f else 0f)
            press.start()
        }

    override fun onDetachedFromWindow() {
        press.cancel()
        renderer.dispose()
        end()
        super.onDetachedFromWindow()
    }

    init {
        tag = IGNORE_HOOK
        isClickable = true
        contentDescription = moduleRes.getText(R.string.sidebar_components)
    }

    fun update(index: Int, size: Int) {
        count = size
        current = if (size == 0) -1 else index
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        motion.length = (height - 28f * density).coerceAtLeast(0f)
        motion.visualFraction = current.coerceAtLeast(0).toFloat() / (count - 1).coerceAtLeast(1)
        val checkpoint = canvas.save()
        canvas.translate(width.toFloat(), 0f)
        canvas.rotate(90f)
        renderer.draw(canvas, width.toFloat(), motion, colors, enabled = true, rtl = false, tickCount = 0)
        canvas.restoreToCount(checkpoint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        runCatching {
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    parent.requestDisallowInterceptTouchEvent(true)
                    dragging = true
                    current = -1
                    count = begin()
                    move(event.y)
                    invalidate()
                }
                MotionEvent.ACTION_MOVE -> if (dragging) move(event.y)
                MotionEvent.ACTION_UP -> {
                    if (dragging) move(event.y)
                    finishDrag()
                    performClick()
                }
                MotionEvent.ACTION_CANCEL -> finishDrag()
            }
            Unit
        }.onFailure {
            finishDrag()
            GvLog.e("Sidebar", "slider failed", it)
        }
        return true
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    private fun move(y: Float) {
        if (count == 0) return
        val index = sliderIndex(y, height, trackWidth.roundToInt(), count)
        if (index == current) return
        preview(index)
        performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }

    private fun finishDrag() {
        dragging = false
        end()
        invalidate()
    }
}

// COUI-Kit reserves 14dp for each track cap at a resting width of 20dp.
internal fun sliderIndex(y: Float, height: Int, width: Int, count: Int): Int {
    if (count <= 0) return -1
    val start = width * 14f / 20f
    val length = height - 2 * start
    if (length <= 0f) return 0
    return (((y - start) / length).coerceIn(0f, 1f) * (count - 1)).roundToInt()
}

internal fun stepIndex(index: Int, delta: Int, count: Int): Int = when {
    count <= 0 -> -1
    index >= 0 -> (index + delta).coerceIn(0, count - 1)
    delta < 0 -> count - 1
    else -> 0
}
