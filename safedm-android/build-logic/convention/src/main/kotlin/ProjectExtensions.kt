import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalog
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.api.JavaVersion
import org.gradle.kotlin.dsl.getByType
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

internal val Project.libs: VersionCatalog
    get() = extensions.getByType<VersionCatalogsExtension>().named("libs")

internal fun VersionCatalog.lib(alias: String) = findLibrary(alias).get()

internal object SafeDmSdk {
    const val COMPILE = 37
    const val COMPILE_MINOR = 2
    const val TARGET = 36
    const val MIN = 24
    val JAVA = JavaVersion.VERSION_17
    val JVM_TARGET = JvmTarget.JVM_17
}

/** Namespace dérivé du chemin Gradle : `:core:designsystem` → `com.safedm.core.designsystem`. */
internal val Project.safedmNamespace: String
    get() = "com.safedm" + path.replace(':', '.').replace('-', '_')

internal fun Project.configureKotlin() {
    tasks.withType<KotlinCompile>().configureEach {
        compilerOptions {
            jvmTarget.set(SafeDmSdk.JVM_TARGET)
            allWarningsAsErrors.set(false)
            freeCompilerArgs.addAll("-Xjsr305=strict", "-opt-in=kotlin.RequiresOptIn")
        }
    }
}
