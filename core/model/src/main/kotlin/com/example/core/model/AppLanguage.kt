package com.example.core.model

import java.util.Locale

/**
 * The app is French-first. [EN] is an on-demand help mode: the interface strings switch to
 * `values-en` and rule content shows its English explanations/translations.
 */
enum class AppLanguage(val locale: Locale) {
  FR(Locale.FRENCH),
  EN(Locale.ENGLISH)
}
