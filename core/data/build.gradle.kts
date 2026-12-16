plugins {
  alias(libs.plugins.frenchquest.android.library)
  alias(libs.plugins.google.devtools.ksp)
}

android { namespace = "com.example.core.data" }

dependencies {
  api(project(":core:model"))
  api(libs.androidx.lifecycle.viewmodel.compose)
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.room.runtime)
  implementation(libs.androidx.room.ktx)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.okhttp)
  implementation(libs.mlkit.genai.prompt)
  ksp(libs.androidx.room.compiler)
  testImplementation(libs.junit)
  testImplementation(libs.org.json)
  testImplementation(libs.kotlinx.coroutines.test)
}
