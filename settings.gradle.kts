// Build Gradle del monorepo para los módulos Kotlin (ver docs/adrs/ADR-004).
// El backend (Python) y el escritorio (Java/Maven) no forman parte de este build.
rootProject.name = "unis-barbers"

pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
        google()
    }
}

dependencyResolutionManagement {
    repositories {
        mavenCentral()
        google()
    }
}

include(":shared:theme")
include(":web")
