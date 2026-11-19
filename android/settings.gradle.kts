pluginManagement {
    repositories { google(); mavenCentral(); gradlePluginPortal() }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        mavenCentral(); google()
        maven("https://jitpack.io") { content { includeModule("com.github.mik3y", "usb-serial-for-android") } }
    }
}
rootProject.name = "phone-defender"
include(":core", ":simulation", ":cloud")
// JVM tests must not configure AGP or require an Android SDK.
if (providers.gradleProperty("withAndroid").orNull == "true") include(":app", ":storage")
