plugins { alias(libs.plugins.kotlin.jvm) }
kotlin { jvmToolchain(25) }
dependencies {
    testImplementation(project(":given")); testImplementation(project(":fixed"))
    testImplementation(libs.junit); testRuntimeOnly(libs.launcher)
    testImplementation(libs.coroutines); testImplementation(libs.lincheck)
}
tasks.test { useJUnitPlatform(); exclude("**/RaceProofTest.class") }
tasks.register<Test>("raceProof") {
    testClassesDirs = sourceSets.test.get().output.classesDirs
    classpath = sourceSets.test.get().runtimeClasspath
    useJUnitPlatform(); include("**/RaceProofTest.class")
    systemProperty("kfd.target", providers.gradleProperty("kfd.target").orElse("fixed").get())
    testLogging { showStandardStreams = true }
}
