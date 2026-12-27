package com.carlogbook.app.domain

import android.content.Context
import com.carlogbook.app.data.CarSpecs
import com.carlogbook.app.data.Drivetrain
import com.carlogbook.app.data.Fuel
import com.carlogbook.app.data.Gearbox
import com.carlogbook.app.data.Hybrid
import com.carlogbook.app.data.PowerSteering
import com.carlogbook.app.data.RearBrakes
import com.carlogbook.app.data.Suspension
import com.carlogbook.app.data.TimingDrive
import org.json.JSONArray
import org.json.JSONObject

/** One engine version of a model, with the spec answers it decides already worked out. */
data class ModelVersion(
    val id: String,
    /** Short name as badged, for example "520d" or "1.2 FIRE". */
    val name: String,
    /** Power as text, for example "190 hp" or "60–69 hp". Empty when not given. */
    val power: String,
    /** The engine as described in the engine table, for example "2.0 diesel (B47)". */
    val engine: String,
    val specs: CarSpecs
) {
    val label: String get() = if (power.isEmpty()) name else "$name · $power"
}

/** One model generation, for example "5 Series Touring (G31), 2017–2023". */
data class CarModel(
    val id: String,
    val name: String,
    /** Generation code such as "G31" or "Mk7". Empty when the model has none. */
    val generation: String,
    val fromYear: Int,
    /** Null while still in production. */
    val toYear: Int?,
    val versions: List<ModelVersion>
) {
    val years: String get() = if (toYear == null) "$fromYear–" else "$fromYear–$toYear"
    val label: String get() = if (generation.isEmpty()) name else "$name ($generation)"
}

data class Brand(val id: String, val name: String, val models: List<CarModel>)

/** A picked brand, model and version. [id] is what a car stores to remember where its specs came from. */
data class Preset(val brand: Brand, val model: CarModel, val version: ModelVersion) {
    val id: String get() = presetId(brand.id, model.id, version.id)
}

fun presetId(brandId: String, modelId: String, versionId: String) = "$brandId/$modelId/$versionId"

/**
 * The preloaded car models shipped in `assets/car_models.json`. The file is written by hand:
 * an answer is in it only when it is certain for that engine version, so the rest stays a
 * question for the user. Its `_format` field describes the layout.
 */
object ModelCatalog {

    private const val ASSET = "car_models.json"

    @Volatile
    private var cached: List<Brand>? = null

    /** All brands, alphabetical. Parsed once, on first use. */
    fun brands(context: Context): List<Brand> =
        cached ?: synchronized(this) {
            cached ?: parse(context.assets.open(ASSET).bufferedReader().use { it.readText() }).also { cached = it }
        }

    fun find(context: Context, presetId: String?): Preset? {
        if (presetId.isNullOrBlank()) return null
        val (b, m, v) = presetId.split("/").takeIf { it.size == 3 } ?: return null
        val brand = brands(context).firstOrNull { it.id == b } ?: return null
        val model = brand.models.firstOrNull { it.id == m } ?: return null
        val version = model.versions.firstOrNull { it.id == v } ?: return null
        return Preset(brand, model, version)
    }

    /** Parses the catalogue. Throws on a broken file: the unit test reads the shipped one. */
    fun parse(json: String): List<Brand> {
        val root = JSONObject(json)
        val engines = root.getJSONObject("engines")
        val brands = root.getJSONArray("brands")
        return List(brands.length()) { i ->
            val b = brands.getJSONObject(i)
            val models = b.getJSONArray("models")
            Brand(
                id = b.getString("id"),
                name = b.getString("name"),
                models = List(models.length()) { j -> parseModel(models.getJSONObject(j), engines) }
                    .sortedWith(compareBy<CarModel>({ it.name.lowercase() }, { it.fromYear }))
            )
        }.sortedBy { it.name.lowercase() }
    }

    private fun parseModel(m: JSONObject, engines: JSONObject): CarModel {
        val versions = m.getJSONArray("versions")
        return CarModel(
            id = m.getString("id"),
            name = m.getString("name"),
            generation = m.optString("gen"),
            fromYear = m.getInt("from"),
            toYear = if (m.has("to") && !m.isNull("to")) m.getInt("to") else null,
            versions = List(versions.length()) { k ->
                val v = versions.getJSONObject(k)
                val engineId = v.getString("engine")
                val engine = engines.optJSONObject(engineId) ?: error("Unknown engine \"$engineId\" in ${m.getString("id")}")
                ModelVersion(
                    id = v.getString("id"),
                    name = v.getString("name"),
                    power = v.optString("power"),
                    engine = engine.optString("label"),
                    specs = resolve(engine, m, v)
                )
            }
        )
    }

    /**
     * Works out the answers for one version. The engine gives fuel, hybrid, turbo, timing drive
     * and AdBlue; the model gives the defaults for the rest; the version can override any of
     * them, and an explicit null in the version clears a model default.
     */
    private fun resolve(engine: JSONObject, model: JSONObject, version: JSONObject): CarSpecs {
        fun layered(key: String): Any? = when {
            version.has(key) -> version.opt(key).takeUnless { it == JSONObject.NULL }
            model.has(key) -> model.opt(key).takeUnless { it == JSONObject.NULL }
            else -> null
        }
        fun fromEngine(key: String): Any? = when {
            version.has(key) -> version.opt(key).takeUnless { it == JSONObject.NULL }
            engine.has(key) -> engine.opt(key).takeUnless { it == JSONObject.NULL }
            else -> null
        }

        val fuel = enumValue<Fuel>(fromEngine("fuel")) ?: error("No fuel for engine ${engine.optString("label")}")
        val electric = fuel == Fuel.ELECTRIC
        return CarSpecs(
            fuel = fuel,
            // A plain combustion engine has no hybrid system; hybrids are marked in the engine table.
            hybrid = if (electric) null else enumValue<Hybrid>(fromEngine("hybrid")) ?: Hybrid.NONE,
            turbo = if (electric) null else fromEngine("turbo") as? Boolean,
            timingDrive = if (electric) null else enumValue<TimingDrive>(fromEngine("timing")),
            adBlue = if (fuel == Fuel.DIESEL) fromEngine("adBlue") as? Boolean else null,
            gearbox = if (electric) null else single<Gearbox>(layered("gearbox")),
            drivetrain = single<Drivetrain>(layered("drive")),
            rearBrakes = enumValue<RearBrakes>(layered("rearBrakes")),
            powerSteering = enumValue<PowerSteering>(layered("steering")),
            suspension = enumValue<Suspension>(layered("suspension"))
        )
    }

    /** The value of a one-entry list. Several entries mean "depends on the car", so no answer. */
    private inline fun <reified E : Enum<E>> single(value: Any?): E? {
        val list = value as? JSONArray ?: return enumValue<E>(value)
        val entries = List(list.length()) { enumValue<E>(list.opt(it)) } // validates every entry
        return entries.singleOrNull()
    }

    /** Fails on a misspelt name instead of silently dropping the answer. */
    private inline fun <reified E : Enum<E>> enumValue(value: Any?): E? {
        val name = value as? String ?: return null
        return enumValues<E>().firstOrNull { it.name == name }
            ?: error("\"$name\" is not a ${E::class.java.simpleName}")
    }
}
