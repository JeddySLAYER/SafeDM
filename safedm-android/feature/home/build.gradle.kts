plugins {
    alias(libs.plugins.roborazzi)
    alias(libs.plugins.safedm.android.feature)
}

// Captures de référence de l'écran, dont la police à 130 % (étape 10, accessibilité).
android {
    testOptions.unitTests.isIncludeAndroidResources = true
}

dependencies {
    testImplementation(libs.robolectric)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    testImplementation(libs.roborazzi.junit.rule)
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.androidx.test.ext.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
