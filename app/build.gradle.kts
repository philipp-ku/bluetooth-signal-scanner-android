// Presentation layer and composition root (wires domain and data together).
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.licensee)
}

val robolectricRuntime = configurations.create("robolectricRuntime") { isTransitive = false }

android {
    namespace = "de.btsignal.meter"
    compileSdk = 35

    defaultConfig {
        applicationId = "de.btsignal.meter"
        minSdk = 23
        targetSdk = 35
        versionCode = 4
        versionName = "2.2"

        // Supported languages: English (default, values/) and German (values-de/).
        // Keeps the APK free of the translations bundled with libraries for other languages,
        // so Android never shows a half-translated screen. Keep in sync with res/xml/locales_config.xml.
        resourceConfigurations += listOf("en", "de")
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            // Signed with the debug key for easy sideloading
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    testOptions {
        unitTests.isIncludeAndroidResources = true
        unitTests.all {
            it.systemProperty("robolectric.graphicsMode", "NATIVE")
            // Resolve the Android runtime for Robolectric through Gradle (instead of downloading it at test time)
            it.systemProperty("robolectric.offline", "true")
            it.systemProperty("robolectric.dependency.dir", robolectricRuntime.singleFile.parentFile.absolutePath)
            it.inputs.files(robolectricRuntime)
            it.systemProperty("shot.dir", layout.buildDirectory.dir("screenshots").get().asFile.absolutePath)
        }
    }
}

// Fails the build when a runtime dependency has a license that is not compatible with Apache 2.0
// (see docs/adr/0010-dependency-license-check-with-licensee.md) and generates the in-app library list.
licensee {
    // Packs artifacts.json into the APK assets; this also makes assemble run the license check.
    bundleAndroidAsset.set(true)
    allow("Apache-2.0")
    allow("MIT")
    allow("BSD-2-Clause")
    allow("BSD-3-Clause")
    // Never add copyleft or unknown licenses here; justify every exception in the pull request.
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(project(":domain"))
    implementation(project(":data"))
    implementation(libs.androidx.activity.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.androidx.lifecycle.livedata.ktx)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    robolectricRuntime(libs.robolectric.android.all)
}
