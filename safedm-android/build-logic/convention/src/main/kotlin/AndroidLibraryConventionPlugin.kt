import com.android.build.api.dsl.LibraryExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies

class AndroidLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("com.android.library")
        extensions.configure<LibraryExtension> {
            namespace = safedmNamespace
            compileSdk {
                version = release(SafeDmSdk.COMPILE) { minorApiLevel = SafeDmSdk.COMPILE_MINOR }
            }
            defaultConfig {
                minSdk = SafeDmSdk.MIN
                testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
                consumerProguardFiles("consumer-rules.pro")
            }
            compileOptions {
                sourceCompatibility = SafeDmSdk.JAVA
                targetCompatibility = SafeDmSdk.JAVA
            }
            testOptions.unitTests.isReturnDefaultValues = true
        }
        configureKotlin()
        dependencies {
            add("testImplementation", libs.lib("junit"))
            add("testImplementation", libs.lib("kotlinx-coroutines-test"))
        }
    }
}
