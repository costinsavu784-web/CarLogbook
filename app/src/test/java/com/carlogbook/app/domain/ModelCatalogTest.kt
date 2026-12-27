package com.carlogbook.app.domain

import android.app.Application
import com.carlogbook.app.data.CarSpecs
import com.carlogbook.app.data.Drivetrain
import com.carlogbook.app.data.Fuel
import com.carlogbook.app.data.Gearbox
import com.carlogbook.app.data.Hybrid
import com.carlogbook.app.data.RearBrakes
import com.carlogbook.app.data.Suspension
import com.carlogbook.app.data.TimingDrive
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/** Checks the shipped car_models.json: it parses, ids are unique, and every answer is a real value. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class ModelCatalogTest {

    private val json = File("src/main/assets/car_models.json").readText()
    private val brands = ModelCatalog.parse(json)

    @Test
    fun shippedFileParses() {
        assertTrue(brands.isNotEmpty())
        for (b in brands) {
            assertTrue("${b.id} has no models", b.models.isNotEmpty())
            for (m in b.models) assertTrue("${b.id}/${m.id} has no versions", m.versions.isNotEmpty())
        }
    }

    @Test
    fun idsAreUnique() {
        assertEquals("brand ids", brands.size, brands.map { it.id }.toSet().size)
        for (b in brands) {
            assertEquals("model ids in ${b.id}", b.models.size, b.models.map { it.id }.toSet().size)
            for (m in b.models) {
                assertEquals("version ids in ${b.id}/${m.id}", m.versions.size, m.versions.map { it.id }.toSet().size)
                for (v in m.versions) assertTrue("slash in id ${v.id}", '/' !in v.id && '/' !in m.id)
            }
        }
    }

    @Test
    fun yearsAreSane() {
        for (b in brands) for (m in b.models) {
            assertTrue("${b.id}/${m.id} from ${m.fromYear}", m.fromYear in 1990..2026)
            m.toYear?.let { assertTrue("${b.id}/${m.id} to $it", it in m.fromYear..2026) }
            assertTrue("${b.id}/${m.id} ended before 2000", (m.toYear ?: 2026) >= 2000)
        }
    }

    @Test
    fun everyEngineIsUsedAndEveryVersionHasAFuel() {
        val root = JSONObject(json)
        val engines = root.getJSONObject("engines").keys().asSequence().toSet()
        val used = mutableSetOf<String>()
        val models = root.getJSONArray("brands").let { arr -> (0 until arr.length()).map { arr.getJSONObject(it) } }
            .flatMap { b -> b.getJSONArray("models").let { arr -> (0 until arr.length()).map { arr.getJSONObject(it) } } }
        for (m in models) {
            val versions = m.getJSONArray("versions")
            for (k in 0 until versions.length()) used += versions.getJSONObject(k).getString("engine")
        }
        assertEquals("engines nobody uses", emptySet<String>(), engines - used)
        for (b in brands) for (m in b.models) for (v in m.versions) assertTrue(v.specs.fuel != null)
    }

    @Test
    fun electricVersionsHaveNoEngineAnswers() {
        for (b in brands) for (m in b.models) for (v in m.versions) {
            if (v.specs.fuel != Fuel.ELECTRIC) continue
            assertEquals("${b.id}/${m.id}/${v.id}", v.specs, v.specs.normalized())
        }
    }

    @Test
    fun bmw520dTouringG31() {
        val g31 = brands.single { it.id == "bmw" }.models.single { it.id == "5t-g31" }
        val mhev = g31.versions.single { it.id == "520d-mhev" }.specs
        assertEquals(
            CarSpecs(
                fuel = Fuel.DIESEL, hybrid = Hybrid.MILD, turbo = true, timingDrive = TimingDrive.CHAIN,
                gearbox = Gearbox.AUTOMATIC, rearBrakes = RearBrakes.DISCS,
                powerSteering = com.carlogbook.app.data.PowerSteering.ELECTRIC, suspension = Suspension.AIR_REAR
            ),
            mhev
        )
        // RWD or xDrive: two choices, so the question stays open.
        assertNull(mhev.drivetrain)
        assertEquals(Drivetrain.AWD, g31.versions.single { it.id == "520d-xdrive" }.specs.drivetrain)
        // A version override of a model list: 518d/520d came with either gearbox.
        assertNull(g31.versions.single { it.id == "518d-520d" }.specs.gearbox)
        assertEquals(Hybrid.NONE, g31.versions.single { it.id == "518d-520d" }.specs.hybrid)
    }
}
