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
        // QUAN TRỌNG: Dòng này để tải thư viện PhotoView
        maven { url = uri("https://jitpack.io") }
    }
}

rootProject.name = "RiceDiseaseApp2"
include(":app")