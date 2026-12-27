package com.carlogbook.app.domain

import com.carlogbook.app.data.CarSpecs
import com.carlogbook.app.data.ComponentPlacement
import com.carlogbook.app.data.Fuel
import com.carlogbook.app.data.Service
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** How the car's specs shape the overview built by [Catalog.status]. */
class CatalogStatusTest {

    private fun service(job: String, id: Long) =
        Service(id = id, carId = 1, jobName = job, dateEpochDay = 20000L + id, odometerKm = 100_000 + id.toInt())

    private fun names(cats: List<CategoryStatus>) = cats.flatMap { c -> c.components.map { it.component.name } }

    @Test
    fun withoutSpecsEverythingIsListed() {
        val cats = Catalog.status(emptyList(), emptyList(), specs = null)
        assertEquals(Catalog.categories.map { it.id }, cats.map { it.category.id })
        assertTrue("LPG filters" in names(cats))
    }

    @Test
    fun specsLeaveOutPartsTheCarDoesNotHave() {
        val names = names(Catalog.status(emptyList(), emptyList(), specs = CarSpecs(fuel = Fuel.DIESEL)))
        assertFalse("Spark plugs" in names)
        assertTrue("Glow plugs" in names)
        assertFalse("onlyWhenSet parts stay out without an answer", "LPG filters" in names)
    }

    @Test
    fun aLoggedPartStaysInItsCategory() {
        val services = listOf(service("Spark plugs", 1), service("Engine oil", 2))
        val cats = Catalog.status(emptyList(), services, specs = CarSpecs(fuel = Fuel.DIESEL))
        val engine = cats.single { it.category.id == "engine" }
        assertTrue(engine.components.any { it.component.name == "Spark plugs" && it.lastService != null })
        assertFalse("nothing falls into Other", cats.any { it.category.id == Catalog.OTHER_ID })
    }

    @Test
    fun emptyCategoriesDisappearAndUserComponentsStay() {
        val placements = listOf(ComponentPlacement("reduction gear oil", "Reduction gear oil", "gearbox", true))
        val cats = Catalog.status(emptyList(), emptyList(), placements, CarSpecs(fuel = Fuel.ELECTRIC))
        assertFalse("an electric car has no exhaust category", cats.any { it.category.id == "exhaust" })
        assertTrue("Reduction gear oil" in names(cats))
        assertTrue("Traction battery" in names(cats))
    }
}
