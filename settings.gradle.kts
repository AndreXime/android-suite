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

include(":core:design")
include(":apps:calendar")
include(":apps:clock")
include(":apps:calculator")
include(":apps:notes")
include(":apps:pdf")
include(":apps:scan")
include(":apps:files")
include(":apps:tube")
include(":apps:player")
include(":apps:recorder")
include(":apps:gallery")
