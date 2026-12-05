plugins {
    alias(libs.plugins.safedm.android.library)
}

dependencies {
    implementation(projects.engine.api)
    implementation(projects.core.model)
}
