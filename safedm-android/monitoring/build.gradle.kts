plugins {
    alias(libs.plugins.safedm.android.library)
    alias(libs.plugins.safedm.android.hilt)
}

dependencies {
    implementation(projects.engine.api)
    implementation(projects.core.domain)
    implementation(projects.core.model)
    implementation(projects.core.common)
    implementation(projects.core.notifications)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.process)
}

android {
    testOptions.unitTests.isIncludeAndroidResources = true
}

dependencies {
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.ext.junit)
}
