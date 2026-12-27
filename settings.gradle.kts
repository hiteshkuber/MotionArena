pluginManagement { repositories { google(); mavenCentral(); gradlePluginPortal() } }
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google { content { includeGroupByRegex("com\\.android.*|androidx.*|com\\.google\\.(android.*|testing.*|firebase.*|mlkit.*)") } }
        mavenCentral()
    }
}
rootProject.name = "MotionArena"
include(":phoneApp", ":watchApp")
