enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

pluginManagement {
    includeBuild("build-logic")
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "safedm-android"

// Assemblage
include(":app")

// Fondations partagées (docs/ANDROID_MIGRATION_PLAN.md §2)
include(
    ":core:model",
    ":core:common",
    ":core:designsystem",
    ":core:ui",
    ":core:domain",
    ":core:data",
    ":core:database",
    ":core:datastore",
    ":core:network",
    ":core:security",
    ":core:notifications",
    ":core:testing",
)

// Moteur d'analyse local (sans réseau)
include(
    ":engine:api",
    ":engine:preprocessing",
    ":engine:rules",
    ":engine:inference",
    ":engine:url",
    ":engine:scoring",
    ":engine:explain",
)

// Écoute des notifications, mises à jour signées, tâches de fond
include(":monitoring", ":update", ":workers")

// Une feature par domaine fonctionnel
include(
    ":feature:onboarding",
    ":feature:home",
    ":feature:verify",
    ":feature:result",
    ":feature:linkguard",
    ":feature:alerts",
    ":feature:report",
    ":feature:guide",
    ":feature:community",
    ":feature:news",
    ":feature:file",
    ":feature:settings",
)
