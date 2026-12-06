package de.btsignal.meter.architecture

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.verify.assertTrue
import org.junit.Test

/** Enforces project conventions that keep the code consistent, whoever writes it. */
class ConventionTest {

    @Test
    fun `use cases expose exactly one public operator invoke`() {
        Konsist.scopeFromPackage("de.btsignal.meter.domain.usecase..").classes().assertTrue { useCase ->
            val publicFunctions = useCase.functions().filter { it.hasPublicOrDefaultModifier }
            publicFunctions.size == 1 && publicFunctions.single().let { it.name == "invoke" && it.hasOperatorModifier }
        }
    }

    @Test
    fun `use cases do not carry a UseCase suffix`() {
        Konsist.scopeFromPackage("de.btsignal.meter.domain.usecase..").classes().assertTrue {
            !it.name.endsWith("UseCase")
        }
    }

    @Test
    fun `view models live in the presentation layer`() {
        Konsist.scopeFromProduction().classes()
            .filter { it.name.endsWith("ViewModel") }
            .assertTrue { it.resideInPackage("de.btsignal.meter.presentation..") }
    }

    @Test
    fun `public production declarations are documented`() {
        Konsist.scopeFromProduction().classesAndInterfacesAndObjects()
            .filter { it.isTopLevel && it.hasPublicOrDefaultModifier }
            .assertTrue { it.hasKDoc }
    }

    @Test
    fun `test classes end with Test`() {
        Konsist.scopeFromTest().classes()
            .filter { cls -> cls.functions().any { fn -> fn.hasAnnotationWithName("Test") } }
            .assertTrue { it.name.endsWith("Test") }
    }
}
