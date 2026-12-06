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

// Clean Architecture: app (Darstellung) → data (Android-Adapter) → domain (Geschäftslogik)
include(":domain", ":data", ":app")
