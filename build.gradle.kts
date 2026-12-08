// Top-level build file. Versions are pinned here so every module and build-logic resolve the same ones.
plugins {
  alias(libs.plugins.android.application) apply false
  alias(libs.plugins.android.library) apply false
  alias(libs.plugins.kotlin.compose) apply false
  alias(libs.plugins.kotlin.jvm) apply false
  alias(libs.plugins.google.devtools.ksp) apply false
}
