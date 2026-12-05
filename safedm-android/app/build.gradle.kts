plugins {
    alias(libs.plugins.safedm.android.application)
    alias(libs.plugins.safedm.android.compose)
    alias(libs.plugins.safedm.android.hilt)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.safedm.app"

    defaultConfig {
        // Même identifiant que l'app React Native : la V2 se met à jour par-dessus.
        applicationId = "com.safedmmobile"
        // L'app RN est en 1.1.5 (versionCode 10105) : la V2 repart au-dessus.
        versionCode = 20000
        versionName = "2.0.0"
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".dev"
            versionNameSuffix = "-dev"
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            // Seulement les processeurs des vrais téléphones : x86 ne sert qu'aux émulateurs (debug).
            // Divise par deux l'APK direct, téléchargé souvent sur données mobiles.
            ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a") }
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    // Distribution : Play Store et APK direct (docs/ANDROID_MIGRATION_PLAN.md §11).
    flavorDimensions += "distribution"
    productFlavors {
        create("play") {
            dimension = "distribution"
            buildConfigField("String", "DISTRIBUTION", "\"play\"")
        }
        create("direct") {
            dimension = "distribution"
            buildConfigField("String", "DISTRIBUTION", "\"direct\"")
        }
    }

    buildFeatures { buildConfig = true }
}

dependencies {
    implementation(projects.core.designsystem)
    implementation(projects.core.ui)
    implementation(projects.core.model)
    implementation(projects.core.common)
    implementation(projects.core.domain)
    implementation(projects.core.data)
    implementation(projects.core.notifications)
    implementation(projects.monitoring)
    implementation(projects.workers)
    implementation(projects.update)
    implementation(libs.androidx.hilt.work)

    implementation(projects.feature.onboarding)
    implementation(projects.feature.home)
    implementation(projects.feature.verify)
    implementation(projects.feature.result)
    implementation(projects.feature.linkguard)
    implementation(projects.feature.alerts)
    implementation(projects.feature.report)
    implementation(projects.feature.guide)
    implementation(projects.feature.community)
    implementation(projects.feature.news)
    implementation(projects.feature.settings)

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.junit)
}
