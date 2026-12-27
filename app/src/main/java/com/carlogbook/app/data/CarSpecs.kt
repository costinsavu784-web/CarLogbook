package com.carlogbook.app.data

/** What the engine runs on. LPG and CNG mean a petrol engine that also runs on gas. */
enum class Fuel { PETROL, DIESEL, LPG, CNG, ELECTRIC }

/** Electric help for a combustion engine. */
enum class Hybrid { NONE, MILD, FULL, PLUG_IN }

enum class TimingDrive { BELT, CHAIN }

/** AUTOMATIC is a torque-converter automatic; AUTOMATED_MANUAL is a robotised manual with a clutch. */
enum class Gearbox { MANUAL, AUTOMATIC, DUAL_CLUTCH, CVT, AUTOMATED_MANUAL }

enum class Drivetrain { FWD, RWD, AWD }

enum class RearBrakes { DISCS, DRUMS }

enum class PowerSteering { ELECTRIC, HYDRAULIC }

/** STEEL = coil or leaf springs; AIR_REAR = air springs on the rear axle only; AIR_ALL = on both axles. */
enum class Suspension { STEEL, AIR_REAR, AIR_ALL }

enum class Headlights { HALOGEN, XENON, LED }

/**
 * The technical facts about a car that decide which parts it has: no spark plugs on a diesel,
 * no transfer case on a front-wheel-drive car. Every answer is optional. Null means
 * "don't know", and a "don't know" never hides a part.
 */
data class CarSpecs(
    val fuel: Fuel? = null,
    val hybrid: Hybrid? = null,
    val turbo: Boolean? = null,
    val timingDrive: TimingDrive? = null,
    val adBlue: Boolean? = null,
    val gearbox: Gearbox? = null,
    val drivetrain: Drivetrain? = null,
    val rearBrakes: RearBrakes? = null,
    val powerSteering: PowerSteering? = null,
    val suspension: Suspension? = null,
    val headlights: Headlights? = null,
    val spareWheel: Boolean? = null
) {
    /** Nothing answered yet. */
    val isEmpty: Boolean get() = this == CarSpecs()

    /**
     * Drops answers that cannot apply, so an electric car does not keep a turbo or a gearbox
     * type from an earlier answer, and only a diesel keeps the AdBlue answer.
     */
    fun normalized(): CarSpecs {
        var s = this
        if (fuel == Fuel.ELECTRIC) s = s.copy(hybrid = null, turbo = null, timingDrive = null, gearbox = null)
        if (fuel != Fuel.DIESEL) s = s.copy(adBlue = null)
        return s
    }

    /** The answers as key to value text, unknowns left out. Read back with [fromMap]. */
    fun toMap(): Map<String, String> = buildMap {
        fuel?.let { put("fuel", it.name) }
        hybrid?.let { put("hybrid", it.name) }
        turbo?.let { put("turbo", it.toString()) }
        timingDrive?.let { put("timingDrive", it.name) }
        adBlue?.let { put("adBlue", it.toString()) }
        gearbox?.let { put("gearbox", it.name) }
        drivetrain?.let { put("drivetrain", it.name) }
        rearBrakes?.let { put("rearBrakes", it.name) }
        powerSteering?.let { put("powerSteering", it.name) }
        suspension?.let { put("suspension", it.name) }
        headlights?.let { put("headlights", it.name) }
        spareWheel?.let { put("spareWheel", it.toString()) }
    }

    companion object {
        /** Reads [toMap] output. Unknown keys and values are ignored, so a damaged or newer file still loads. */
        fun fromMap(m: Map<String, String>): CarSpecs = CarSpecs(
            fuel = enumOrNull<Fuel>(m["fuel"]),
            hybrid = enumOrNull<Hybrid>(m["hybrid"]),
            turbo = m["turbo"]?.toBooleanStrictOrNull(),
            timingDrive = enumOrNull<TimingDrive>(m["timingDrive"]),
            adBlue = m["adBlue"]?.toBooleanStrictOrNull(),
            gearbox = enumOrNull<Gearbox>(m["gearbox"]),
            drivetrain = enumOrNull<Drivetrain>(m["drivetrain"]),
            rearBrakes = enumOrNull<RearBrakes>(m["rearBrakes"]),
            powerSteering = enumOrNull<PowerSteering>(m["powerSteering"]),
            suspension = enumOrNull<Suspension>(m["suspension"]),
            headlights = enumOrNull<Headlights>(m["headlights"]),
            spareWheel = m["spareWheel"]?.toBooleanStrictOrNull()
        )

        private inline fun <reified E : Enum<E>> enumOrNull(name: String?): E? =
            name?.let { n -> enumValues<E>().firstOrNull { it.name == n } }
    }
}

/** The car's specs as one value. */
val Car.specs: CarSpecs
    get() = CarSpecs(
        fuel, hybrid, turbo, timingDrive, adBlue, gearbox, drivetrain,
        rearBrakes, powerSteering, suspension, headlights, spareWheel
    )

/** A copy of the car with these specs. */
fun Car.withSpecs(s: CarSpecs): Car = copy(
    fuel = s.fuel,
    hybrid = s.hybrid,
    turbo = s.turbo,
    timingDrive = s.timingDrive,
    adBlue = s.adBlue,
    gearbox = s.gearbox,
    drivetrain = s.drivetrain,
    rearBrakes = s.rearBrakes,
    powerSteering = s.powerSteering,
    suspension = s.suspension,
    headlights = s.headlights,
    spareWheel = s.spareWheel
)
