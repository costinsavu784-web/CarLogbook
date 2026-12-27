package com.carlogbook.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.carlogbook.app.R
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
import com.carlogbook.app.domain.Catalog

/** One answer to a spec question. */
class SpecOption(
    val labelRes: Int,
    val isSelected: (CarSpecs) -> Boolean,
    val select: (CarSpecs) -> CarSpecs
)

/** One question about the car. The screen adds a "Don't know" choice to every question. */
class SpecQuestion(
    val id: String,
    val titleRes: Int,
    val hintRes: Int?,
    val options: List<SpecOption>,
    val hasAnswer: (CarSpecs) -> Boolean,
    val clear: (CarSpecs) -> CarSpecs,
    val isVisible: (CarSpecs) -> Boolean
)

private fun <T : Any> question(
    id: String,
    titleRes: Int,
    options: List<Pair<T, Int>>,
    get: (CarSpecs) -> T?,
    set: (CarSpecs, T?) -> CarSpecs,
    hintRes: Int? = null,
    isVisible: (CarSpecs) -> Boolean = { true }
) = SpecQuestion(
    id = id,
    titleRes = titleRes,
    hintRes = hintRes,
    options = options.map { (value, label) -> SpecOption(label, { get(it) == value }, { s -> set(s, value) }) },
    hasAnswer = { get(it) != null },
    clear = { set(it, null) },
    isVisible = isVisible
)

/** The questions, in the groups the wizard asks them. Car settings shows the same groups. */
object SpecQuestions {

    private val hasEngine: (CarSpecs) -> Boolean = { it.fuel != Fuel.ELECTRIC }

    val engine: List<SpecQuestion> = listOf(
        question(
            "fuel", R.string.spec_fuel,
            listOf(
                Fuel.PETROL to R.string.fuel_petrol,
                Fuel.DIESEL to R.string.fuel_diesel,
                Fuel.LPG to R.string.fuel_lpg,
                Fuel.CNG to R.string.fuel_cng,
                Fuel.ELECTRIC to R.string.fuel_electric
            ),
            get = { it.fuel }, set = { s, v -> s.copy(fuel = v) }
        ),
        question(
            "hybrid", R.string.spec_hybrid,
            listOf(
                Hybrid.NONE to R.string.spec_no,
                Hybrid.MILD to R.string.hybrid_mild,
                Hybrid.FULL to R.string.hybrid_full,
                Hybrid.PLUG_IN to R.string.hybrid_plug_in
            ),
            get = { it.hybrid }, set = { s, v -> s.copy(hybrid = v) },
            isVisible = hasEngine
        ),
        question(
            "turbo", R.string.spec_turbo,
            listOf(true to R.string.spec_yes, false to R.string.turbo_no),
            get = { it.turbo }, set = { s, v -> s.copy(turbo = v) },
            isVisible = hasEngine
        ),
        question(
            "timing", R.string.spec_timing,
            listOf(TimingDrive.BELT to R.string.timing_belt, TimingDrive.CHAIN to R.string.timing_chain),
            get = { it.timingDrive }, set = { s, v -> s.copy(timingDrive = v) },
            hintRes = R.string.spec_timing_hint,
            isVisible = hasEngine
        ),
        question(
            "adblue", R.string.spec_adblue,
            listOf(true to R.string.spec_yes, false to R.string.spec_no),
            get = { it.adBlue }, set = { s, v -> s.copy(adBlue = v) },
            hintRes = R.string.spec_adblue_hint,
            isVisible = { it.fuel == Fuel.DIESEL }
        )
    )

    val transmission: List<SpecQuestion> = listOf(
        question(
            "gearbox", R.string.spec_gearbox,
            listOf(
                Gearbox.MANUAL to R.string.gearbox_manual,
                Gearbox.AUTOMATIC to R.string.gearbox_automatic,
                Gearbox.DUAL_CLUTCH to R.string.gearbox_dual_clutch,
                Gearbox.CVT to R.string.gearbox_cvt,
                Gearbox.AUTOMATED_MANUAL to R.string.gearbox_amt
            ),
            get = { it.gearbox }, set = { s, v -> s.copy(gearbox = v) },
            hintRes = R.string.spec_gearbox_hint,
            isVisible = hasEngine
        ),
        question(
            "drivetrain", R.string.spec_drivetrain,
            listOf(
                Drivetrain.FWD to R.string.drive_fwd,
                Drivetrain.RWD to R.string.drive_rwd,
                Drivetrain.AWD to R.string.drive_awd
            ),
            get = { it.drivetrain }, set = { s, v -> s.copy(drivetrain = v) }
        )
    )

    val chassis: List<SpecQuestion> = listOf(
        question(
            "rear_brakes", R.string.spec_rear_brakes,
            listOf(RearBrakes.DISCS to R.string.rear_discs, RearBrakes.DRUMS to R.string.rear_drums),
            get = { it.rearBrakes }, set = { s, v -> s.copy(rearBrakes = v) }
        ),
        question(
            "steering", R.string.spec_power_steering,
            listOf(PowerSteering.ELECTRIC to R.string.steering_electric, PowerSteering.HYDRAULIC to R.string.steering_hydraulic),
            get = { it.powerSteering }, set = { s, v -> s.copy(powerSteering = v) },
            hintRes = R.string.spec_power_steering_hint
        ),
        question(
            "suspension", R.string.spec_suspension,
            listOf(
                Suspension.STEEL to R.string.suspension_steel,
                Suspension.AIR_REAR to R.string.suspension_air_rear,
                Suspension.AIR_ALL to R.string.suspension_air_all
            ),
            get = { it.suspension }, set = { s, v -> s.copy(suspension = v) }
        ),
        question(
            "headlights", R.string.spec_headlights,
            listOf(
                Headlights.HALOGEN to R.string.headlights_halogen,
                Headlights.XENON to R.string.headlights_xenon,
                Headlights.LED to R.string.headlights_led
            ),
            get = { it.headlights }, set = { s, v -> s.copy(headlights = v) }
        ),
        question(
            "spare", R.string.spec_spare_wheel,
            listOf(true to R.string.spec_yes, false to R.string.spare_no),
            get = { it.spareWheel }, set = { s, v -> s.copy(spareWheel = v) }
        )
    )

    val all: List<SpecQuestion> get() = engine + transmission + chassis
}

/**
 * The visible questions of one group as rows of chips. In the wizard, [answered] holds the
 * questions already answered, so "Don't know" lights up only once picked. In Car settings it
 * is null and a question without an answer shows "Don't know".
 */
@Composable
fun SpecQuestionList(
    questions: List<SpecQuestion>,
    specs: CarSpecs,
    answered: Set<String>?,
    onAnswer: (SpecQuestion, CarSpecs) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        questions.filter { it.isVisible(specs) }.forEach { q ->
            SpecQuestionView(
                question = q,
                specs = specs,
                dontKnowSelected = !q.hasAnswer(specs) && (answered == null || q.id in answered),
                onChange = { onAnswer(q, it) }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SpecQuestionView(
    question: SpecQuestion,
    specs: CarSpecs,
    dontKnowSelected: Boolean,
    onChange: (CarSpecs) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(stringResource(question.titleRes), style = MaterialTheme.typography.titleSmall)
        question.hintRes?.let {
            Text(
                stringResource(it),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            question.options.forEach { option ->
                FilterChip(
                    selected = option.isSelected(specs),
                    onClick = { onChange(option.select(specs)) },
                    label = { Text(stringResource(option.labelRes)) }
                )
            }
            FilterChip(
                selected = dontKnowSelected,
                onClick = { onChange(question.clear(specs)) },
                label = { Text(stringResource(R.string.spec_dont_know)) }
            )
        }
    }
}

/**
 * What the answers do to the parts list: the parts added for this car (LPG filters, air
 * springs…) and the ones left out (spark plugs on a diesel…).
 */
@Composable
fun PartsListSummary(specs: CarSpecs, showHistoryNote: Boolean, modifier: Modifier = Modifier) {
    val added = remember(specs) { Catalog.addedBy(specs).map { it.displayName } }
    val removed = remember(specs) { Catalog.removedBy(specs).map { it.displayName } }

    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(R.string.parts_list), style = MaterialTheme.typography.titleMedium)
            if (added.isEmpty() && removed.isEmpty()) {
                Text(stringResource(R.string.parts_list_all), style = MaterialTheme.typography.bodyMedium)
            }
            if (added.isNotEmpty()) {
                Text(
                    stringResource(R.string.parts_list_added),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(added.joinToString(", "), style = MaterialTheme.typography.bodyMedium)
            }
            if (removed.isNotEmpty()) {
                Text(stringResource(R.string.parts_list_removed), style = MaterialTheme.typography.labelLarge)
                Text(removed.joinToString(", "), style = MaterialTheme.typography.bodyMedium)
            }
            if (showHistoryNote) {
                Text(
                    stringResource(R.string.parts_list_history_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
