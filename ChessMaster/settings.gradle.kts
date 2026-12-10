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
rootProject.name = "ChessMaster"
include(
    ":app",
    ":chess-core",
    ":engine-api",
    ":analysis-api",
    ":academy-api",
    ":puzzles-api",
    ":history-api",
)
