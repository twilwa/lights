// ABOUTME: Configures the isolated Google Home provider module for HouseLights.
// ABOUTME: Keeps real-provider seams and degraded fallback behavior out of the app and demo modules.
plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt.android)
}

android {
    namespace = "com.yikes.houselights.integration.provider.googlehome"
    compileSdk = 35

    defaultConfig {
        minSdk = 29
        buildConfigField(
            type = "String",
            name = "GOOGLE_HOME_SETUP_MESSAGE",
            value = "\"Google Home SDK artifacts and credentials are not configured in this workspace.\"",
        )
    }

    buildFeatures {
        buildConfig = true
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
}
