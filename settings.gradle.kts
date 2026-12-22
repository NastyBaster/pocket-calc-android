// Tells Gradle where to find the Android and Kotlin plugins, and which modules
// belong to this project. "app" is the only module: the phone application.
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

rootProject.name = "Pocket Calculator"
include(":app")
