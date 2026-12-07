package de.btsignal.meter.ui

import android.content.Context
import org.json.JSONArray

/**
 * Third-party libraries bundled in the app, read from the `artifacts.json` asset that the Licensee
 * Gradle plugin generates from the runtime classpath. Nothing here is maintained by hand.
 */
object LicenseNotices {

    /** Asset path written by Licensee's `bundleAndroidAsset`. */
    const val ASSET_PATH = "app/cash/licensee/artifacts.json"

    /**
     * One bundled library.
     *
     * @property name display name from the POM (falls back to the artifact id).
     * @property version the bundled version.
     * @property licenses comma-separated license names.
     */
    data class Library(val name: String, val version: String, val licenses: String)

    /**
     * Reads the bundled libraries from the asset.
     *
     * @param context used to open the asset.
     * @return the libraries sorted by name.
     */
    fun readAsset(context: Context): List<Library> = parse(context.assets.open(ASSET_PATH).bufferedReader().use { it.readText() })

    /**
     * Parses a Licensee `artifacts.json`.
     *
     * @param json the file content.
     * @return the libraries sorted by name; license falls back to the license URL.
     */
    fun parse(json: String): List<Library> {
        val array = JSONArray(json)
        return (0 until array.length()).map { array.getJSONObject(it) }.map { artifact ->
            val licenses = artifact.optJSONArray("spdxLicenses")?.let { spdx ->
                (0 until spdx.length()).map { spdx.getJSONObject(it).getString("name") }
            }.orEmpty() + artifact.optJSONArray("unknownLicenses")?.let { unknown ->
                (0 until unknown.length()).map { unknown.getJSONObject(it).optString("name") }
            }.orEmpty()
            Library(
                name = artifact.optString("name").ifBlank { artifact.getString("artifactId") },
                version = artifact.getString("version"),
                licenses = licenses.joinToString(", "),
            )
        }.sortedBy { it.name.lowercase() }
    }
}
