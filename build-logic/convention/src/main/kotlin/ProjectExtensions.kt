import org.gradle.api.JavaVersion
import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalog
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.kotlin.dsl.getByType

internal val Project.libs: VersionCatalog
  get() = extensions.getByType<VersionCatalogsExtension>().named("libs")

internal object BuildConfigValues {
  const val COMPILE_SDK = 37
  /** Compose 1.13 needs the 37.1+ platform; 37.2 is the newest installed. */
  const val COMPILE_SDK_MINOR = 2
  const val MIN_SDK = 31
  const val TARGET_SDK = 36
  val JAVA = JavaVersion.VERSION_17
}
