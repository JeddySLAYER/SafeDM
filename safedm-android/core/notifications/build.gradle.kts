plugins {
    alias(libs.plugins.safedm.android.library)
    alias(libs.plugins.safedm.android.hilt)
}

dependencies {
    implementation(projects.core.model)
    implementation(projects.core.domain)
    implementation(projects.core.common)
    implementation(libs.androidx.core.ktx)
}
