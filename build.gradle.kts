buildscript {
    repositories {
        google { content { includeGroupByRegex("com\\.android.*|androidx.*|com\\.google\\.(android.*|testing.*|firebase.*|mlkit.*)") } }
        mavenCentral()
    }
    dependencies {
        classpath("com.android.tools.build:gradle:8.9.2")
        classpath("org.jetbrains.kotlin:kotlin-gradle-plugin:2.1.20")
        classpath("org.jetbrains.kotlin:compose-compiler-gradle-plugin:2.1.20")
    }
}

if (gradle.startParameter.taskNames.any { it.removePrefix(":").equals("installDebug", true) }) {
    throw GradleException("Use Install-Boxing.ps1 with separate phone and watch serials. A combined install can replace the phone app with the Wear app.")
}
