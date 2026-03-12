// ABOUTME: Configures plugin and dependency resolution for the Android smart-home lights project.
// ABOUTME: Declares the root project name and includes the app, core, and provider modules.
pluginManagement {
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

rootProject.name = "lights"

include(":app")
include(":core:model")
include(":core:data")
include(":core:designsystem")
include(":core:testing")
include(":integration:provider-api")
include(":integration:provider-fake")
include(":integration:provider-googlehome")
