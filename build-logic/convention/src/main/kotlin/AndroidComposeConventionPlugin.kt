import com.android.build.api.dsl.CommonExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies

/** Compose compiler, the Compose BOM and tooling, on an app or library module. */
class AndroidComposeConventionPlugin : Plugin<Project> {
  override fun apply(target: Project) = with(target) {
    pluginManager.apply("org.jetbrains.kotlin.plugin.compose")
    extensions.getByType(CommonExtension::class.java).buildFeatures.compose = true
    dependencies {
      val bom = platform(libs.findLibrary("androidx-compose-bom").get())
      add("implementation", bom)
      add("androidTestImplementation", bom)
      add("implementation", libs.findLibrary("androidx-compose-ui-tooling-preview").get())
      add("debugImplementation", libs.findLibrary("androidx-compose-ui-tooling").get())
    }
  }
}
