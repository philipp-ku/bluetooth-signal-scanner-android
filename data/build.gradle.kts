import java.net.URI
import java.time.LocalDate

// Android adapters for the ports of the domain layer (Bluetooth, assets, SharedPreferences).
plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "de.btsignal.meter.data"
    compileSdk = 35

    defaultConfig {
        minSdk = 23
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(project(":domain"))
    testImplementation(libs.junit)
}

/**
 * Downloads the official Bluetooth SIG "Assigned Numbers"
 * (https://bitbucket.org/bluetooth-SIG/public) and converts them into
 * compact tables in src/main/assets/sig/ for offline name resolution.
 *
 * Usage: ./gradlew :data:updateSigDatabase
 */
tasks.register("updateSigDatabase") {
    group = "bluetooth"
    description = "Updates the Bluetooth SIG database (companies, UUIDs, appearance values)"
    val outDir = layout.projectDirectory.dir("src/main/assets/sig").asFile
    doLast {
        val base = "https://bitbucket.org/bluetooth-SIG/public/raw/main/assigned_numbers"

        /** Downloads a YAML file below [base]. */
        fun fetch(path: String): String = URI("$base/$path").toURL().readText()

        /** Removes YAML single or double quotes; tabs are replaced because they separate TSV columns. */
        fun unquote(raw: String): String {
            val t = raw.trim()
            return when {
                t.length >= 2 && t.startsWith("'") && t.endsWith("'") -> t.substring(1, t.length - 1).replace("''", "'")
                t.length >= 2 && t.startsWith("\"") && t.endsWith("\"") -> t.substring(1, t.length - 1).replace("\\\"", "\"")
                else -> t
            }.replace('\t', ' ')
        }

        /** Extracts flat `- key: 0x…` / `name: …` list entries. */
        fun pairs(text: String, key: String): List<Pair<Int, String>> =
            Regex("""-\s*$key:\s*0x([0-9A-Fa-f]+)\s*\r?\n\s*name:\s*(.+)""").findAll(text)
                .map { it.groupValues[1].toInt(16) to unquote(it.groupValues[2]) }.toList()

        // Appearance values: 16-bit value = category (10 bits) << 6 | subcategory (6 bits)
        fun appearances(text: String): List<Pair<Int, String>> {
            val out = ArrayList<Pair<Int, String>>()
            var category = -1
            var pendingSub = -1
            var inCategoryName = false
            for (line in text.lines()) {
                val l = line.trim()
                Regex("""^-\s*category:\s*0x([0-9A-Fa-f]+)""").find(l)?.let {
                    category = it.groupValues[1].toInt(16)
                    inCategoryName = true
                    pendingSub = -1
                }
                Regex("""^-\s*value:\s*0x([0-9A-Fa-f]+)""").find(l)?.let { pendingSub = it.groupValues[1].toInt(16) }
                Regex("""^name:\s*(.+)""").find(l)?.let {
                    val name = unquote(it.groupValues[1])
                    if (pendingSub >= 0) {
                        out += ((category shl 6) or pendingSub) to name
                        pendingSub = -1
                    } else if (inCategoryName && category >= 0) {
                        out += (category shl 6) to name
                        inCategoryName = false
                    }
                }
            }
            return out
        }

        outDir.mkdirs()
        /** Writes the rows sorted and deduplicated as "HEX-KEY<TAB>name" lines. */
        fun write(file: String, rows: List<Pair<Int, String>>, digits: Int) {
            val text = rows.distinctBy { it.first }.sortedBy { it.first }
                .joinToString("\n") { "%0${digits}X\t%s".format(it.first, it.second) }
            File(outDir, file).writeText(text + "\n")
            println("$file: ${rows.size} entries")
        }
        write("companies.tsv", pairs(fetch("company_identifiers/company_identifiers.yaml"), "value"), 4)
        write("member_uuids.tsv", pairs(fetch("uuids/member_uuids.yaml"), "uuid"), 4)
        write("service_uuids.tsv", pairs(fetch("uuids/service_uuids.yaml"), "uuid"), 4)
        write("appearance.tsv", appearances(fetch("core/appearance_values.yaml")), 4)
        File(outDir, "SOURCE.txt").writeText(
            "Source: Bluetooth SIG Assigned Numbers\n$base\nRetrieved: ${LocalDate.now()}\n" +
                "Copyright Bluetooth SIG, Inc. The Bluetooth word mark and logos are owned by Bluetooth SIG, Inc.\n",
        )
    }
}
