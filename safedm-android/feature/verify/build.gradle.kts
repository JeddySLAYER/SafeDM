plugins {
    alias(libs.plugins.safedm.android.feature)
}

dependencies {
    // Scan QR : aperçu CameraX et décodage ML Kit embarqué (hors ligne, sans services Google).
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.compose)
    implementation(libs.mlkit.barcode.scanning)
    implementation(libs.androidx.activity.compose)
}
