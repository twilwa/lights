// ABOUTME: Configures the fake smart-home provider module used for demo mode, previews, and tests.
// ABOUTME: Ships the reactive fake provider implementation and its Hilt bindings.
plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt.android)
}

android {
    namespace = "com.yikes.houselights.integration.provider.fake"
    compileSdk = 35

    defaultConfig {
        minSdk = 29
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    implementation(project(":core:model"))
    implementation(project(":integration:provider-api"))

    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.dagger.hilt.android)

    ksp(libs.dagger.hilt.compiler)

    testImplementation(project(":core:testing"))
    testImplementation(libs.junit4)
    testImplementation(libs.truth)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.turbine)
}
