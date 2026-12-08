import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies

/**
 * A feature screen: Compose library on top of the core modules. Features never depend on each
 * other; the app module wires them together.
 */
class AndroidFeatureConventionPlugin : Plugin<Project> {
  override fun apply(target: Project) = with(target) {
    pluginManager.apply("frenchquest.android.library")
    pluginManager.apply("frenchquest.android.compose")
    dependencies {
      add("implementation", project(":core:model"))
      add("implementation", project(":core:data"))
      add("implementation", project(":core:designsystem"))
      add("implementation", project(":core:ui"))
      add("implementation", libs.findLibrary("androidx-compose-material3").get())
      add("implementation", libs.findLibrary("androidx-compose-material-icons-extended").get())
      add("implementation", libs.findLibrary("androidx-lifecycle-runtime-compose").get())
      add("implementation", libs.findLibrary("androidx-lifecycle-viewmodel-compose").get())
      add("testImplementation", libs.findLibrary("junit").get())
    }
  }
}
