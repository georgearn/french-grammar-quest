package com.example.core.data.prefs

import android.content.Context
import androidx.core.content.edit
import com.example.core.model.GenerationEngine
import com.example.core.model.NarratorVoice
import com.example.core.model.PodcastVoices
import com.example.core.model.Appearance
import com.example.core.model.GlassStyle
import com.example.core.model.ThemeMode

/**
 * Small persisted settings and "where was I" state, kept in SharedPreferences.
 *
 * The theme and API-key files keep their historical names so existing installs keep their values.
 */
internal class AppPreferences(context: Context) {

  private val app = context.applicationContext
  private val themePrefs = app.getSharedPreferences("theme_prefs", Context.MODE_PRIVATE)
  private val apiKeyPrefs = app.getSharedPreferences("gemini_api_prefs", Context.MODE_PRIVATE)
  private val prefs = app.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)

  var appearance: Appearance
    get() = Appearance(
      themeMode = enumOrDefault(themePrefs.getString(KEY_THEME, null), ThemeMode.SYSTEM),
      pureBlack = themePrefs.getBoolean(KEY_PURE_BLACK, false),
      dynamicColor = themePrefs.getBoolean(KEY_DYNAMIC_COLOR, false),
      glass = GlassStyle(
        enabled = themePrefs.getBoolean(KEY_GLASS_ENABLED, true),
        blurRadius = themePrefs.getFloat(KEY_GLASS_BLUR, GlassStyle().blurRadius)
          .coerceIn(GlassStyle.MIN_BLUR, GlassStyle.MAX_BLUR),
        tintAlpha = themePrefs.getFloat(KEY_GLASS_TINT, GlassStyle().tintAlpha)
          .coerceIn(GlassStyle.MIN_TINT, GlassStyle.MAX_TINT),
        showLabels = themePrefs.getBoolean(KEY_GLASS_LABELS, true)
      )
    )
    set(value) = themePrefs.edit {
      putString(KEY_THEME, value.themeMode.name)
      putBoolean(KEY_PURE_BLACK, value.pureBlack)
      putBoolean(KEY_DYNAMIC_COLOR, value.dynamicColor)
      putBoolean(KEY_GLASS_ENABLED, value.glass.enabled)
      putFloat(KEY_GLASS_BLUR, value.glass.blurRadius)
      putFloat(KEY_GLASS_TINT, value.glass.tintAlpha)
      putBoolean(KEY_GLASS_LABELS, value.glass.showLabels)
    }

  var geminiApiKey: String
    get() = apiKeyPrefs.getString(KEY_API_KEY, "") ?: ""
    set(value) = apiKeyPrefs.edit { putString(KEY_API_KEY, value) }

  var exploreRuleId: String?
    get() = prefs.getString(KEY_EXPLORE_RULE, null)
    set(value) = prefs.edit { putString(KEY_EXPLORE_RULE, value) }

  /** CEFR level filter shared by the rule pickers and the Index; null means all levels. */
  var levelFilter: String?
    get() = prefs.getString(KEY_LEVEL_FILTER, null)
    set(value) = prefs.edit { putString(KEY_LEVEL_FILTER, value) }

  /** Rule the grammar map is focused on (shows its same-family neighbours). */
  var mapFocusRuleId: String?
    get() = prefs.getString(KEY_MAP_FOCUS, null)
    set(value) = prefs.edit { putString(KEY_MAP_FOCUS, value) }

  /** Voices last chosen for podcasts. */
  var podcastVoices: PodcastVoices
    get() = enumOrDefault(prefs.getString(KEY_PODCAST_VOICES, null), PodcastVoices.TWO_WOMEN)
    set(value) = prefs.edit { putString(KEY_PODCAST_VOICES, value.name) }

  /** Where reading texts are written: Gemini Nano on the device, or the cloud. */
  var generationEngine: GenerationEngine
    get() = enumOrDefault(prefs.getString(KEY_ENGINE, null), GenerationEngine.ON_DEVICE)
    set(value) = prefs.edit { putString(KEY_ENGINE, value.name) }

  /** Voice last chosen for audio overviews. */
  var narrator: NarratorVoice
    get() = enumOrDefault(prefs.getString(KEY_NARRATOR, null), NarratorVoice.KORE)
    set(value) = prefs.edit { putString(KEY_NARRATOR, value.name) }

  private inline fun <reified E : Enum<E>> enumOrDefault(raw: String?, default: E): E =
    raw?.let { name -> enumValues<E>().firstOrNull { it.name == name } } ?: default

  private companion object {
    const val KEY_THEME = "saved_theme_mode"
    const val KEY_PURE_BLACK = "pure_black"
    const val KEY_DYNAMIC_COLOR = "dynamic_color"
    const val KEY_GLASS_ENABLED = "glass_enabled"
    const val KEY_GLASS_BLUR = "glass_blur"
    const val KEY_GLASS_TINT = "glass_tint"
    const val KEY_GLASS_LABELS = "glass_labels"
    const val KEY_API_KEY = "gemini_api_key"
    const val KEY_EXPLORE_RULE = "explore_rule_id"
    const val KEY_LEVEL_FILTER = "level_filter"
    const val KEY_MAP_FOCUS = "map_focus_rule_id"
    const val KEY_PODCAST_VOICES = "podcast_voices"
    const val KEY_ENGINE = "generation_engine"
    const val KEY_NARRATOR = "narrator_voice"
  }
}
