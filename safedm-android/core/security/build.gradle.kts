plugins {
    alias(libs.plugins.safedm.android.library)
    alias(libs.plugins.safedm.android.hilt)
}

dependencies {
    implementation(projects.core.model)
    implementation(projects.core.common)
    testImplementation(libs.junit)
}
