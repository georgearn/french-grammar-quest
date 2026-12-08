plugins {
  `kotlin-dsl`
}

group = "com.example.buildlogic"

kotlin { jvmToolchain(17) }

dependencies {
  compileOnly(libs.android.gradlePlugin)
  compileOnly(libs.kotlin.gradlePlugin)
  compileOnly(libs.compose.gradlePlugin)
}

gradlePlugin {
  plugins {
    register("androidApplication") {
      id = libs.plugins.frenchquest.android.application.get().pluginId
      implementationClass = "AndroidApplicationConventionPlugin"
    }
    register("androidLibrary") {
      id = libs.plugins.frenchquest.android.library.get().pluginId
      implementationClass = "AndroidLibraryConventionPlugin"
    }
    register("androidCompose") {
      id = libs.plugins.frenchquest.android.compose.get().pluginId
      implementationClass = "AndroidComposeConventionPlugin"
    }
    register("androidFeature") {
      id = libs.plugins.frenchquest.android.feature.get().pluginId
      implementationClass = "AndroidFeatureConventionPlugin"
    }
    register("jvmLibrary") {
      id = libs.plugins.frenchquest.jvm.library.get().pluginId
      implementationClass = "JvmLibraryConventionPlugin"
    }
  }
}
