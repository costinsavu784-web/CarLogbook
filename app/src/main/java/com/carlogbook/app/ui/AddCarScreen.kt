package com.carlogbook.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.carlogbook.app.R

/** The wizard's pages, in order. */
private enum class WizardStep(val titleRes: Int, val introRes: Int, val questions: List<SpecQuestion>) {
    CAR(R.string.section_car, R.string.wizard_car_intro, emptyList()),
    ENGINE(R.string.specs_engine, R.string.wizard_engine_intro, SpecQuestions.engine),
    TRANSMISSION(R.string.specs_transmission, R.string.wizard_transmission_intro, SpecQuestions.transmission),
    CHASSIS(R.string.specs_chassis, R.string.wizard_chassis_intro, SpecQuestions.chassis),
    SUMMARY(R.string.parts_list, R.string.wizard_summary_intro, emptyList())
}

/**
 * Adding a car, one page at a time: the car itself, then its engine, gearbox and chassis,
 * then a summary of the parts list those answers give. Every spec question needs an answer
 * before moving on, and "Don't know" counts as one. Nothing is saved until the last page.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddCarScreen(vm: MainViewModel, onDone: () -> Unit) {
    val form = rememberSaveable(saver = CarForm.Saver) { CarForm() }
    var stepIndex by rememberSaveable { mutableIntStateOf(0) }
    val steps = WizardStep.entries
    val step = steps[stepIndex]
    val isLast = stepIndex == steps.lastIndex
    val scroll = rememberScrollState()

    // Each page starts at the top.
    LaunchedEffect(stepIndex) { scroll.scrollTo(0) }
    BackHandler(enabled = stepIndex > 0) { stepIndex-- }

    val unanswered = step.questions.any { it.isVisible(form.specs) && it.id !in form.answered }
    val canContinue = if (step == WizardStep.CAR) form.name.isNotBlank() else !unanswered

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.add_car)) },
                navigationIcon = {
                    IconButton(onClick = { if (stepIndex > 0) stepIndex-- else onDone() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                }
            )
        },
        bottomBar = {
            Surface(tonalElevation = 3.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (stepIndex > 0) {
                        OutlinedButton(onClick = { stepIndex-- }, modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.back))
                        }
                    }
                    Button(
                        onClick = {
                            if (isLast) {
                                vm.saveCar(form.toCar(base = null))
                                onDone()
                            } else {
                                stepIndex++
                            }
                        },
                        enabled = canContinue,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(stringResource(if (isLast) R.string.save_car else R.string.next))
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .verticalScroll(scroll)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LinearProgressIndicator(
                progress = { (stepIndex + 1f) / steps.size },
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                stringResource(R.string.wizard_step, stepIndex + 1, steps.size),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(stringResource(step.titleRes), style = MaterialTheme.typography.headlineSmall)
            Text(
                stringResource(step.introRes),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(4.dp))

            when (step) {
                WizardStep.CAR -> {
                    ModelPicker(form)
                    Spacer(Modifier.height(4.dp))
                    CarDetailsFields(form)
                }
                WizardStep.SUMMARY -> {
                    PartsListSummary(form.specs, showHistoryNote = false)
                    Spacer(Modifier.height(4.dp))
                    WarnFields(form)
                }
                else -> {
                    SpecQuestionList(step.questions, form.specs, form.answered) { q, specs -> form.answer(q.id, specs) }
                    if (unanswered) {
                        Text(
                            stringResource(R.string.wizard_answer_all),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}
