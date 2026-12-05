import com.android.build.api.dsl.LibraryExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

/** Android library with the shared SDK levels and Java 17. Kotlin is built into AGP 9. */
class AndroidLibraryConventionPlugin : Plugin<Project> {
  override fun apply(target: Project) = with(target) {
    pluginManager.apply("com.android.library")
    extensions.configure<LibraryExtension> {
      compileSdk {
        version = release(BuildConfigValues.COMPILE_SDK) { minorApiLevel = BuildConfigValues.COMPILE_SDK_MINOR }
      }
      defaultConfig {
        minSdk = BuildConfigValues.MIN_SDK
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
      }
      compileOptions {
        sourceCompatibility = BuildConfigValues.JAVA
        targetCompatibility = BuildConfigValues.JAVA
      }
      testOptions { unitTests.isIncludeAndroidResources = true }
    }
  }
}
