// Architecture tests: verify the Clean Architecture rules on the source code of all modules.
plugins {
    alias(libs.plugins.kotlin.jvm)
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    testImplementation(libs.konsist)
    testImplementation(libs.junit)
}

tasks.test {
    // Konsist reads the sources of every module; rerun whenever any of them changes.
    inputs.files(rootProject.fileTree(rootDir) { include("*/src/**/*.kt") })
}
