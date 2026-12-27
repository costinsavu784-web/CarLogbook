package com.carlogbook.app.data

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Opens a database written by version 1.16 (schema 7) with the current Room schema, the way a
 * phone does after the update. Room checks the migrated tables against the entities and throws
 * if anything differs. Runs with a plain Application: CarLogbookApp would schedule WorkManager.
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class MigrationTest {

    private val name = "migration-test.db"
    private lateinit var context: Context

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        context.deleteDatabase(name)
    }

    @After
    fun tearDown() {
        context.deleteDatabase(name)
    }

    @Test
    fun version7DatabaseKeepsItsDataAndGetsEmptySpecs() {
        createVersion7 { db ->
            db.execSQL(
                "INSERT INTO cars (id, name, make, model, year, currentOdometerKm, lastOdometerUpdateDay, warnBeforeKm, warnBeforeDays) " +
                    "VALUES (1, 'My BMW', 'BMW', '520d Touring', 2019, 151000, 20800, 1500, 21)"
            )
            db.execSQL(
                "INSERT INTO services (id, carId, jobName, dateEpochDay, odometerKm, notes, intervalKm, intervalMonths) " +
                    "VALUES (1, 1, 'Engine oil', 20700, 150000, 'Castrol 5W-30', 15000, 12)"
            )
            db.execSQL(
                "INSERT INTO service_parts (id, serviceId, name, quantity, oemNumber, supplierNumber, scannedCode, scannedAtMillis) " +
                    "VALUES (1, 1, 'Oil filter', '1', '11 42 8 575 211', 'Mann HU 6004 x', '', NULL)"
            )
        }

        val db = open()
        try {
            val car = runBlocking { db.carDao().getAll() }.single()
            assertEquals("My BMW", car.name)
            assertEquals("520d Touring", car.model)
            assertEquals(151000, car.currentOdometerKm)
            assertEquals(1500, car.warnBeforeKm)
            assertEquals(21, car.warnBeforeDays)
            assertEquals(CarSpecs(), car.specs)

            val service = runBlocking { db.serviceDao().getForCar(car.id) }.single()
            assertEquals("Engine oil", service.jobName)
            assertEquals(15000, service.intervalKm)
            assertEquals("Mann HU 6004 x", runBlocking { db.partDao().getForService(service.id) }.single().supplierNumber)

            // The new columns store and return every kind of answer.
            val specs = CarSpecs(
                fuel = Fuel.DIESEL, hybrid = Hybrid.MILD, turbo = true, timingDrive = TimingDrive.CHAIN,
                adBlue = true, gearbox = Gearbox.AUTOMATIC, drivetrain = Drivetrain.AWD,
                rearBrakes = RearBrakes.DISCS, powerSteering = PowerSteering.ELECTRIC,
                suspension = Suspension.AIR_REAR, headlights = Headlights.LED, spareWheel = false
            )
            assertEquals(null, car.presetId)
            runBlocking { db.carDao().update(car.withSpecs(specs).copy(presetId = "bmw/5t-g31/520d-mhev")) }
            val saved = runBlocking { db.carDao().get(car.id) }!!
            assertEquals(specs, saved.specs)
            assertEquals("bmw/5t-g31/520d-mhev", saved.presetId)
        } finally {
            db.close()
        }
    }

    private fun open(): CarDatabase =
        Room.databaseBuilder(context, CarDatabase::class.java, name)
            .addMigrations(*CarDatabase.MIGRATIONS)
            .build()

    /** Creates the schema exactly as Room 2.6 wrote it for version 7, then lets [fill] add rows. */
    private fun createVersion7(fill: (SupportSQLiteDatabase) -> Unit) {
        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(name)
            .callback(object : SupportSQLiteOpenHelper.Callback(7) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    VERSION_7_SCHEMA.forEach(db::execSQL)
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()
        val helper = FrameworkSQLiteOpenHelperFactory().create(config)
        fill(helper.writableDatabase)
        helper.close()
    }

    private companion object {
        /** Copied from the CarDatabase_Impl Room generated for version 7 (app 1.16.0). */
        val VERSION_7_SCHEMA = listOf(
            "CREATE TABLE IF NOT EXISTS `cars` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `make` TEXT NOT NULL, `model` TEXT NOT NULL, `year` INTEGER, `currentOdometerKm` INTEGER NOT NULL, `lastOdometerUpdateDay` INTEGER NOT NULL, `warnBeforeKm` INTEGER NOT NULL, `warnBeforeDays` INTEGER NOT NULL)",
            "CREATE TABLE IF NOT EXISTS `services` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `carId` INTEGER NOT NULL, `jobName` TEXT NOT NULL, `dateEpochDay` INTEGER NOT NULL, `odometerKm` INTEGER NOT NULL, `notes` TEXT NOT NULL, `intervalKm` INTEGER, `intervalMonths` INTEGER, FOREIGN KEY(`carId`) REFERENCES `cars`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
            "CREATE INDEX IF NOT EXISTS `index_services_carId` ON `services` (`carId`)",
            "CREATE TABLE IF NOT EXISTS `service_parts` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `serviceId` INTEGER NOT NULL, `name` TEXT NOT NULL, `quantity` TEXT NOT NULL, `oemNumber` TEXT NOT NULL, `supplierNumber` TEXT NOT NULL, `scannedCode` TEXT NOT NULL, `scannedAtMillis` INTEGER, FOREIGN KEY(`serviceId`) REFERENCES `services`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
            "CREATE INDEX IF NOT EXISTS `index_service_parts_serviceId` ON `service_parts` (`serviceId`)",
            "CREATE TABLE IF NOT EXISTS `mounted_parts` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `carId` INTEGER NOT NULL, `componentKey` TEXT NOT NULL, `name` TEXT NOT NULL, `quantity` TEXT NOT NULL, `oemNumber` TEXT NOT NULL, `supplierNumber` TEXT NOT NULL, `scannedCode` TEXT NOT NULL, `scannedAtMillis` INTEGER, FOREIGN KEY(`carId`) REFERENCES `cars`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
            "CREATE INDEX IF NOT EXISTS `index_mounted_parts_carId` ON `mounted_parts` (`carId`)",
            "CREATE TABLE IF NOT EXISTS `component_placements` (`key` TEXT NOT NULL, `name` TEXT NOT NULL, `categoryId` TEXT NOT NULL, `wears` INTEGER, PRIMARY KEY(`key`))",
            "CREATE TABLE IF NOT EXISTS `known_products` (`code` TEXT NOT NULL, `name` TEXT NOT NULL, `supplierNumber` TEXT NOT NULL, `oemNumber` TEXT NOT NULL, PRIMARY KEY(`code`))",
            "CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)",
            "INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, '1dbf64071d9689c8eac25b29dc4eb423')"
        )
    }
}
