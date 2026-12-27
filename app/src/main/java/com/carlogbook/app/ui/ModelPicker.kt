package com.carlogbook.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.carlogbook.app.R
import com.carlogbook.app.domain.ModelCatalog
import com.carlogbook.app.domain.Preset

/**
 * Brand, then model, then engine version, each a drop-down you can type into. Picking a
 * version fills in the form's answers from the preloaded list. "Not in the list" detaches the
 * car from the list and keeps the answers as they are.
 */
@Composable
fun ModelPicker(form: CarForm) {
    val context = LocalContext.current
    val brands = remember { ModelCatalog.brands(context) }
    val current = remember(form.presetId) { ModelCatalog.find(context, form.presetId) }

    // What is picked so far; follows the form whenever a version is applied or cleared.
    var brandId by rememberSaveable(form.presetId) { mutableStateOf(current?.brand?.id) }
    var modelId by rememberSaveable(form.presetId) { mutableStateOf(current?.model?.id) }
    val brand = brands.firstOrNull { it.id == brandId }
    val model = brand?.models?.firstOrNull { it.id == modelId }
    val version = current?.version?.takeIf { current.brand.id == brandId && current.model.id == modelId }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.picker_title), style = MaterialTheme.typography.titleSmall)
        Text(
            stringResource(R.string.picker_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        SearchableDropdown(
            label = stringResource(R.string.picker_brand),
            options = brands,
            selected = brand,
            optionLabel = { it.name },
            onSelect = {
                if (it.id != brandId) {
                    brandId = it.id
                    modelId = null
                }
            }
        )
        SearchableDropdown(
            label = stringResource(R.string.picker_model),
            options = brand?.models ?: emptyList(),
            selected = model,
            optionLabel = { it.label },
            optionDetail = { it.years },
            enabled = brand != null,
            onSelect = { modelId = it.id }
        )
        SearchableDropdown(
            label = stringResource(R.string.picker_version),
            options = model?.versions ?: emptyList(),
            selected = version,
            optionLabel = { it.label },
            optionDetail = { it.engine },
            enabled = model != null,
            onSelect = { v -> if (brand != null && model != null) form.applyPreset(Preset(brand, model, v)) }
        )
        if (current != null) {
            Text(
                stringResource(R.string.picker_applied, "${current.brand.name} ${current.model.label} ${current.version.name}"),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
        if (brandId != null || current != null) {
            TextButton(onClick = {
                form.presetId = null
                brandId = null
                modelId = null
            }) { Text(stringResource(R.string.picker_not_listed)) }
        }
    }
}
