plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
}
kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }
java { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
dependencies {
    implementation(libs.coroutines)
    implementation(libs.serialization)
    testImplementation(libs.junit)
    testImplementation(libs.coroutines.test)
    testRuntimeOnly(libs.junit.launcher)
}
tasks.test {
    useJUnitPlatform()
    val fixtures = rootProject.file("../protocol/fixtures")
    val decoderCases = rootProject.file("../protocol/decoder-cases.json")
    val ruleCases = rootProject.file("../protocol/radio-rule-cases.json")
    inputs.dir(fixtures)
    inputs.file(decoderCases)
    inputs.file(ruleCases)
    systemProperty("radioFixturesDir", fixtures.absolutePath)
    systemProperty("radioDecoderCases", decoderCases.absolutePath)
    systemProperty("radioRuleCases", ruleCases.absolutePath)
}
