plugins {
    id("com.android.application")
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.compose)
}
android {
    namespace = "dev.phonedefender.app"
    compileSdk = 36
    defaultConfig {
        applicationId = "dev.phonedefender.app"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "0.1-simulation"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    buildFeatures { compose = true }
    testBuildType = providers.gradleProperty("phoneTestBuildType").getOrElse("debug")
    buildTypes {
        create("performance") {
            initWith(getByName("release"))
            // Local phone validation only: use the existing debug certificate to preserve demo data.
            signingConfig = signingConfigs.getByName("debug")
            isDebuggable = false
            // Keep the shared runtime API intact for the existing Compose instrumentation suite.
            // Evaluate R8 with an external test harness before enabling it for this variant.
            isMinifyEnabled = false
            isShrinkResources = false
            versionNameSuffix = "-performance"
            matchingFallbacks += listOf("release")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }
dependencies {
    implementation(project(":core"))
    implementation(project(":cloud"))
    implementation(project(":simulation"))
    implementation(project(":storage"))
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.material)
    implementation(libs.activity.compose)
    implementation(libs.coroutines)
    // MIT; CDC serial adapter for the ESP32 native USB port. See ADR-14.
    implementation(libs.usb.serial)
    // Explicitly pin the already transitive compat receiver API for USB permissions.
    implementation(libs.androidx.core)
    implementation(libs.serialization)
    implementation(libs.lifecycle.viewmodel)
    implementation(libs.lifecycle.compose)
    androidTestImplementation(platform(libs.compose.bom))
    androidTestImplementation(libs.compose.test)
    androidTestImplementation(libs.android.test.runner)
    androidTestImplementation(libs.android.test.junit)
}
