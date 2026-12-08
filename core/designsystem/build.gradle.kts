plugins {
  alias(libs.plugins.frenchquest.android.library)
  alias(libs.plugins.frenchquest.android.compose)
}

android { namespace = "com.example.core.designsystem" }

dependencies {
  api(project(":core:model"))
  api(libs.androidx.compose.material3)
  api(libs.androidx.compose.ui)
  api(libs.haze)
  api(libs.haze.blur)
  implementation(libs.androidx.compose.material.icons.extended)
}
