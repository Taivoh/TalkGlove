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

rootProject.name = "TalkGloveDemoV2"

// Pure Kotlin/JVM: TG1 frame model, parser, link diagnostics, simulator.
include(":tg1")
// Pure Kotlin/JVM: calibration and sign recognition.
include(":classifier")
// Android app: data sources + Jetpack Compose UI.
include(":app")
