plugins {
    alias(libs.plugins.kotlin.jvm)
    application
}
kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }
java { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
dependencies {
    implementation(project(":core"))
    implementation(libs.coroutines)
    implementation(libs.serialization)
    testImplementation(libs.junit)
    testImplementation(libs.coroutines.test)
    testRuntimeOnly(libs.junit.launcher)
}
application { mainClass.set("dev.phonedefender.simulation.MainKt") }
tasks.test { useJUnitPlatform() }
