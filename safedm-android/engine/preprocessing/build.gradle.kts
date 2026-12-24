plugins {
    alias(libs.plugins.safedm.jvm.library)
}

dependencies {
    implementation(projects.engine.api)
    implementation(projects.core.model)
    testImplementation(libs.kotlinx.serialization.json)
}
