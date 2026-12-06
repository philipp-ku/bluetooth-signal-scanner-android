import java.net.URI
import java.time.LocalDate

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
        versionCode = 1
        versionName = "1.0"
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
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.16")
    robolectricRuntime("org.robolectric:android-all-instrumented:15-robolectric-13954326-i7")
}

/**
 * Lädt die offiziellen "Assigned Numbers" der Bluetooth SIG
 * (https://bitbucket.org/bluetooth-SIG/public) und erzeugt daraus
 * kompakte Tabellen in src/main/assets/sig/ für die Offline-Namensauflösung.
 *
 * Aufruf: ./gradlew :app:updateSigDatabase
 */
tasks.register("updateSigDatabase") {
    group = "bluetooth"
    description = "Aktualisiert die Bluetooth-SIG-Datenbank (Hersteller, UUIDs, Gerätekategorien)"
    val outDir = layout.projectDirectory.dir("src/main/assets/sig").asFile
    doLast {
        val base = "https://bitbucket.org/bluetooth-SIG/public/raw/main/assigned_numbers"
        fun fetch(path: String): String = URI("$base/$path").toURL().readText()
        fun unquote(raw: String): String {
            val t = raw.trim()
            return when {
                t.length >= 2 && t.startsWith("'") && t.endsWith("'") -> t.substring(1, t.length - 1).replace("''", "'")
                t.length >= 2 && t.startsWith("\"") && t.endsWith("\"") -> t.substring(1, t.length - 1).replace("\\\"", "\"")
                else -> t
            }.replace('\t', ' ')
        }
        fun pairs(text: String, key: String): List<Pair<Int, String>> =
            Regex("""-\s*$key:\s*0x([0-9A-Fa-f]+)\s*\r?\n\s*name:\s*(.+)""").findAll(text)
                .map { it.groupValues[1].toInt(16) to unquote(it.groupValues[2]) }.toList()

        // Gerätekategorien: 16-Bit-Wert = Kategorie (10 Bit) << 6 | Unterkategorie (6 Bit)
        fun appearances(text: String): List<Pair<Int, String>> {
            val out = ArrayList<Pair<Int, String>>()
            var category = -1
            var pendingSub = -1
            var inCategoryName = false
            for (line in text.lines()) {
                val l = line.trim()
                Regex("""^-\s*category:\s*0x([0-9A-Fa-f]+)""").find(l)?.let {
                    category = it.groupValues[1].toInt(16); inCategoryName = true; pendingSub = -1
                }
                Regex("""^-\s*value:\s*0x([0-9A-Fa-f]+)""").find(l)?.let { pendingSub = it.groupValues[1].toInt(16) }
                Regex("""^name:\s*(.+)""").find(l)?.let {
                    val name = unquote(it.groupValues[1])
                    if (pendingSub >= 0) {
                        out += ((category shl 6) or pendingSub) to name; pendingSub = -1
                    } else if (inCategoryName && category >= 0) {
                        out += (category shl 6) to name; inCategoryName = false
                    }
                }
            }
            return out
        }

        outDir.mkdirs()
        fun write(file: String, rows: List<Pair<Int, String>>, digits: Int) {
            val text = rows.distinctBy { it.first }.sortedBy { it.first }
                .joinToString("\n") { "%0${digits}X\t%s".format(it.first, it.second) }
            File(outDir, file).writeText(text + "\n")
            println("$file: ${rows.size} Einträge")
        }
        write("companies.tsv", pairs(fetch("company_identifiers/company_identifiers.yaml"), "value"), 4)
        write("member_uuids.tsv", pairs(fetch("uuids/member_uuids.yaml"), "uuid"), 4)
        write("service_uuids.tsv", pairs(fetch("uuids/service_uuids.yaml"), "uuid"), 4)
        write("appearance.tsv", appearances(fetch("core/appearance_values.yaml")), 4)
        File(outDir, "SOURCE.txt").writeText(
            "Quelle: Bluetooth SIG Assigned Numbers\n$base\nStand: ${LocalDate.now()}\n" +
                "Copyright Bluetooth SIG, Inc. Die Bluetooth-Wortmarke und -Logos gehören der Bluetooth SIG, Inc.\n"
        )
    }
}
