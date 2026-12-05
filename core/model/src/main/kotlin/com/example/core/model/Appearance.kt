package com.example.core.model

/** User's theme preference. [SYSTEM] follows the device's dark-mode setting. */
enum class ThemeMode { SYSTEM, LIGHT, DARK }

/**
 * Floating navigation bar look, in the spirit of the "glass" bars of patched YouTube/Reddit
 * clients: content scrolls under a blurred, tinted pill.
 */
data class GlassStyle(
  /** Off: an opaque floating bar, no blur. */
  val enabled: Boolean = true,
  /** Blur radius in dp. */
  val blurRadius: Float = 24f,
  /** Opacity of the surface tint laid over the blur (0 = clear glass, 1 = opaque). */
  val tintAlpha: Float = 0.55f,
  val showLabels: Boolean = true
) {
  companion object {
    const val MIN_BLUR = 4f
    const val MAX_BLUR = 48f
    const val MIN_TINT = 0.15f
    const val MAX_TINT = 0.95f
  }
}

data class Appearance(
  val themeMode: ThemeMode = ThemeMode.SYSTEM,
  /** True black backgrounds in dark mode, for OLED screens. */
  val pureBlack: Boolean = false,
  /** Material You: colours taken from the wallpaper (Android 12+). */
  val dynamicColor: Boolean = false,
  val glass: GlassStyle = GlassStyle()
)
