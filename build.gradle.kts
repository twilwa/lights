// ABOUTME: Defines root-level Gradle plugins shared by the Android smart-home lights modules.
// ABOUTME: Exposes a clean task surface for project-wide cleanup and module configuration.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.hilt.android) apply false
}

tasks.register<Delete>("clean") {
    delete(layout.buildDirectory)
}
