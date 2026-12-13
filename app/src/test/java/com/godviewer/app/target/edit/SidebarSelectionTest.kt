package com.godviewer.app.target.edit

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SidebarSelectionTest {
    @Test fun emptyAndSingleItemPages() {
        assertEquals(-1, sliderIndex(42f, 200, 20, 0))
        assertEquals(-1, stepIndex(-1, 1, 0))
        assertEquals(0, sliderIndex(180f, 200, 20, 1))
        assertEquals(0, stepIndex(0, -1, 1))
    }

    @Test fun trackCapsAndCenter() {
        assertEquals(0, sliderIndex(-20f, 200, 20, 9))
        assertEquals(0, sliderIndex(14f, 200, 20, 9))
        assertEquals(4, sliderIndex(100f, 200, 20, 9))
        assertEquals(8, sliderIndex(186f, 200, 20, 9))
        assertEquals(8, sliderIndex(220f, 200, 20, 9))
        assertEquals(0, sliderIndex(0f, 0, 20, 9))
    }

    @Test fun stepsReachEveryItemOnDensePages() {
        var current = -1
        repeat(1000) {
            current = stepIndex(current, 1, 1000)
            assertEquals(it, current)
        }
        assertEquals(999, stepIndex(-1, -1, 1000))
        assertEquals(999, stepIndex(current, 1, 1000))
        assertEquals(998, stepIndex(current, -1, 1000))
        assertEquals(0, stepIndex(0, -1, 1000))
        val indices = (0..200).map { sliderIndex(it.toFloat(), 200, 20, 1000) }
        assertTrue(indices.zipWithNext().all { (a, b) -> a <= b })
    }
}
