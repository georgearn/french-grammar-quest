plugins {
  alias(libs.plugins.frenchquest.android.library)
  alias(libs.plugins.frenchquest.android.compose)
}

android { namespace = "com.example.core.ui" }

dependencies {
  api(project(":core:model"))
  implementation(project(":core:data"))
  implementation(project(":core:designsystem"))
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
}
