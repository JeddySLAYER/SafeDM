import com.android.build.api.dsl.ApplicationExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

class AndroidApplicationConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("com.android.application")
        extensions.configure<ApplicationExtension> {
            compileSdk {
                version = release(SafeDmSdk.COMPILE) { minorApiLevel = SafeDmSdk.COMPILE_MINOR }
            }
            defaultConfig {
                minSdk = SafeDmSdk.MIN
                targetSdk = SafeDmSdk.TARGET
                testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
            }
            compileOptions {
                sourceCompatibility = SafeDmSdk.JAVA
                targetCompatibility = SafeDmSdk.JAVA
            }
            packaging { resources.excludes += "/META-INF/{AL2.0,LGPL2.1}" }
        }
        configureKotlin()
    }
}
