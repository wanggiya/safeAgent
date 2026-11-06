buildscript {
    // Kotlin's shared classloader must also see AGP when Android is requested.
    // Conditional loading keeps JVM-only builds independent of AGP and the SDK.
    if (project.findProperty("withAndroid") == "true") {
        repositories { google(); mavenCentral() }
        dependencies { classpath("com.android.tools.build:gradle:8.13.0") }
    }
}

plugins {
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.kapt) apply false
    alias(libs.plugins.compose) apply false
}
