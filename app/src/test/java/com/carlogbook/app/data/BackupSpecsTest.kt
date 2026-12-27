package com.carlogbook.app.data

import android.app.Application
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

/** The backup file keeps each car's specs, and older files without them still load. Robolectric supplies org.json. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class BackupSpecsTest {

    private val specs = CarSpecs(
        fuel = Fuel.LPG, hybrid = Hybrid.NONE, turbo = false, timingDrive = TimingDrive.BELT,
        gearbox = Gearbox.MANUAL, drivetrain = Drivetrain.FWD, rearBrakes = RearBrakes.DRUMS,
        powerSteering = PowerSteering.ELECTRIC, suspension = Suspension.STEEL,
        headlights = Headlights.HALOGEN, spareWheel = true
    )

    @Test
    fun specsSurviveExportAndImport() {
        val car = Car(name = "Panda", make = "Fiat", lastOdometerUpdateDay = 20000, presetId = "fiat/panda-319/1.2")
            .withSpecs(specs)
        val json = BackupCodec.encode(GarageBackup(listOf(CarBackup(car, emptyList()))), LocalDate.of(2026, 12, 27))
        assertEquals("fiat/panda-319/1.2", BackupCodec.decode(json).cars.single().car.presetId)

        val written = JSONObject(json).getJSONArray("cars").getJSONObject(0).getJSONObject("specs")
        assertEquals("LPG", written.getString("fuel"))
        assertEquals(false, written.get("turbo"))
        assertFalse("unknown answers are left out", written.has("adBlue"))

        assertEquals(specs, BackupCodec.decode(json).cars.single().car.specs)
    }

    @Test
    fun fileFromVersion116LoadsWithEmptySpecs() {
        val json = """
            {"app":"CarLogbook","format":6,"exportedAt":"2026-11-01","cars":[{"name":"My BMW","make":"BMW","model":"520d",
             "year":2019,"currentOdometerKm":150000,"lastOdometerUpdate":"2026-11-01","warnBeforeKm":1000,
             "warnBeforeDays":14,"services":[],"mounted":[]}],"placements":[],"knownProducts":[]}
        """.trimIndent()
        val car = BackupCodec.decode(json).cars.single().car
        assertEquals("My BMW", car.name)
        assertEquals(CarSpecs(), car.specs)
    }

    @Test
    fun unknownValuesAreIgnored() {
        val json = """
            {"app":"CarLogbook","format":7,"cars":[{"name":"Odd","lastOdometerUpdate":"2026-11-01",
             "specs":{"fuel":"HYDROGEN","gearbox":"MANUAL","turbo":"maybe","wings":2}}]}
        """.trimIndent()
        assertEquals(CarSpecs(gearbox = Gearbox.MANUAL), BackupCodec.decode(json).cars.single().car.specs)
    }

    @Test
    fun normalizedDropsAnswersThatCannotApply() {
        val ev = CarSpecs(fuel = Fuel.ELECTRIC, hybrid = Hybrid.FULL, turbo = true, timingDrive = TimingDrive.BELT,
            adBlue = true, gearbox = Gearbox.MANUAL, drivetrain = Drivetrain.RWD).normalized()
        assertEquals(CarSpecs(fuel = Fuel.ELECTRIC, drivetrain = Drivetrain.RWD), ev)
        assertEquals(CarSpecs(fuel = Fuel.PETROL), CarSpecs(fuel = Fuel.PETROL, adBlue = true).normalized())
        assertEquals(CarSpecs(fuel = Fuel.DIESEL, adBlue = true), CarSpecs(fuel = Fuel.DIESEL, adBlue = true).normalized())
    }

    @Test
    fun mapRoundTripKeepsEveryAnswer() {
        val all = specs.copy(adBlue = true)
        assertEquals(all, CarSpecs.fromMap(all.toMap()))
        assertEquals(CarSpecs(), CarSpecs.fromMap(emptyMap()))
    }
}
