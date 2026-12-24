package com.safedm.core.network

/** Valeurs de build exposées aux autres modules sans qu'ils voient BuildConfig. */
object NetworkConfig {
    val apiBaseUrl: String = BuildConfig.API_BASE_URL.let { if (it.endsWith("/")) it else "$it/" }
    val fingerprintPublicKey: String? = BuildConfig.FINGERPRINT_PUBLIC_KEY.ifBlank { null }
    val intelPublicKey: String? = BuildConfig.INTEL_PUBLIC_KEY.ifBlank { null }
    val firebaseApiKey: String? = BuildConfig.FIREBASE_API_KEY.ifBlank { null }
}
