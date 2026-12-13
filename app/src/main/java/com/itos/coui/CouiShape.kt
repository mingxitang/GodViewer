// SPDX-License-Identifier: MPL-2.0
// Adapted for Android Views from ItosEO/COUI-Kit 1b5b6d8a527b56f1f3928f7c78db0d60d36622df.
// Source and modifications: see third_party/COUI-Kit/README.md.
package com.itos.coui

import android.graphics.Path
import android.util.SizeF as Size
import kotlin.math.ceil
import kotlin.math.pow
import kotlin.math.sqrt

internal const val CouiCornerWeight = 2.5f
internal class CouiShape(val radius: Float, private val cornerWeight: Float = CouiCornerWeight) {
    fun createOutline(size: Size): Path {
        val r = radius.coerceIn(0f, minOf(size.width, size.height).coerceAtLeast(0f) / 2f)
        val sample = sampleHalfCorner(r, cornerWeight.toDouble())
        val path = Path()
        path.moveTo(r, 0f)
        repeat(4) { corner ->
            appendCorner(path, size, r, corner, sample)
        }
        path.close()
        return path
    }
}

private class HalfCornerSample(val segments: Int, val diagonal: Double, val halfCorner: DoubleArray)

private fun sampleHalfCorner(r: Float, weight: Double): HalfCornerSample {
    val diagonal = 0.5.pow(1.0 / weight)
    // 每半角在斜率不超过 1 的区间采样, 线段相对原曲线的误差上限为 0.05px。
    val segments = ceil(sqrt(r * (weight - 1.0) * diagonal / (4.0 * 0.05))).toInt().coerceAtLeast(1)
    val halfCorner = DoubleArray(segments + 1) { index ->
        (1.0 - (diagonal * index / segments).pow(weight)).pow(1.0 / weight)
    }
    return HalfCornerSample(segments, diagonal, halfCorner)
}

private fun appendCorner(path: Path, size: Size, r: Float, corner: Int, sample: HalfCornerSample) {
    val segments = sample.segments
    val diagonal = sample.diagonal
    val halfCorner = sample.halfCorner
    for (index in 0..segments * 2) {
        val firstHalf = index <= segments
        val halfIndex = if (firstHalf) index else segments * 2 - index
        val a = diagonal * halfIndex / segments
        val b = halfCorner[halfIndex]
        val x = (r * if (firstHalf) a else b).toFloat()
        val y = (r * if (firstHalf) b else a).toFloat()
        when (corner) {
            0 -> path.lineTo(size.width - r + x, r - y)
            1 -> path.lineTo(size.width - r + y, size.height - r + x)
            2 -> path.lineTo(r - x, size.height - r + y)
            else -> path.lineTo(r - y, r - x)
        }
    }
}
