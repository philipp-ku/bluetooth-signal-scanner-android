package de.btsignal.meter.architecture

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.ext.list.withNameEndingWith
import com.lemonappdev.konsist.api.verify.assertTrue
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Enforces the dependency rule of the Clean Architecture on the production code:
 * dependencies only point inwards, towards the domain.
 */
class LayerDependencyTest {

    private val production = Konsist.scopeFromProduction()

    /**
     * Allowed dependencies per layer (top-level package below [ROOT_PACKAGE]); each layer may also use itself.
     * Implemented on imports, so that unused imports are reported as well.
     */
    private val allowedDependencies = mapOf(
        "domain" to setOf(),
        "data" to setOf("domain"),
        "presentation" to setOf("domain"),
        "ui" to setOf("presentation", "domain"),
        "di" to setOf("domain", "data", "presentation"),
    )

    @Test
    fun `layers only depend inwards`() {
        val files = production.files.filter { layerOf(it.packagee?.name) != null }
        assertTrue("no production files found", files.isNotEmpty())
        files.assertTrue { file ->
            val layer = layerOf(file.packagee?.name)!!
            val allowed = allowedDependencies.getValue(layer) + layer
            file.imports.mapNotNull { layerOf(it.name) }.all { it in allowed }
        }
    }

    @Test
    fun `domain is pure Kotlin without Android`() {
        Konsist.scopeFromModule("domain").files.assertTrue { file ->
            file.imports.none { it.name.startsWith("android.") || it.name.startsWith("androidx.") }
        }
    }

    @Test
    fun `presentation does not touch the Bluetooth APIs or views`() {
        Konsist.scopeFromPackage("de.btsignal.meter.presentation..", moduleName = "app").files.assertTrue { file ->
            file.imports.none { it.name.startsWith("android.bluetooth.") || it.name.startsWith("android.view.") }
        }
    }

    @Test
    fun `only the composition root and the application know the data layer`() {
        production.files
            .filter { it.moduleName == "app" }
            .filterNot { it.packagee?.name == "de.btsignal.meter.di" }
            .assertTrue { file -> file.imports.none { it.name.startsWith("de.btsignal.meter.data.") } }
    }

    @Test
    fun `ports are interfaces`() {
        val portPackage = "de.btsignal.meter.domain.port.."
        Konsist.scopeFromPackage(portPackage).classes().assertTrue { false }
        Konsist.scopeFromPackage(portPackage).objects().assertTrue { false }
        Konsist.scopeFromPackage(portPackage).interfaces().withNameEndingWith("Impl").assertTrue { false }
    }

    /** @return the layer a package or import belongs to, or `null` for the root package (e.g. `R`) and libraries. */
    private fun layerOf(name: String?): String? =
        name?.removePrefix("$ROOT_PACKAGE.")
            ?.takeIf { it != name }
            ?.substringBefore('.')
            ?.takeIf { it in allowedDependencies }

    private companion object {
        const val ROOT_PACKAGE = "de.btsignal.meter"
    }
}
