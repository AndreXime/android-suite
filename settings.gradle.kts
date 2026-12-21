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

rootProject.name = "android-suite"

include(":core:design :apps:calendar :apps:clock :apps:calculator :apps:notes :apps:pdf :apps:scan :apps:files :apps:tube :apps:player :apps:recorder :apps:gallery")
