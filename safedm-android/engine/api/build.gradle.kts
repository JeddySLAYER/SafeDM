plugins {
    alias(libs.plugins.safedm.jvm.library)
}

dependencies {
    api(projects.core.model)
}
