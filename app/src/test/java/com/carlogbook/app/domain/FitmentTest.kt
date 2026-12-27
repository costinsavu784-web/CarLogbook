package com.carlogbook.app.domain

import com.carlogbook.app.data.CarSpecs
import com.carlogbook.app.data.Drivetrain
import com.carlogbook.app.data.Fuel
import com.carlogbook.app.data.Gearbox
import com.carlogbook.app.data.Headlights
import com.carlogbook.app.data.Hybrid
import com.carlogbook.app.data.PowerSteering
import com.carlogbook.app.data.RearBrakes
import com.carlogbook.app.data.Suspension
import com.carlogbook.app.data.TimingDrive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FitmentTest {

    private val everything = Catalog.categories.flatMap { it.components }.map { it.name }.toSet()

    /** Parts that only appear when an answer says the car has them. */
    private val onlyWhenSet = setOf(
        "LPG filters", "LPG tank", "CNG filter", "CNG tanks", "Traction battery",
        "Brake shoes (rear)", "Brake drums (rear)", "Air springs", "Air suspension compressor"
    )

    private fun listed(specs: CarSpecs): Set<String> =
        Catalog.categories.flatMap { it.components }.filter { it.fits(specs) }.map { it.name }.toSet()

    private fun assertListed(specs: CarSpecs, vararg names: String) {
        val parts = listed(specs)
        for (n in names) assertTrue("$n should be listed for $specs", n in parts)
    }

    private fun assertNotListed(specs: CarSpecs, vararg names: String) {
        val parts = listed(specs)
        for (n in names) assertFalse("$n should not be listed for $specs", n in parts)
    }

    @Test
    fun noAnswersListWhatTheAppListedBefore() {
        assertEquals(everything - onlyWhenSet, listed(CarSpecs()))
        assertTrue(Catalog.removedBy(CarSpecs()).isEmpty())
        assertTrue(Catalog.addedBy(CarSpecs()).isEmpty())
    }

    @Test
    fun everyComponentNameInTheRulesExists() {
        assertTrue(everything.containsAll(onlyWhenSet))
    }

    @Test
    fun dieselHasGlowPlugsAndNoSparkPlugs() {
        val diesel = CarSpecs(fuel = Fuel.DIESEL)
        assertListed(diesel, "Glow plugs", "Diesel particulate filter", "AdBlue", "Engine oil", "Fuel filter", "Injectors")
        assertNotListed(diesel, "Spark plugs", "LPG filters", "CNG filter", "Traction battery")
        assertEquals(listOf("Spark plugs"), Catalog.removedBy(diesel).map { it.name })
    }

    @Test
    fun dieselWithoutAdBlue() {
        assertNotListed(CarSpecs(fuel = Fuel.DIESEL, adBlue = false), "AdBlue")
        assertListed(CarSpecs(fuel = Fuel.DIESEL, adBlue = true), "AdBlue")
    }

    @Test
    fun petrolHasSparkPlugsAndNoDieselParts() {
        val petrol = CarSpecs(fuel = Fuel.PETROL)
        assertListed(petrol, "Spark plugs", "Catalytic converter", "Lambda sensor")
        assertNotListed(petrol, "Glow plugs", "Diesel particulate filter", "AdBlue", "LPG filters")
    }

    @Test
    fun gasCarsAddTheirFiltersAndTanks() {
        val lpg = CarSpecs(fuel = Fuel.LPG)
        assertListed(lpg, "Spark plugs", "Fuel filter", "LPG filters", "LPG tank")
        assertNotListed(lpg, "Glow plugs", "CNG filter", "CNG tanks")
        assertEquals(listOf("LPG filters", "LPG tank"), Catalog.addedBy(lpg).map { it.name })

        val cng = CarSpecs(fuel = Fuel.CNG)
        assertListed(cng, "Spark plugs", "CNG filter", "CNG tanks")
        assertNotListed(cng, "LPG filters", "LPG tank", "Glow plugs")
    }

    @Test
    fun electricCarHasNoCombustionParts() {
        val ev = CarSpecs(fuel = Fuel.ELECTRIC)
        assertNotListed(
            ev,
            "Engine oil", "Oil filter", "Air filter", "Fuel filter", "Spark plugs", "Glow plugs",
            "Timing belt", "Timing chain", "Auxiliary belt", "Thermostat", "Turbocharger", "Injectors",
            "Clutch", "Dual-mass flywheel", "Differential oil", "Transfer case oil",
            "Alternator", "Starter motor", "Exhaust", "Catalytic converter",
            "Diesel particulate filter", "EGR valve", "Lambda sensor", "AdBlue"
        )
        assertListed(
            ev,
            "Traction battery", "Battery", "Coolant", "Water pump", "Gearbox oil",
            "Brake fluid", "Brake pads (front)", "Cabin filter", "Tyres (front)"
        )
    }

    @Test
    fun fullAndPlugInHybridsHaveATractionBatteryAndNoAlternator() {
        for (h in listOf(Hybrid.FULL, Hybrid.PLUG_IN)) {
            val specs = CarSpecs(fuel = Fuel.PETROL, hybrid = h)
            assertListed(specs, "Traction battery", "Spark plugs", "Engine oil")
            assertNotListed(specs, "Alternator")
        }
    }

    @Test
    fun mildHybridKeepsItsAlternatorAndHasNoTractionBattery() {
        val specs = CarSpecs(fuel = Fuel.DIESEL, hybrid = Hybrid.MILD)
        assertListed(specs, "Alternator", "Glow plugs")
        assertNotListed(specs, "Traction battery")
    }

    @Test
    fun gearboxDecidesClutchAndFlywheel() {
        for (g in listOf(Gearbox.MANUAL, Gearbox.AUTOMATED_MANUAL, Gearbox.DUAL_CLUTCH)) {
            assertListed(CarSpecs(gearbox = g), "Clutch", "Dual-mass flywheel", "Gearbox oil")
        }
        for (g in listOf(Gearbox.AUTOMATIC, Gearbox.CVT)) {
            assertNotListed(CarSpecs(gearbox = g), "Clutch", "Dual-mass flywheel")
            assertListed(CarSpecs(gearbox = g), "Gearbox oil")
        }
    }

    @Test
    fun drivenWheelsDecideDifferentialAndTransferCase() {
        assertNotListed(CarSpecs(drivetrain = Drivetrain.FWD), "Differential oil", "Transfer case oil")
        assertListed(CarSpecs(drivetrain = Drivetrain.RWD), "Differential oil")
        assertNotListed(CarSpecs(drivetrain = Drivetrain.RWD), "Transfer case oil")
        assertListed(CarSpecs(drivetrain = Drivetrain.AWD), "Differential oil", "Transfer case oil")
        // Electric all-wheel drive uses a motor per axle, not a transfer case.
        assertNotListed(CarSpecs(fuel = Fuel.ELECTRIC, drivetrain = Drivetrain.AWD), "Transfer case oil")
    }

    @Test
    fun turboAndTimingDrive() {
        assertNotListed(CarSpecs(turbo = false), "Turbocharger")
        assertListed(CarSpecs(turbo = true), "Turbocharger")
        assertListed(CarSpecs(timingDrive = TimingDrive.BELT), "Timing belt")
        assertNotListed(CarSpecs(timingDrive = TimingDrive.BELT), "Timing chain")
        assertListed(CarSpecs(timingDrive = TimingDrive.CHAIN), "Timing chain")
        assertNotListed(CarSpecs(timingDrive = TimingDrive.CHAIN), "Timing belt")
    }

    @Test
    fun rearDrumBrakesHaveShoesInsteadOfPadsAndDiscs() {
        val drums = CarSpecs(rearBrakes = RearBrakes.DRUMS)
        assertListed(drums, "Brake shoes (rear)", "Brake drums (rear)", "Brake pads (front)", "Brake discs (front)")
        assertNotListed(drums, "Brake pads (rear)", "Brake discs (rear)")
        assertNotListed(CarSpecs(rearBrakes = RearBrakes.DISCS), "Brake shoes (rear)", "Brake drums (rear)")
    }

    @Test
    fun steeringSpringsHeadlightsAndSpareWheel() {
        assertNotListed(CarSpecs(powerSteering = PowerSteering.ELECTRIC), "Power steering fluid")
        assertListed(CarSpecs(powerSteering = PowerSteering.HYDRAULIC), "Power steering fluid")

        assertListed(CarSpecs(suspension = Suspension.AIR_REAR), "Springs", "Air springs", "Air suspension compressor")
        assertListed(CarSpecs(suspension = Suspension.AIR_ALL), "Air springs", "Air suspension compressor")
        assertNotListed(CarSpecs(suspension = Suspension.AIR_ALL), "Springs")
        assertNotListed(CarSpecs(suspension = Suspension.STEEL), "Air springs", "Air suspension compressor")

        assertNotListed(CarSpecs(headlights = Headlights.LED), "Headlight bulbs")
        assertListed(CarSpecs(headlights = Headlights.XENON), "Headlight bulbs")

        assertNotListed(CarSpecs(spareWheel = false), "Spare tyre")
        assertListed(CarSpecs(spareWheel = true), "Spare tyre")
    }
}
