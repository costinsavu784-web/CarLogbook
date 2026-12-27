package com.carlogbook.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.carlogbook.app.R
import com.carlogbook.app.data.Car

/**
 * Everything about one car on one page: name and odometer, the specs that decide its parts
 * list, how early reminders warn, and deleting it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CarSettingsScreen(
    vm: MainViewModel,
    carId: Long,
    onDone: () -> Unit,
    onDeleted: () -> Unit
) {
    val form = rememberSaveable(saver = CarForm.Saver) { CarForm() }
    var existing by remember { mutableStateOf<Car?>(null) }
    var showDelete by remember { mutableStateOf(false) }

    LaunchedEffect(carId) {
        val car = vm.getCar(carId)
        existing = car
        if (car != null && !form.loaded) form.load(car)
    }

    val canSave = form.name.isNotBlank() && existing != null
    val save = {
        existing?.let { base ->
            vm.saveCar(form.toCar(base))
            onDone()
        }
    }

    if (showDelete) {
        ConfirmDialog(
            title = stringResource(R.string.delete_car_title),
            message = stringResource(R.string.delete_car_message),
            confirmLabel = stringResource(R.string.delete),
            onConfirm = {
                vm.deleteCar(carId)
                showDelete = false
                onDeleted()
            },
            onDismiss = { showDelete = false }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.car_settings)) },
                navigationIcon = {
                    IconButton(onClick = onDone) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                actions = {
                    TextButton(onClick = { save() }, enabled = canSave) { Text(stringResource(R.string.save)) }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SectionTitle(stringResource(R.string.section_car))
            ModelPicker(form)
            CarDetailsFields(form)

            SectionTitle(stringResource(R.string.specs_engine))
            SpecQuestionList(SpecQuestions.engine, form.specs, answered = null) { _, specs -> form.specs = specs }

            SectionTitle(stringResource(R.string.specs_transmission))
            SpecQuestionList(SpecQuestions.transmission, form.specs, answered = null) { _, specs -> form.specs = specs }

            SectionTitle(stringResource(R.string.specs_chassis))
            SpecQuestionList(SpecQuestions.chassis, form.specs, answered = null) { _, specs -> form.specs = specs }

            PartsListSummary(form.specs, showHistoryNote = true, modifier = Modifier.padding(top = 8.dp))

            SectionTitle(stringResource(R.string.section_reminders))
            WarnFields(form)

            Button(
                onClick = { save() },
                enabled = canSave,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            ) { Text(stringResource(R.string.save)) }

            TextButton(
                onClick = { showDelete = true },
                modifier = Modifier.fillMaxWidth()
            ) { Text(stringResource(R.string.delete_this_car), color = MaterialTheme.colorScheme.error) }

            Spacer(Modifier.padding(bottom = 24.dp))
        }
    }
}
