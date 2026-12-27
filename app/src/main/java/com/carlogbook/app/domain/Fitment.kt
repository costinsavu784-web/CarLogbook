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

/** What a car must have for a component to exist on it. Each catalogue component names one. */
enum class Needs {
    /** Every car. */
    ANY,
    /** A combustion engine: any car that is not fully electric. */
    ENGINE,
    /** A spark-ignition engine: petrol, LPG or CNG. */
    SPARK_IGNITION,
    DIESEL,
    /** A diesel with an AdBlue (SCR) system. */
    DIESEL_ADBLUE,
    TIMING_BELT,
    TIMING_CHAIN,
    TURBO,
    /** Combustion engines, except full and plug-in hybrids: they charge the 12 V battery from the traction battery. */
    ALTERNATOR,
    /** Listed only when the car is set to LPG. */
    LPG,
    /** Listed only when the car is set to CNG. */
    CNG,
    /** A high-voltage battery: electric cars, full and plug-in hybrids. Listed only when set. */
    TRACTION_BATTERY,
    /** Clutch and dual-mass flywheel: manual, automated manual and dual-clutch gearboxes. */
    CLUTCH,
    /** A differential with its own oil: rear- and all-wheel drive. On front-wheel drive it shares the gearbox oil. */
    SEPARATE_DIFF,
    /** A transfer case: all-wheel drive with a combustion engine. */
    TRANSFER_CASE,
    REAR_DISCS,
    /** Listed only when the car is set to rear drum brakes. */
    REAR_DRUMS,
    HYDRAULIC_STEERING,
    STEEL_SPRINGS,
    /** Listed only when the car is set to air suspension. */
    AIR_SPRINGS,
    /** Headlights with bulbs you can change: halogen or xenon. */
    BULBS,
    SPARE_WHEEL
}

/**
 * Decides whether a car has a component, from its specs. A part that most cars have is only
 * left out when an answer rules it out, so "don't know" keeps it. A part that only some cars
 * have (LPG filters, drum brakes, air springs) is the other way round: it needs an answer
 * that says the car has it.
 */
object Fitment {

    fun fits(needs: Needs, s: CarSpecs): Boolean {
        val fuel = s.fuel
        val engine = fuel != Fuel.ELECTRIC
        val maybeDiesel = fuel == null || fuel == Fuel.DIESEL
        val chargesFromTraction = s.hybrid == Hybrid.FULL || s.hybrid == Hybrid.PLUG_IN
        return when (needs) {
            Needs.ANY -> true
            Needs.ENGINE -> engine
            Needs.SPARK_IGNITION -> engine && fuel != Fuel.DIESEL
            Needs.DIESEL -> maybeDiesel
            Needs.DIESEL_ADBLUE -> maybeDiesel && s.adBlue != false
            Needs.TIMING_BELT -> engine && s.timingDrive != TimingDrive.CHAIN
            Needs.TIMING_CHAIN -> engine && s.timingDrive != TimingDrive.BELT
            Needs.TURBO -> engine && s.turbo != false
            Needs.ALTERNATOR -> engine && !chargesFromTraction
            Needs.LPG -> fuel == Fuel.LPG
            Needs.CNG -> fuel == Fuel.CNG
            Needs.TRACTION_BATTERY -> fuel == Fuel.ELECTRIC || chargesFromTraction
            Needs.CLUTCH -> engine && s.gearbox.let {
                it == null || it == Gearbox.MANUAL || it == Gearbox.AUTOMATED_MANUAL || it == Gearbox.DUAL_CLUTCH
            }
            Needs.SEPARATE_DIFF -> engine && s.drivetrain != Drivetrain.FWD
            Needs.TRANSFER_CASE -> engine && (s.drivetrain == null || s.drivetrain == Drivetrain.AWD)
            Needs.REAR_DISCS -> s.rearBrakes != RearBrakes.DRUMS
            Needs.REAR_DRUMS -> s.rearBrakes == RearBrakes.DRUMS
            Needs.HYDRAULIC_STEERING -> s.powerSteering != PowerSteering.ELECTRIC
            Needs.STEEL_SPRINGS -> s.suspension != Suspension.AIR_ALL
            Needs.AIR_SPRINGS -> s.suspension == Suspension.AIR_REAR || s.suspension == Suspension.AIR_ALL
            Needs.BULBS -> s.headlights != Headlights.LED
            Needs.SPARE_WHEEL -> s.spareWheel != false
        }
    }
}
