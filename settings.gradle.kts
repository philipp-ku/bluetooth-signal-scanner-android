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
rootProject.name = "BtSignalMeter"

// Clean Architecture: app (presentation) → data (Android adapters) → domain (business logic)
include(":domain", ":data", ":app")
