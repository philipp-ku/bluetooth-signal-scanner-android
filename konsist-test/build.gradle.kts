// Architecture tests: verify the Clean Architecture rules on the source code of all modules.
plugins {
    id("org.jetbrains.kotlin.jvm")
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
    testImplementation("com.lemonappdev:konsist:0.17.3")
    testImplementation("junit:junit:4.13.2")
}

tasks.test {
    // Konsist reads the sources of every module; rerun whenever any of them changes.
    inputs.files(rootProject.fileTree(rootDir) { include("*/src/**/*.kt") })
}
