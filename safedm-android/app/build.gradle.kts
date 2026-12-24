import java.util.Properties

plugins {
    alias(libs.plugins.safedm.android.application)
    alias(libs.plugins.safedm.android.compose)
    alias(libs.plugins.safedm.android.hilt)
    alias(libs.plugins.kotlin.serialization)
}

val localProps = Properties().apply {
    rootProject.file("local.properties").takeIf { it.exists() }?.inputStream()?.use(::load)
}

fun config(key: String, env: String, default: String = ""): String =
    (localProps.getProperty(key) ?: providers.gradleProperty(key).orNull ?: System.getenv(env) ?: default).trim()

android {
    namespace = "com.safedm.app"

    defaultConfig {
        // Même identifiant que l'app React Native : la V2 se met à jour par-dessus.
        applicationId = "com.safedmmobile"
        // L'app RN est en 1.1.5 (versionCode 10105) : la V2 repart au-dessus.
        versionCode = 20002
        versionName = "2.0.0"
    }

    // Clé de publication, hors du dépôt. L'app 2.x remplace l'app React Native : ce DOIT être la même clé
    // (celle d'EAS : `eas credentials`), sinon Android refuse la mise à jour. Absente : release non signée.
    val storePath = config("safedm.release.storeFile", "SAFEDM_RELEASE_STORE_FILE")
    if (storePath.isNotEmpty()) {
        signingConfigs.create("release") {
            storeFile = file(storePath)
            storePassword = config("safedm.release.storePassword", "SAFEDM_RELEASE_STORE_PASSWORD")
            keyAlias = config("safedm.release.keyAlias", "SAFEDM_RELEASE_KEY_ALIAS")
            keyPassword = config("safedm.release.keyPassword", "SAFEDM_RELEASE_KEY_PASSWORD")
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".dev"
            versionNameSuffix = "-dev"
        }
        release {
            signingConfig = signingConfigs.findByName("release")
            isMinifyEnabled = true
            isShrinkResources = true
            // Seulement les processeurs des vrais téléphones : x86 ne sert qu'aux émulateurs (debug).
            // Divise par deux l'APK direct, téléchargé souvent sur données mobiles.
            ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a") }
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
        // Version à donner aux testeurs : optimisée comme la release, mais sous l'identifiant `.dev` et la clé de
        // debug. Elle s'installe à côté de l'app 1.x et par-dessus la version de développement.
        create("preview") {
            initWith(getByName("release"))
            matchingFallbacks += "release"
            applicationIdSuffix = ".dev"
            versionNameSuffix = "-test.2"
            signingConfig = signingConfigs.getByName("debug")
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
    testOptions.unitTests.isIncludeAndroidResources = true

    // Push (Firebase Cloud Messaging) : local.properties, puis propriété Gradle, puis variable d'environnement.
    // Tous vides = push désactivé, l'app relève alors les actualités toutes les 6 h (voir README).
    defaultConfig {
        buildConfigField("String", "FCM_PROJECT_ID", "\"${config("safedm.fcm.projectId", "SAFEDM_FCM_PROJECT_ID")}\"")
        buildConfigField("String", "FCM_APP_ID", "\"${config("safedm.fcm.appId", "SAFEDM_FCM_APP_ID")}\"")
        buildConfigField("String", "FCM_API_KEY", "\"${config("safedm.fcm.apiKey", "SAFEDM_FCM_API_KEY")}\"")
        buildConfigField("String", "FCM_SENDER_ID", "\"${config("safedm.fcm.senderId", "SAFEDM_FCM_SENDER_ID")}\"")
    }
}

dependencies {
    implementation(projects.core.designsystem)
    implementation(projects.core.ui)
    implementation(projects.core.model)
    implementation(projects.core.common)
    implementation(projects.core.domain)
    implementation(projects.core.data)
    implementation(projects.engine.api)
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
    implementation(projects.feature.file)
    implementation(projects.feature.settings)

    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.messaging)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
}
