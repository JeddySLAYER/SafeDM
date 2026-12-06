plugins {
    alias(libs.plugins.safedm.jvm.library)
    alias(libs.plugins.kotlin.serialization)
}

dependencies {
    implementation(projects.engine.api)
    implementation(projects.core.model)
    testImplementation(libs.kotlinx.serialization.json)
}
