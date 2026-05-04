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
        mavenCentral() // <--- THIS FIXES THE "COULD NOT FIND SHERPA" ERROR
        maven { url = uri("https://jitpack.io") }
    }
}

rootProject.name = "MyPersonalAI"
include(":app")