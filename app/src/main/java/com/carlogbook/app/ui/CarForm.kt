package com.carlogbook.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.carlogbook.app.R
import com.carlogbook.app.data.Car
import com.carlogbook.app.data.CarSpecs
import com.carlogbook.app.data.specs
import com.carlogbook.app.data.withSpecs
import com.carlogbook.app.domain.Preset
import java.time.LocalDate

/**
 * A car as typed in the new-car wizard or in Car settings. Number fields stay text until saved,
 * so a half-typed value survives. Kept across rotation with [Saver].
 */
@Stable
class CarForm(
    name: String = "",
    make: String = "",
    model: String = "",
    year: String = "",
    odometer: String = "",
    warnKm: String = DEFAULT_WARN_KM.toString(),
    warnDays: String = DEFAULT_WARN_DAYS.toString(),
    specs: CarSpecs = CarSpecs(),
    answered: Set<String> = emptySet(),
    loaded: Boolean = false,
    presetId: String? = null
) {
    var name by mutableStateOf(name)
    var make by mutableStateOf(make)
    var model by mutableStateOf(model)
    var year by mutableStateOf(year)
    var odometer by mutableStateOf(odometer)
    var warnKm by mutableStateOf(warnKm)
    var warnDays by mutableStateOf(warnDays)
    var specs by mutableStateOf(specs)

    /** Wizard only: ids of the questions the user has answered, "don't know" included. */
    var answered by mutableStateOf(answered)

    /** True once an existing car has been copied in, so a rotation does not reload it over the edits. */
    var loaded by mutableStateOf(loaded)

    /** The preloaded model the answers came from, or null when the car is not from the list. */
    var presetId by mutableStateOf(presetId)

    /**
     * Fills in what a preloaded model decides. Answers it does not know are cleared, so nothing
     * from a car picked earlier stays behind. Headlights and spare wheel depend on the trim and
     * are never in the list, so they are kept.
     */
    fun applyPreset(preset: Preset) {
        presetId = preset.id
        make = preset.brand.name
        model = preset.model.name
        if (name.isBlank()) name = "${preset.brand.name} ${preset.model.name}"
        val filled = preset.version.specs.copy(headlights = specs.headlights, spareWheel = specs.spareWheel)
        specs = filled
        val fromList = SpecQuestions.all.filter { it.id !in TRIM_QUESTIONS }
        answered = answered - fromList.map { it.id }.toSet() + fromList.filter { it.hasAnswer(filled) }.map { it.id }
    }

    fun load(car: Car) {
        name = car.name
        make = car.make
        model = car.model
        year = car.year?.toString() ?: ""
        odometer = car.currentOdometerKm.toString()
        warnKm = car.warnBeforeKm.toString()
        warnDays = car.warnBeforeDays.toString()
        specs = car.specs
        presetId = car.presetId
        loaded = true
    }

    /** Records an answer to one spec question. */
    fun answer(questionId: String, newSpecs: CarSpecs) {
        specs = newSpecs
        answered = answered + questionId
    }

    /** The car to save: a new one when [base] is null, otherwise [base] with the edits applied. */
    fun toCar(base: Car?, today: Long = LocalDate.now().toEpochDay()): Car {
        val km = odometer.toIntOrNull() ?: 0
        val warnKmValue = warnKm.toIntOrNull() ?: DEFAULT_WARN_KM
        val warnDaysValue = warnDays.toIntOrNull() ?: DEFAULT_WARN_DAYS
        val car = if (base == null) {
            Car(
                name = name.trim(),
                make = make.trim(),
                model = model.trim(),
                year = year.toIntOrNull(),
                currentOdometerKm = km,
                lastOdometerUpdateDay = today,
                warnBeforeKm = warnKmValue,
                warnBeforeDays = warnDaysValue
            )
        } else {
            base.copy(
                name = name.trim(),
                make = make.trim(),
                model = model.trim(),
                year = year.toIntOrNull(),
                currentOdometerKm = km,
                lastOdometerUpdateDay = if (km != base.currentOdometerKm) today else base.lastOdometerUpdateDay,
                warnBeforeKm = warnKmValue,
                warnBeforeDays = warnDaysValue
            )
        }
        return car.withSpecs(specs.normalized()).copy(presetId = presetId)
    }

    companion object {
        const val DEFAULT_WARN_KM = 1000
        const val DEFAULT_WARN_DAYS = 14

        /** Questions whose answer depends on the trim, never filled in from the list. */
        private val TRIM_QUESTIONS = setOf("headlights", "spare")

        val Saver = listSaver<CarForm, String>(
            save = {
                listOf(
                    it.name, it.make, it.model, it.year, it.odometer, it.warnKm, it.warnDays,
                    it.specs.toMap().entries.joinToString(";") { (k, v) -> "$k=$v" },
                    it.answered.joinToString(";"),
                    it.loaded.toString(),
                    it.presetId ?: ""
                )
            },
            restore = { v ->
                CarForm(
                    name = v[0], make = v[1], model = v[2], year = v[3], odometer = v[4],
                    warnKm = v[5], warnDays = v[6],
                    specs = CarSpecs.fromMap(
                        v[7].split(";").filter { "=" in it }.associate { it.substringBefore("=") to it.substringAfter("=") }
                    ),
                    answered = v[8].split(";").filter { it.isNotEmpty() }.toSet(),
                    loaded = v[9].toBoolean(),
                    presetId = v[10].ifEmpty { null }
                )
            }
        )
    }
}

/** Name, make, model, year and odometer. */
@Composable
fun CarDetailsFields(form: CarForm) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
            value = form.name,
            onValueChange = { form.name = it },
            label = { Text(stringResource(R.string.car_name)) },
            placeholder = { Text(stringResource(R.string.car_name_hint)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(
                value = form.make,
                onValueChange = { form.make = it },
                label = { Text(stringResource(R.string.make)) },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = form.model,
                onValueChange = { form.model = it },
                label = { Text(stringResource(R.string.model)) },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            NumberField(
                value = form.year,
                onChange = { form.year = it },
                label = stringResource(R.string.year),
                maxLength = 4,
                modifier = Modifier.weight(1f)
            )
            NumberField(
                value = form.odometer,
                onChange = { form.odometer = it },
                label = stringResource(R.string.odometer_km),
                modifier = Modifier.weight(1f)
            )
        }
    }
}

/** How early the reminders warn: km and days before a service is due. */
@Composable
fun WarnFields(form: CarForm) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.warn_before_due), style = MaterialTheme.typography.titleSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            NumberField(
                value = form.warnKm,
                onChange = { form.warnKm = it },
                label = stringResource(R.string.km_before),
                maxLength = 5,
                modifier = Modifier.weight(1f)
            )
            NumberField(
                value = form.warnDays,
                onChange = { form.warnDays = it },
                label = stringResource(R.string.days_before),
                maxLength = 3,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

/** A heading between the sections of a long form. */
@Composable
fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 12.dp)
    )
}
