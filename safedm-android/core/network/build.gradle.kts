import java.util.Properties

plugins {
    alias(libs.plugins.safedm.android.library)
    alias(libs.plugins.safedm.android.hilt)
    alias(libs.plugins.kotlin.serialization)
}

/**
 * Configuration réseau : `local.properties`, puis propriété Gradle, puis variable d'environnement
 * (CI). Aucun secret dans le dépôt : la clé Firebase et la clé publique d'empreinte sont publiques
 * par nature mais restent hors du code.
 */
val localProps = Properties().apply {
    rootProject.file("local.properties").takeIf { it.exists() }?.inputStream()?.use(::load)
}

fun config(key: String, env: String, default: String = ""): String =
    localProps.getProperty(key) ?: providers.gradleProperty(key).orNull ?: System.getenv(env) ?: default

android {
    buildFeatures { buildConfig = true }
    defaultConfig {
        buildConfigField("String", "API_BASE_URL", "\"${config("safedm.apiBaseUrl", "SAFEDM_API_BASE_URL", "https://safedmnew-back.fastapicloud.dev/api/v1/")}\"")
        buildConfigField("String", "FINGERPRINT_PUBLIC_KEY", "\"${config("safedm.fingerprintPublicKey", "SAFEDM_FINGERPRINT_PUBLIC_KEY")}\"")
        // Clé publique ECDSA P-256 (SPKI base64) des paquets de détection. Vide : mises à jour désactivées.
        buildConfigField("String", "INTEL_PUBLIC_KEY", "\"${config("safedm.intelPublicKey", "SAFEDM_INTEL_PUBLIC_KEY")}\"")
        buildConfigField("String", "FIREBASE_API_KEY", "\"${config("safedm.firebaseApiKey", "SAFEDM_FIREBASE_API_KEY")}\"")
    }
}

dependencies {
    implementation(projects.core.model)
    implementation(projects.core.common)
    implementation(projects.core.security)
    implementation(libs.kotlinx.serialization.json)
    api(libs.retrofit)
    implementation(libs.retrofit.kotlinx.serialization)
    api(libs.okhttp)
    implementation(libs.okhttp.logging)
    testImplementation(libs.okhttp.mockwebserver)
}
