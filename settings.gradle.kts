pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    // The Kotlin/Wasm plugin adds its own download places (Node, Yarn, Binaryen) to the projects.
    repositoriesMode.set(RepositoriesMode.PREFER_PROJECT)
    repositories {
        google()
        mavenCentral()
    }
}
rootProject.name = "Spellcast"
include(":app")
include(":shared")
include(":webshim")
include(":web")
include(":webaudio")
