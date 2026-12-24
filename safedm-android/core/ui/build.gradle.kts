plugins {
    alias(libs.plugins.safedm.android.library)
    alias(libs.plugins.safedm.android.compose)
}

dependencies {
    api(projects.core.designsystem)
    api(projects.core.domain)
    implementation(projects.core.model)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
}
