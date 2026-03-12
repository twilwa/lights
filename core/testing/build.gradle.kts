// ABOUTME: Configures shared testing helpers for HouseLights unit and instrumentation tests.
// ABOUTME: Exposes dispatcher rules and reusable test dependencies without shipping them in production code.
plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
}

android {
    namespace = "com.yikes.houselights.core.testing"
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
    implementation(libs.junit4)
    implementation(libs.truth)
    implementation(libs.kotlinx.coroutines.test)
    implementation(libs.turbine)
}
