# ItosEO/COUI-Kit

[Upstream source](https://github.com/ItosEO/COUI-Kit/tree/1b5b6d8a527b56f1f3928f7c78db0d60d36622df/coui/src/main/java/com/itos/coui) · MPL-2.0

The modified sources are in `app/src/main/java/com/itos/coui`. `shape/CouiShape.kt` and `shape/CouiCapsuleShape.kt` use Android Path, PointF and SizeF. `slider/CouiSliderRenderer.kt` and `slider/CouiSliderDefaults.kt` use Android Canvas, light ARGB colors and a View animation in place of Compose state. The discrete vertical selector omits fling and glitter. The GodViewer integration stays in Android Views.
