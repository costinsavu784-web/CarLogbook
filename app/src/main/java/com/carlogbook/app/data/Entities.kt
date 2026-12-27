package com.carlogbook.app.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate

/**
 * One vehicle. Each car has its own odometer and its own warning thresholds.
 * The fields from [fuel] on are its technical specs (see [CarSpecs]); null means "don't know".
 */
@Entity(tableName = "cars")
data class Car(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val make: String = "",
    val model: String = "",
    val year: Int? = null,
    val currentOdometerKm: Int = 0,
    val lastOdometerUpdateDay: Long = LocalDate.now().toEpochDay(),
    val warnBeforeKm: Int = 1000,
    val warnBeforeDays: Int = 14,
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
    val spareWheel: Boolean? = null,
    /** The preloaded model it was set up from ("brand/model/version", see ModelCatalog), or null. */
    val presetId: String? = null
)

/**
 * One job done on a car (for example "Brake pads").
 * intervalKm / intervalMonths are optional: "repeat this job every X km / Y months".
 * Dates are stored as an epoch day (days since 1970-01-01) to avoid time-zone problems.
 */
@Entity(
    tableName = "services",
    foreignKeys = [
        ForeignKey(
            entity = Car::class,
            parentColumns = ["id"],
            childColumns = ["carId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("carId")]
)
data class Service(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val carId: Long,
    val jobName: String,
    val dateEpochDay: Long,
    val odometerKm: Int,
    val notes: String = "",
    val intervalKm: Int? = null,
    val intervalMonths: Int? = null
)

/**
 * A part or material used for one service, for example "Engine oil 5W-30, 6.5 L, OEM 83 21 2 365 950".
 * Quantity is free text so "6.5 L", "4" and "2 pcs" all work.
 */
@Entity(
    tableName = "service_parts",
    foreignKeys = [
        ForeignKey(
            entity = Service::class,
            parentColumns = ["id"],
            childColumns = ["serviceId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("serviceId")]
)
data class ServicePart(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val serviceId: Long,
    val name: String,
    val quantity: String = "",
    val oemNumber: String = "",
    val supplierNumber: String = "",
    /** Raw barcode read from the box, and when. Evidence that the part was physically in hand. */
    val scannedCode: String = "",
    val scannedAtMillis: Long? = null
)

/** A service together with the parts used, as edited in the form before saving. */
data class ServiceDraft(val service: Service, val parts: List<ServicePart>)

/**
 * What is fitted to one component of one car right now, when the user set it by hand.
 * If no rows exist for a car + component, the app shows the parts from the last service instead.
 * `componentKey` is the component's canonical name in lower case (see Catalog.componentKey).
 */
@Entity(
    tableName = "mounted_parts",
    foreignKeys = [
        ForeignKey(
            entity = Car::class,
            parentColumns = ["id"],
            childColumns = ["carId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("carId")]
)
data class MountedPart(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val carId: Long,
    val componentKey: String,
    val name: String,
    val quantity: String = "",
    val oemNumber: String = "",
    val supplierNumber: String = "",
    val scannedCode: String = "",
    val scannedAtMillis: Long? = null
)

/**
 * A barcode the user has already identified once. Next time the same code is scanned, the name
 * and numbers come back instantly, offline. Shared by all cars.
 */
@Entity(tableName = "known_products")
data class KnownProduct(
    @PrimaryKey val code: String,
    val name: String,
    val supplierNumber: String = "",
    val oemNumber: String = ""
)

/**
 * Where the user wants a component to appear in the overview. Overrides the built-in catalogue
 * and also lets the user add components the catalogue does not know. Shared by all cars.
 * `key` is the name in lower case; `name` keeps the user's spelling.
 */
@Entity(tableName = "component_placements")
data class ComponentPlacement(
    @PrimaryKey val key: String,
    val name: String,
    /** Empty string means "keep the built-in category" (only the wear flag is overridden). */
    val categoryId: String,
    /** null = use the catalogue default; true = wears out over km/time; false = works until it fails. */
    val wears: Boolean? = null
)
