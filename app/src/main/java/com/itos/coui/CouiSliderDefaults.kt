// SPDX-License-Identifier: MPL-2.0
// Adapted for Android Views from ItosEO/COUI-Kit 1b5b6d8a527b56f1f3928f7c78db0d60d36622df.
// Source and modifications: see third_party/COUI-Kit/README.md.
package com.itos.coui

internal object CouiSliderDefaults {
    fun colors(primary: Int) = CouiSliderColors(
        activeTrack = primary,
        inactiveTrack = 0x1F000000,
        thumb = -1,
        activeTick = -1,
        inactiveTick = 0x42000000,
        thumbShadow = 0x1a000000,
    )
}
