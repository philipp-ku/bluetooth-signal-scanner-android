// Darstellungsschicht und Composition Root (verdrahtet domain und data).
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

val robolectricRuntime: Configuration by configurations.creating { isTransitive = false }

android {
    namespace = "de.btsignal.meter"
    compileSdk = 35

    defaultConfig {
        applicationId = "de.btsignal.meter"
        minSdk = 23
        targetSdk = 35
        versionCode = 2
        versionName = "2.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            // Für einfaches Sideloading mit dem Debug-Schlüssel signieren
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    testOptions {
        unitTests.isIncludeAndroidResources = true
        unitTests.all {
            it.systemProperty("robolectric.graphicsMode", "NATIVE")
            // Android-Laufzeit für Robolectric über Gradle laden (statt Download zur Testzeit)
            it.systemProperty("robolectric.offline", "true")
            it.systemProperty("robolectric.dependency.dir", robolectricRuntime.singleFile.parentFile.absolutePath)
            it.inputs.files(robolectricRuntime)
            it.systemProperty("shot.dir", layout.buildDirectory.dir("screenshots").get().asFile.absolutePath)
        }
    }
}

dependencies {
    implementation(project(":domain"))
    implementation(project(":data"))
    implementation("androidx.activity:activity-ktx:1.9.3")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-livedata-ktx:2.8.7")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.16")
    robolectricRuntime("org.robolectric:android-all-instrumented:15-robolectric-13954326-i7")
}
