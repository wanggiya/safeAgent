pluginManagement {
    repositories { google(); mavenCentral(); gradlePluginPortal() }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories { mavenCentral(); google() }
}
rootProject.name = "phone-defender"
include(":core", ":simulation")
// JVM tests must not configure AGP or require an Android SDK.
if (providers.gradleProperty("withAndroid").orNull == "true") include(":app", ":storage")
