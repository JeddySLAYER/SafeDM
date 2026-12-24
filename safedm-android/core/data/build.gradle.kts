plugins {
    alias(libs.plugins.safedm.android.library)
    alias(libs.plugins.safedm.android.hilt)
    alias(libs.plugins.kotlin.serialization)
}

dependencies {
    implementation(projects.core.domain)
    implementation(projects.core.model)
    implementation(projects.core.common)
    implementation(projects.core.database)
    implementation(projects.core.datastore)
    implementation(projects.core.network)
    implementation(projects.core.security)
    implementation(projects.engine.api)
    implementation(projects.engine.preprocessing)
    implementation(projects.engine.rules)
    implementation(projects.engine.url)
    implementation(projects.engine.inference)
    implementation(libs.litert)
    implementation(projects.engine.scoring)
    implementation(projects.engine.explain)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)
    testImplementation(libs.okhttp.mockwebserver)
}
